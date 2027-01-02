package com.quran.app.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.quran.app.MainActivity
import com.quran.app.R
import com.quran.app.domain.model.AppDownload
import com.quran.app.domain.model.DownloadStatus
import java.util.Locale

object QuranDownloadNotifications {
    const val CHANNEL_ID = "quran_downloads"
    const val ACTION_PAUSE = "com.quran.app.download.PAUSE"
    const val ACTION_RESUME = "com.quran.app.download.RESUME"
    const val ACTION_CANCEL = "com.quran.app.download.CANCEL"
    const val EXTRA_DOWNLOAD_ID = "download_id"

    fun notificationId(id: String): Int = (id.hashCode() and 0x7fffffff).coerceAtLeast(1)

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "تنزيلات القرآن الكريم", NotificationManager.IMPORTANCE_LOW)
                    .apply { description = "متابعة تنزيل السور وإدارة عملياتها" }
            )
        }
    }

    fun build(context: Context, item: AppDownload, percent: Int): Notification {
        ensureChannel(context)
        val paused = item.status == DownloadStatus.PAUSED
        val completed = item.status == DownloadStatus.COMPLETED
        val title = when {
            completed -> "اكتمل تنزيل " + item.title
            paused -> "التنزيل متوقف مؤقتاً"
            item.status == DownloadStatus.FAILED -> "تعذر تنزيل " + item.title
            else -> "جارٍ تنزيل " + item.title
        }
        val sizeText = formatBytes(item.downloadedBytes) + " / " +
            if (item.expectedBytes > 0) formatBytes(item.expectedBytes) else "جارٍ تحديد الحجم"
        val expanded = RemoteViews(context.packageName, R.layout.notification_quran_download).apply {
            setTextViewText(R.id.download_app_name, "القرآن الكريم")
            setTextViewText(R.id.download_title, title)
            setTextViewText(R.id.download_subtitle, item.fileName)
            setTextViewText(R.id.download_size, sizeText)
            setTextViewText(R.id.download_percent, if (item.expectedBytes > 0) "$percent%" else "—")
            setProgressBar(R.id.download_progress, 100, percent.coerceIn(0, 100), item.expectedBytes <= 0)
        }
        val compact = RemoteViews(context.packageName, R.layout.notification_quran_download_compact).apply {
            setTextViewText(R.id.download_compact_title, title)
            setTextViewText(R.id.download_compact_size, sizeText)
            setProgressBar(R.id.download_compact_progress, 100, percent.coerceIn(0, 100), item.expectedBytes <= 0)
        }
        val openIntent = PendingIntent.getActivity(
            context, notificationId(item.id) + 10,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setContentTitle(title)
            .setContentText(sizeText)
            .setContentIntent(openIntent)
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOnlyAlertOnce(true)
            .setOngoing(!paused && !completed && item.status != DownloadStatus.FAILED)
            .setAutoCancel(completed || item.status == DownloadStatus.FAILED)
            .setProgress(100, percent.coerceIn(0, 100), item.expectedBytes <= 0)

        if (!paused && !completed && item.status != DownloadStatus.FAILED) {
            builder.addAction(android.R.drawable.ic_media_pause, "إيقاف مؤقت", action(context, item.id, ACTION_PAUSE, 1))
        } else if (paused || item.status == DownloadStatus.FAILED) {
            builder.addAction(android.R.drawable.ic_media_play, "استكمال", action(context, item.id, ACTION_RESUME, 2))
        }
        if (!completed) {
            builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "إلغاء", action(context, item.id, ACTION_CANCEL, 3))
        }
        return builder.build()
    }

    fun show(context: Context, item: AppDownload) {
        val percent = if (item.expectedBytes > 0L) (item.downloadedBytes * 100 / item.expectedBytes).toInt() else 0
        runCatching { NotificationManagerCompat.from(context).notify(notificationId(item.id), build(context, item, percent)) }
    }

    fun cancel(context: Context, id: String) {
        NotificationManagerCompat.from(context).cancel(notificationId(id))
    }

    private fun action(context: Context, id: String, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, QuranDownloadActionReceiver::class.java)
            .setAction(action).putExtra(EXTRA_DOWNLOAD_ID, id)
        return PendingIntent.getBroadcast(
            context, notificationId(id) + requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 100) String.format(Locale.ROOT, "%.0f MB", mb)
        else String.format(Locale.ROOT, "%.1f MB", mb)
    }
}
