# Architecture decision: standalone Quran app inside Thbat repository

## Isolation
The Quran app is a separate Gradle application module named `quran-app`.
It has its own applicationId (`com.quran.app`), namespace, manifest, resources,
source packages and dependency graph. The existing Thbat `:app` remains unchanged
at runtime and does not depend on the Quran module.

## Product structure
Home contains exactly three destinations:
1. From Internet
2. From Phone
3. Settings

Internet contains exactly three Quran experiences:
- Read only
- Read and listen
- Listen only

Tafsir is a shared per-verse feature, not a fourth Quran section. It appears below
the displayed verse(s), follows the selected/current verse and can be shown/hidden
in context.

## Listening screen
Top: surah and reciter selection.
Center: largest area, vertical verse navigation and configurable visible verse count.
Below verses: synchronized tafsir.
Bottom: persistent in-app playback controls.
The verse number belongs at the end of each verse. The display itself does not show
the reciter name. The notification/media session may expose reciter and playback metadata.

## Settings
Only app-wide settings belong here:
- Appearance and interface language
- Content sources and provenance
- About and licences
Notification/media-session preferences may be added as needed.
Playback/reading controls stay in context. Downloaded files are managed in the phone
content page, not duplicated in general settings.

## Data integrity
Do not ship placeholder Quran text as real scripture. Before enabling content:
- Verify Hafs 'an Asim text, Uthmani script/diacritics and verse numbering.
- Verify the selected Al-Tafsir Al-Muyassar edition and attribution.
- Verify each recitation's reader, riwaya, completeness, source and licence.
- Keep content provenance and version metadata with downloaded assets.

## Android implementation principles
- Kotlin, Jetpack Compose, Material 3.
- Layered UI and data architecture, repositories, ViewModels, UDF and lifecycle-aware
  state collection.
- DataStore for preferences, behind a repository.
- Media3 MediaSessionService for background playback and system media controls.
- Adaptive layouts and accessibility support.

## Audio integration and safety gate

- The app uses Media3 `MediaSessionService` with one ExoPlayer instance for background playback.
- AlQuran Cloud exposes audio edition identifiers and per-ayah audio URLs. The app-side adapter validates the selected edition, HTTPS CDN origin, verse ordering, global ayah numbering and exact surah completeness before returning audio candidates.
- Audio candidates are deliberately distinct from playable tracks. The provider's public edition metadata documents reciter/edition identity but does not itself expose a riwaya field. A separate curated policy maps the six requested reciters to the current Hafs selection and retains a reference for each reciter's Hafs corpus. The policy is limited to Hafs; other riwayat are rejected.
- AlQuran Cloud's terms permit streaming recitations for personal and educational use, while retaining the reciters' copyright and warning that reciters may request removal when used in a commercial product. The current implementation streams only and does not package or cache recordings for offline redistribution. Commercial/ad-supported distribution requires a separate rights review before release.
- The API adapter validates the exact edition identifier, HTTPS CDN host, verse order, global ayah sequence and exact ayah count against the loaded Quran text. A missing or mismatched track blocks the entire surah playlist.
- The playback controller accepts only a complete ordered playlist of evidence-bearing tracks. Each Media3 item carries surah/ayah metadata, so the visible ayah follows actual item transitions rather than an estimated timer.
- No guessed audio URL, cross-riwaya fallback, placeholder recording, or incomplete surah playlist is permitted.
- Current implementation status: Quran Cloud per-ayah audio discovery, structural validation, Hafs policy mapping and Media3 playlist plumbing are implemented. Device playback, network-failure behavior and each edition's actual content still require runtime tests on Android devices before release.

## Saved reciter and riwaya behavior

The online surah list is the only repeated selection step. Opening a surah uses the saved preferred riwaya and reciter automatically; the app does not reopen the riwaya or reciter picker for each surah. Both preferences are changed from Settings only. Android Back from the reading screen returns directly to the surah list.

## Riwaya-filtered reciter preference

- Settings has separate destinations for the preferred riwaya and preferred reciter.
- The reciter catalogue is fetched from AlQuran Cloud's Arabic audio/verse-by-verse edition endpoint. The provider's returned order is preserved; search filters that order without sorting.
- The reciter screen observes the saved preferred riwaya. Changing the riwaya updates the compatible-edition list automatically.
- The provider's public edition schema does not identify riwaya. Therefore an edition is shown only when the app has an explicit compatibility record for that riwaya; the app must not infer riwaya from the edition name, language, or mere presence in the catalogue.
- At present, the compatibility policy contains the six curated Hafs editions only. Other riwayat intentionally show no selectable editions until their text/audio provenance and riwaya compatibility have been independently verified. A previously saved reciter is retained when switching riwayat, but is not presented as compatible while excluded by the current filter.
