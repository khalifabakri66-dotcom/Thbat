package com.quran.app.data.download

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.quran.app.domain.model.AppDownload
import com.quran.app.domain.model.DownloadStatus
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.Flow

class AppDownloadManager(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)
    private val registry = DownloadRegistryRepository(appContext)

    val downloads: Flow<List<AppDownload>> = registry.downloads

    suspend fun enqueue(title: String, url: String, fileName: String, sha256: String): String {
        require(title.isNotBlank() && fileName.isNotBlank()) { "اسم التنزيل والملف مطلوبان" }
        require(url.startsWith("https://")) { "يجب أن يكون رابط المصدر آمناً (HTTPS)" }
        require(sha256.matches(Regex("[a-fA-F0-9]{64}"))) { "يجب توفير بصمة SHA-256 موثوقة" }
        val item = AppDownload(
            id = UUID.randomUUID().toString(), title = title.trim(), fileName = fileName,
            url = url, sha256 = sha256.lowercase()
        )
        registry.upsert(item)
        schedule(item)
        return item.id
    }

    suspend fun pause(id: String) {
        registry.update(id) { it.copy(status = DownloadStatus.PAUSED, error = null) }
        workManager.cancelUniqueWork(uniqueName(id))
    }

    suspend fun resume(id: String) {
        val item = registry.get(id) ?: return
        if (item.status !in setOf(DownloadStatus.PAUSED, DownloadStatus.FAILED, DownloadStatus.CANCELLED)) return
        registry.update(id) { it.copy(status = DownloadStatus.QUEUED, error = null) }
        schedule(item)
    }

    suspend fun retry(id: String) = resume(id)

    suspend fun cancel(id: String) {
        workManager.cancelUniqueWork(uniqueName(id))
        registry.get(id)?.let { item ->
            File(appContext.filesDir, "offline/$id.part").delete()
            item.localPath?.let { File(it).delete() }
        }
        registry.update(id) { it.copy(status = DownloadStatus.CANCELLED, downloadedBytes = 0L, localPath = null) }
    }

    suspend fun remove(id: String) {
        workManager.cancelUniqueWork(uniqueName(id))
        registry.get(id)?.let { item ->
            File(appContext.filesDir, "offline/$id.part").delete()
            item.localPath?.let { File(it).delete() }
        }
        registry.remove(id)
    }

    private fun schedule(item: AppDownload) {
        val request = OneTimeWorkRequestBuilder<AppDownloadWorker>()
            .setInputData(workDataOf(AppDownloadWorker.KEY_ID to item.id))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(TAG)
            .addTag(uniqueName(item.id))
            .build()
        workManager.enqueueUniqueWork(uniqueName(item.id), ExistingWorkPolicy.REPLACE, request)
    }

    private fun uniqueName(id: String) = "quran-download-$id"

    companion object { const val TAG = "quran-app-download" }
}
