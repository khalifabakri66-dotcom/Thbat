package com.quran.app.domain.model

enum class DownloadStatus { QUEUED, DOWNLOADING, PAUSED, VERIFYING, COMPLETED, FAILED, CANCELLED }

data class AppDownload(
    val id: String,
    val title: String,
    val fileName: String,
    val url: String,
    val sha256: String,
    val expectedBytes: Long = -1L,
    val downloadedBytes: Long = 0L,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val localPath: String? = null,
    val error: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val progress: Float
        get() = if (expectedBytes > 0L) (downloadedBytes.toFloat() / expectedBytes).coerceIn(0f, 1f) else 0f
}
