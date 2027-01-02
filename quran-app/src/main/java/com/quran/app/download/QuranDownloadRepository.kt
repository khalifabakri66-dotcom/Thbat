package com.quran.app.download

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.getWorkInfosByTagFlow
import androidx.work.workDataOf
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.Flow

data class DownloadRequest(
    val title: String,
    val url: String,
    val fileName: String,
    val sha256: String? = null
)

class QuranDownloadRepository(context: Context) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    val downloads: Flow<List<WorkInfo>> = workManager.getWorkInfosByTagFlow(QuranDownloadWorker.TAG)

    fun enqueue(request: DownloadRequest): UUID {
        require(request.url.startsWith("https://")) { "Downloads must use HTTPS" }
        require(request.title.isNotBlank() && request.fileName.isNotBlank())
        val data = workDataOf(
            QuranDownloadWorker.KEY_TITLE to request.title,
            QuranDownloadWorker.KEY_URL to request.url,
            QuranDownloadWorker.KEY_FILE_NAME to request.fileName,
            QuranDownloadWorker.KEY_SHA256 to request.sha256
        )
        val constraints = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        val work = OneTimeWorkRequestBuilder<QuranDownloadWorker>()
            .setInputData(data)
            .setConstraints(constraints)
            .addTag(QuranDownloadWorker.TAG)
            .setBackoffCriteria( androidx.work.BackoffPolicy.EXPONENTIAL, 20, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork("quran-download-${request.fileName}", ExistingWorkPolicy.KEEP, work)
        return work.id
    }

    fun cancel(id: UUID) = workManager.cancelWorkById(id)

    fun retry(info: WorkInfo) {
        if (info.state != WorkInfo.State.FAILED) return
        val request = OneTimeWorkRequest.Builder(QuranDownloadWorker::class.java)
            .setInputData(info.inputData)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .addTag(QuranDownloadWorker.TAG)
            .build()
        workManager.enqueue(request)
    }

    fun delete(info: WorkInfo) {
        workManager.cancelWorkById(info.id)
        val name = info.outputData.getString(QuranDownloadWorker.KEY_FILE_NAME)
            ?: info.inputData.getString(QuranDownloadWorker.KEY_FILE_NAME)
            ?: return
        val safeName = name.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_").take(100)
        File(File(appContext.filesDir, QuranDownloadWorker.DOWNLOAD_DIRECTORY), safeName).delete()
        File(File(appContext.filesDir, QuranDownloadWorker.DOWNLOAD_DIRECTORY), "$safeName.part").delete()
    }
}
