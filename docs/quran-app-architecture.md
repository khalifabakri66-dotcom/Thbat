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
- Audio candidates are deliberately distinct from playable tracks. The provider's public edition metadata documents reciter/edition identity, but does not provide sufficient explicit riwaya evidence or a recording licence grant. Candidates must not be passed to the player until both are independently verified and recorded in `VerifiedAudioTrack`.
- The playback controller accepts only a complete ordered playlist of evidence-bearing tracks. Each media item carries surah/ayah metadata, allowing the current ayah to be updated on Media3 media-item transitions rather than by an estimated timer.
- No guessed audio URL, cross-riwaya fallback, placeholder recording, or incomplete surah playlist is permitted.
- Current implementation status: API candidate discovery and structural validation are implemented; production playback remains gated pending evidence for riwaya compatibility and licensing for each enabled edition.
