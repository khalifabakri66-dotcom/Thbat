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
