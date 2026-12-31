package com.thabat.app.domain.model

data class AdhanAudioPreset(
    val id: String,
    val displayName: String,
    val archiveUrl: String,
    val requiresBundledRecording: Boolean
)

object AdhanAudioPresets {
    val default = AdhanAudioPreset(
        id = "HARAMAIN_MAKKAH",
        displayName = "أذان المسجد الحرام",
        archiveUrl = "https://haramain.info/",
        requiresBundledRecording = true
    )
}
