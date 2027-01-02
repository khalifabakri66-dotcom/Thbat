#!/usr/bin/env python3
"""Verify every individual Hafs ayah MP3 URL listed in the Quranpedia source catalog.

This checks reachability only; it does not download or retain audio files.
"""
from __future__ import annotations

import argparse
import concurrent.futures
import csv
import json
import sys
import threading
import time
from datetime import datetime, timezone
from pathlib import Path
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

SURAH_AYAH_COUNTS = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99,
    128, 111, 110, 98, 135, 112, 78, 118, 64, 77, 227, 93, 88, 69, 60,
    34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35,
    38, 29, 18, 45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11,
    11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40, 31, 50, 40,
    46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8,
    8, 19, 5, 8, 8, 11, 11, 8, 3, 9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]
assert len(SURAH_AYAH_COUNTS) == 114 and sum(SURAH_AYAH_COUNTS) == 6236

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_SOURCE = ROOT / "src/main/assets/الروايات صوت/حفص عن عاصم/source.json"
USER_AGENT = "Thbat-Quran-Audio-Verifier/1.0"  # HTTP reachability checks only


def render_url(template: str, surah: int, ayah: int) -> str:
    return template.replace("{surah:3}", f"{surah:03d}").replace(
        "{ayah:3}", f"{ayah:03d}"
    )


