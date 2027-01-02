# القرآن الكريم — Android application module

This is a standalone Android application module inside the Thbat repository.
It is intentionally isolated from the existing Thbat application:

- Independent Gradle application module: `:quran-app`
- Independent namespace and application ID: `com.quran.app`
- Own Android manifest, Kotlin source tree, theme and dependencies
- No dependency on the Thbat `:app` module and no shared runtime state

## Build

```bash
gradle :quran-app:assembleDebug
```

## Current implementation boundary

The first implementation establishes the independent app shell, Arabic RTL Compose UI,
the three-card home screen, online/offline entry points, the three Quran modes and
settings navigation.

Quran text, tafsir and recitation providers are deliberately not fabricated. They must
be selected, verified for Hafs 'an Asim, completeness, verse numbering, attribution and
licensing before production integration. The visible Quran mode screens currently
identify these integration points rather than displaying unverified scripture.

## Architecture direction

Follow Android's recommended layered architecture and unidirectional data flow:
UI (Compose) -> screen state holder (ViewModel) -> repositories -> data sources.
Persist user preferences through DataStore in the data layer. Background playback
will use Media3 with a MediaSessionService and the system media notification.


## مدير التنزيلات الداخلي

تُدار الملفات التي يختارها المستخدم من داخل التطبيق عبر `AppDownloadManager`، ويُعرض سجلها في صفحة «من الهاتف».

- سجل التنزيلات محفوظ محلياً عبر Preferences DataStore.
- تُنفّذ التنزيلات في الخلفية باستخدام WorkManager مع شرط توفر الشبكة وإعادة المحاولة عند انقطاع الاتصال.
- يحتفظ العامل بملف جزئي `.part` ويستخدم HTTP Range لاستكمال التنزيل عندما يدعم المصدر ذلك.
- لا يُنقل الملف إلى مساحة المحتوى الجاهز دون اتصال إلا بعد التحقق من SHA-256.
- يدعم المدير الإيقاف المؤقت والاستئناف والإلغاء وإعادة المحاولة وحذف الملف المحلي.
- تحفظ الملفات في مساحة التطبيق الخاصة `filesDir/offline` ولا تحتاج إلى صلاحية تخزين عامة.

لا تُضاف روابط تنزيل أو بصمات تجريبية. يجب أن يزوّد كتالوج المصادر لاحقاً المدير برابط HTTPS وبصمة SHA-256 موثوقة لكل حزمة قبل إتاحتها للتنزيل.

## Online Quran flow

The online entry opens a full-screen connectivity check first. It checks Android's
active network capabilities and requires `NET_CAPABILITY_VALIDATED` before allowing
the user to continue. The displayed network quality is explicitly an estimate based
on Android's reported downstream bandwidth, not a synthetic speed test.

After connection validation, the user chooses one of the three Quran modes, searches
or selects a surah, selects one of six requested riwayat, and chooses a preferred
reciter. The preferred riwaya and reciter are persisted in DataStore and can be changed
from Settings.

The six riwaya and reciter names are selection metadata only at this stage. Audio previews
are intentionally disabled until each recording's riwaya, source, completeness and
licensing have been verified. Likewise, the reader currently exposes the agreed UI
controls, but real ayah text, tafsir, audio, image sharing and complete-sura download
remain blocked until trusted content sources and checksums are integrated. No sample
audio, Quran text, download URL or checksum is fabricated.

Android does not define a general runtime permission named "background download".
The app displays an in-app explanation before a future download request. The actual
transfer implementation must select the Android-supported background transfer API
for the device version and task duration (for example WorkManager for deferrable,
interruptible work, or a user-initiated data transfer job for eligible longer transfers
on Android 14+).


## Typography

The app-wide default typeface is Noto Kufi Arabic, bundled from the Google Fonts repository under the SIL Open Font License 1.1. The license is included at `src/main/assets/fonts/OFL.txt`.


## Interface typography and motion

The app uses the bundled Noto Kufi Arabic family through the Material 3 typography scale. Arabic sizes and line heights are tuned for legibility: display 32/44, 28/40, 24/36; headlines 24/36, 22/34, 20/32; titles 20/32, 18/28, 16/26; body 16/30, 14/26, 12/22; labels 14/24, 12/20, 11/18 (sp). Quran text content must use a dedicated verified Mushaf font/layout rather than treating the interface typeface as a Quran script font.

Home action cards expand to use the available screen area. Press feedback uses a restrained scale/elevation response and the standard Compose indication. Destination and online-flow changes use short fade/slide transitions. Motion should remain brief, purposeful, and respect system animation settings as these are refined.


## Reciter catalogue and complete-surah filtering

The reciter catalogue is loaded by riwaya from separate providers:

- Hafs 'an Asim: all Arabic audio editions exposed by AlQuran Cloud are inspected.
- Shubah, Warsh, Qalun, al-Duri 'an Abi Amr, and al-Susi: Quranpedia reciter and recitation records are imported using the explicit riwaya filter; the audio files are hosted by MP3Quran.net.

The selectable reciter list is fail-closed. A recitation appears only after all 114 surah recordings have been verified:
- Quranpedia surah-file records must contain exactly surahs 1 through 114, report `meta.total = 114`, match the selected mushaf ID, and provide valid ordered timing coverage for every ayah in every surah.
- AlQuran Cloud does not publish a surah-coverage field, so every surah endpoint is checked against its expected ayah count and every ayah audio URL must be HTTPS. The per-surah ayah URLs are retained in the catalogue entry.

The catalogue retains provider identifiers, names, riwaya, source, raw recitation metadata, and the audio URLs. Incomplete recitations are excluded from the selection list. The catalogue is fetched live when the reciter screen is opened; a persistent offline cache and integration of these new provider URLs into the playback/download pipeline remain separate follow-up work.


## Riwaya-aware reader and audio playback

The online reader now follows the saved riwaya and recitation selection:

- Hafs text and ayah-by-ayah audio are loaded from AlQuran Cloud.
- Shubah, Warsh, Qalun, al-Duri 'an Abi Amr, and al-Susi text are loaded from Quranpedia using the matching mushaf parameter. The returned mushaf identity and its Hafs ayah cross-reference are validated before display.
- The Quranpedia mushaf font URL is loaded and cached for the selected non-Hafs riwaya; the source text is displayed unchanged.
- A selected Quranpedia audio edition is accepted only when its explicit riwaya and mushaf ID match the displayed text. Its surah audio file is split into ayah clips using the provider's timing data. Repeated ayah passages are retained in heard order.
- Hafs playback continues to use AlQuran Cloud's per-ayah audio URLs. The app applies the explicitly selected Hafs provider policy while acknowledging that AlQuran Cloud's edition metadata does not itself expose a riwaya field.
- The playback controller rejects playlists that mix reciters, riwayat, or providers.

A provider's public API usage policy is not treated as permission to mirror or redistribute recordings. Offline audio downloads remain disabled for these newly connected provider URLs until source-specific download rights and integrity metadata are confirmed.
