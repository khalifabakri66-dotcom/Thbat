package com.quran.app.data.download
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
import com.quran.app.domain.model.DownloadStatus
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.ensureActive

class AppDownloadWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    private val registry = DownloadRegistryRepository(appContext)
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val id = inputData.getString(KEY_ID) ?: return@withContext Result.failure()
        val item = registry.get(id) ?: return@withContext Result.failure()
        val dir = File(applicationContext.filesDir, "offline").apply { mkdirs() }
        val name = item.fileName.substringAfterLast('/').substringAfterLast('\\').replace(Regex("[^A-Za-z0-9._-]"), "_")
        val part = File(dir, "$id.part")
        val target = File(dir, "${id}_$name")
        var connection: HttpURLConnection? = null
        try {
            require(item.url.startsWith("https://")) { "مصدر التنزيل يجب أن يستخدم HTTPS" }
            require(item.sha256.matches(Regex("[a-fA-F0-9]{64}"))) { "بصمة SHA-256 غير صالحة" }
            registry.update(id) { it.copy(status = DownloadStatus.DOWNLOADING, error = null) }
            setForeground(foreground(id, item.title, 0))
            var offset = if (part.exists()) part.length() else 0L
            connection = open(item.url, offset)
            if (offset > 0 && connection!!.responseCode != HttpURLConnection.HTTP_PARTIAL) {
                connection!!.disconnect(); part.delete(); offset = 0
                connection = open(item.url, 0)
            }
            check(connection!!.url.protocol == "https") { "رفض التحويل إلى اتصال غير آمن" }
            val code = connection!!.responseCode
            check(code == HttpURLConnection.HTTP_OK || code == HttpURLConnection.HTTP_PARTIAL) { "HTTP $code" }
            if (code == HttpURLConnection.HTTP_PARTIAL) {
                val rangeStart = connection!!.getHeaderField("Content-Range")?.substringAfter("bytes ")?.substringBefore("-")?.toLongOrNull()
                check(rangeStart == offset) { "استجابة الاستكمال لا تطابق موضع الملف الجزئي" }
            }
            val total = if (code == HttpURLConnection.HTTP_PARTIAL)
                connection!!.getHeaderField("Content-Range")?.substringAfterLast('/')?.toLongOrNull() ?: -1L
            else if (connection!!.contentLengthLong > 0) connection!!.contentLengthLong + offset else item.expectedBytes
            registry.update(id) { it.copy(expectedBytes = total) }
            connection!!.inputStream.use { input ->
                FileOutputStream(part, offset > 0).buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var last = offset
                    while (true) {
                        ensureActive()
                        val n = input.read(buffer); if (n < 0) break
                        output.write(buffer, 0, n); offset += n
                        if (offset - last >= 256 * 1024) {
                            last = offset
                            registry.update(id) { it.copy(downloadedBytes = offset) }
                            setProgress(workDataOf("downloaded" to offset, "total" to total))
                            setForeground(foreground(id, item.title, if (total > 0) (offset * 100 / total).toInt() else 0))
                        }
                    }
                }
            }
            check(total <= 0L || part.length() == total) { "اكتمل الاتصال قبل اكتمال الملف" }
            registry.update(id) { it.copy(status = DownloadStatus.VERIFYING, downloadedBytes = part.length()) }
            val digest = MessageDigest.getInstance("SHA-256")
            part.inputStream().buffered().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) { val n = input.read(buffer); if (n < 0) break; digest.update(buffer, 0, n) }
            }
            val hash = digest.digest().joinToString("") { "%02x".format(it) }
            check(hash.equals(item.sha256, true)) { "فشل التحقق من سلامة الملف (SHA-256)" }
            check(part.length() > 0) { "الملف فارغ" }
            if (target.exists()) target.delete()
            check(part.renameTo(target)) { "تعذر حفظ الملف" }
            registry.update(id) { it.copy(status = DownloadStatus.COMPLETED, downloadedBytes = target.length(),
                expectedBytes = target.length(), localPath = target.absolutePath, error = null) }
            Result.success()
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (e: java.io.IOException) {
            registry.update(id) { it.copy(status = DownloadStatus.QUEUED, error = "انقطع الاتصال؛ ستتم إعادة المحاولة تلقائياً") }
            Result.retry()
        }
        catch (e: Exception) {
            registry.update(id) { it.copy(status = DownloadStatus.FAILED, error = e.message ?: "تعذر إكمال التنزيل") }
            Result.failure(workDataOf("error" to (e.message ?: "download_failed")))
        } finally { connection?.disconnect() }
    }

    private fun open(url: String, offset: Long) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 20000; readTimeout = 30000; instanceFollowRedirects = true
        setRequestProperty("Accept-Encoding", "identity")
        if (offset > 0) setRequestProperty("Range", "bytes=$offset-")
        connect()
    }

    private fun foreground(id: String, title: String, percent: Int): ForegroundInfo {
        val channel = "quran_downloads"
        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) manager.createNotificationChannel(NotificationChannel(channel, "تنزيلات القرآن الكريم", NotificationManager.IMPORTANCE_LOW))
        val notification = NotificationCompat.Builder(applicationContext, channel)
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("تنزيل: $title").setContentText("$percent%")
            .setProgress(100, percent.coerceIn(0, 100), false).setOngoing(true).build()
        return if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(id.hashCode() and 0x7fffffff, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(id.hashCode() and 0x7fffffff, notification)
    }

    companion object { const val KEY_ID = "download_id" }
}