def probe(url: str, timeout: float, retries: int) -> dict:
    last_error = "unknown error"
    for attempt in range(retries + 1):
        try:
            req = Request(url, method="HEAD", headers={"User-Agent": USER_AGENT})
            try:
                with urlopen(req, timeout=timeout) as response:
                    status = response.status
                    content_type = response.headers.get("Content-Type", "").lower()
            except HTTPError as exc:
                if exc.code not in (403, 405, 501):
                    raise
                # Some CDNs reject HEAD; confirm with a one-byte ranged GET.
                req = Request(
                    url, headers={"User-Agent": USER_AGENT, "Range": "bytes=0-0"}
                )
                with urlopen(req, timeout=timeout) as response:
                    status = response.status
                    content_type = response.headers.get("Content-Type", "").lower()
                    response.read(1)

            if not (200 <= status < 300):
                return {"ok": False, "http_status": status, "error": f"HTTP {status}"}
            if content_type and not (
                content_type.startswith("audio/")
                or "octet-stream" in content_type
                or "mpeg" in content_type
            ):
                return {
                    "ok": False, "http_status": status,
                    "content_type": content_type, "error": "unexpected content type",
                }
            return {
                "ok": True, "http_status": status, "content_type": content_type,
                "error": None,
            }
        except (HTTPError, URLError, TimeoutError, OSError) as exc:
            last_error = f"{type(exc).__name__}: {exc}"
            if attempt < retries:
                time.sleep(min(1.5 * (attempt + 1), 5))
    return {"ok": False, "http_status": None, "error": last_error}


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=DEFAULT_SOURCE)
    parser.add_argument("--recitation-id", type=int, action="append",
                        help="Test only this recitation ID; repeat to test several.")
    parser.add_argument("--limit", type=int, default=0,
                        help="Smoke-test only the first N ayahs per recitation (0 = all 6236).")
    parser.add_argument("--workers", type=int, default=12)
    parser.add_argument("--timeout", type=float, default=15)
    parser.add_argument("--retries", type=int, default=2)
    parser.add_argument("--output-dir", type=Path, default=Path("audio-verification-report"))
    args = parser.parse_args()

    if args.workers < 1 or args.workers > 64:
        parser.error("--workers must be between 1 and 64")
    if args.limit < 0 or args.timeout <= 0 or args.retries < 0:
        parser.error("--limit, --timeout and --retries must be non-negative (timeout > 0)")

    config = json.loads(args.source.read_text(encoding="utf-8"))
    if config.get("key") != "hafs":
        raise SystemExit("Refusing to test: source config is not Hafs.")
    readers = config.get("readers", [])
    selected = []
    for reader in readers:
        for rec in reader.get("recitations", []):
            if args.recitation_id and rec.get("recitationId") not in args.recitation_id:
                continue
            if rec.get("files") != "ayah" or rec.get("numbering") != "kufi":
                continue
            template = rec.get("audioUrlTemplate", "")
            if "{surah:3}" not in template or "{ayah:3}" not in template:
                print(f"SKIP invalid URL template: {reader.get('name')} / {rec.get('recitationId')}")
                continue
            selected.append((reader, rec, template))

    if not selected:
        raise SystemExit("No matching ayah-level Hafs recitations found.")

    total_per_recitation = args.limit or 6236
    total_tasks = len(selected) * total_per_recitation

    def iter_tasks():
        for reader, rec, template in selected:
            remaining = total_per_recitation
            for surah, ayah_count in enumerate(SURAH_AYAH_COUNTS, start=1):
                for ayah in range(1, ayah_count + 1):
                    if remaining == 0:
                        break
                    yield (reader, rec, surah, ayah, render_url(template, surah, ayah))
                    remaining -= 1
                if remaining == 0:
                    break

    args.output_dir.mkdir(parents=True, exist_ok=True)
    stamp = datetime.now(timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    json_path = args.output_dir / f"hafs-audio-{stamp}.json"
    csv_path = args.output_dir / f"hafs-audio-{stamp}.csv"
    lock = threading.Lock()
    results = []
    completed = 0

    print(f"Readers: {len({r['id'] for r, _, _ in selected})}; recitations: {len(selected)}")
    print(f"URLs to check: {total_tasks}; workers: {args.workers}")
    print("Audio bytes are not downloaded or stored; only HTTP metadata is checked.")

    # Bound the number of in-flight futures to keep memory use predictable.
    task_iter = iter(iter_tasks())
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as pool:
        while True:
            batch = []
            try:
                for _ in range(args.workers * 8):
                    batch.append(next(task_iter))
            except StopIteration:
                pass
            if not batch:
                break
            future_map = {
                pool.submit(probe, url, args.timeout, args.retries):
                    (reader, rec, surah, ayah, url)
                for reader, rec, surah, ayah, url in batch
            }
            for future in concurrent.futures.as_completed(future_map):
                reader, rec, surah, ayah, url = future_map[future]
                try:
                    outcome = future.result()
                except Exception as exc:
                    outcome = {"ok": False, "http_status": None, "error": repr(exc)}
                row = {
                    "reader_id": reader.get("id"),
                    "reader_name": reader.get("name"),
                    "recitation_id": rec.get("recitationId"),
                    "style": rec.get("style"),
                    "surah": surah,
                    "ayah": ayah,
                    "url": url,
                    **outcome,
                }
                results.append(row)
                completed += 1
            ok_count = sum(1 for item in results if item["ok"])
            print(f"Progress: {completed}/{total_tasks} | reachable: {ok_count}")

    results.sort(key=lambda x: (x["recitation_id"], x["surah"], x["ayah"]))
    with csv_path.open("w", newline="", encoding="utf-8-sig") as handle:
        writer = csv.DictWriter(handle, fieldnames=list(results[0].keys()))
        writer.writeheader()
        writer.writerows(results)

    summaries = []
    for reader, rec, _ in selected:
        subset = [x for x in results if x["recitation_id"] == rec["recitationId"]]
        good = sum(1 for x in subset if x["ok"])
        expected = len(subset)
        missing = [f"{x['surah']}:{x['ayah']}" for x in subset if not x["ok"]]
        summaries.append({
            "reader_id": reader.get("id"), "reader_name": reader.get("name"),
            "recitation_id": rec.get("recitationId"), "style": rec.get("style"),
            "checked": expected, "reachable": good, "failed": expected - good,
            "complete": expected == 6236 and good == 6236,
            "missing_or_unreachable_ayahs": missing,
        })

    report = {
        "generated_at_utc": datetime.now(timezone.utc).isoformat(),
        "provider": "Quranpedia / MP3Quran CDN URLs from source.json",
        "test_type": "HTTP HEAD; one-byte ranged GET fallback when HEAD is rejected",
        "full_coverage_requested": args.limit == 0,
        "total_urls_checked": len(results),
        "total_reachable": sum(1 for x in results if x["ok"]),
        "total_failed": sum(1 for x in results if not x["ok"]),
        "recitations": summaries,
        "results": results,
    }
    json_path.write_text(json.dumps(report, ensure_ascii=False, indent=2), encoding="utf-8")
    print(f"JSON report: {json_path}")
    print(f"CSV report:  {csv_path}")
    for item in summaries:
        print(
            f"{item['reader_name']} [{item['recitation_id']}/{item['style']}]: "
            f"{item['reachable']}/{item['checked']} reachable"
            + (" — COMPLETE" if item["complete"] else " — NOT VERIFIED")
        )

    all_complete = args.limit == 0 and all(item["complete"] for item in summaries)
    print("OVERALL: " + ("ALL RECITATIONS COMPLETE" if all_complete else "NOT ALL RECITATIONS VERIFIED"))
    return 0 if all_complete else 2


if __name__ == "__main__":
    sys.exit(main())
