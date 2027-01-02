package com.quran.app.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.quran.app.R
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class QuranDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val title = inputData.getString(KEY_TITLE) ?: return@withContext Result.failure()
        val sourceUrl = inputData.getString(KEY_URL) ?: return@withContext Result.failure()
        val requestedName = inputData.getString(KEY_FILE_NAME) ?: return@withContext Result.failure()
        val expectedSha256 = inputData.getString(KEY_SHA256)?.lowercase()
        val safeName = requestedName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(100)
        if (safeName.isBlank() || !sourceUrl.startsWith("https://")) return@withContext Result.failure()

        val directory = File(applicationContext.filesDir, DOWNLOAD_DIRECTORY).apply { mkdirs() }
        val partial = File(directory, "$safeName.part")
        val target = File(directory, safeName)
        var connection: HttpURLConnection? = null
        try {
            setForeground(createForegroundInfo(title, 0))
            connection = (URL(sourceUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                instanceFollowRedirects = true
                requestMethod = "GET"
                connect()
            }
            if (connection.url.protocol != "https") throw IOException("Insecure redirect rejected")
            val response = connection.responseCode
            if (response !in 200..299) throw IOException("HTTP $response")
            val total = connection.contentLengthLong
            var downloaded = 0L
            BufferedInputStream(connection.inputStream).use { input ->
                FileOutputStream(partial).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        if (isStopped) throw kotlinx.coroutines.CancellationException("Download cancelled")
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                        downloaded += count
                        val percent = if (total > 0) ((downloaded * 100) / total).toInt().coerceIn(0, 99) else 0
                        setProgress(workDataOf(KEY_PROGRESS to percent, KEY_DOWNLOADED to downloaded, KEY_TOTAL to total))
                        setForeground(createForegroundInfo(title, percent))
                    }
                    output.fd.sync()
                }
            }
            if (total > 0 && downloaded != total) throw IOException("Incomplete download")
            if (expectedSha256 != null && sha256(partial) != expectedSha256) {
                throw IOException("SHA-256 mismatch")
            }
            if (target.exists() && !target.delete()) throw IOException("Cannot replace existing file")
            if (!partial.renameTo(target)) throw IOException("Cannot finalize downloaded file")
            Result.success(workDataOf(KEY_FILE_NAME to safeName, KEY_PATH to target.absolutePath, KEY_TOTAL to downloaded))
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            partial.delete()
            throw cancelled
        } catch (error: IOException) {
            partial.delete()
            if (runAttemptCount < 4) Result.retry() else Result.failure(workDataOf("error" to (error.message ?: "Download failed")))
        } catch (error: Exception) {
            partial.delete()
            Result.failure(workDataOf("error" to (error.message ?: "Download failed")))
        } finally {
            connection?.disconnect()
        }
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { stream ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun createForegroundInfo(title: String, progress: Int): ForegroundInfo {
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "تنزيلات القرآن الكريم", NotificationManager.IMPORTANCE_LOW))
        }
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("تنزيل $title")
            .setContentText(if (progress > 0) "$progress%" else "جارٍ بدء التنزيل")
            .setProgress(100, progress, progress == 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(id.hashCode(), notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(id.hashCode(), notification)
        }
    }

    companion object {
        const val TAG = "quran-download"
        const val KEY_TITLE = "title"
        const val KEY_URL = "url"
        const val KEY_FILE_NAME = "file_name"
        const val KEY_SHA256 = "sha256"
        const val KEY_PROGRESS = "progress"
        const val KEY_DOWNLOADED = "downloaded"
        const val KEY_TOTAL = "total"
        const val KEY_PATH = "path"
        const val DOWNLOAD_DIRECTORY = "quran_downloads"
        private const val CHANNEL_ID = "quran_downloads"
    }
}
