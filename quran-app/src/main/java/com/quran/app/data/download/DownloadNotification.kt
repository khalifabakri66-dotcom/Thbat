package com.quran.app.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.format.Formatter
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import android.content.pm.ServiceInfo
import com.quran.app.R
import com.quran.app.domain.model.AppDownload

/**
 * Branded download notification for the Quran app.
 * Android still hosts the notification; RemoteViews supplies its app-owned layout.
 */
object DownloadNotification {
    const val CHANNEL_ID = "quran_downloads"
    private const val CHANNEL_NAME = "تنزيلات القرآن الكريم"

    fun foregroundInfo(
        context: Context,
        id: String,
        title: String,
        downloadedBytes: Long,
        totalBytes: Long
    ): ForegroundInfo {
        val notification = build(context, id, title, downloadedBytes, totalBytes, paused = false)
        val notificationId = notificationId(id)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    fun showPaused(context: Context, item: AppDownload) {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            notificationId(item.id),
            build(context, item.id, item.title, item.downloadedBytes, item.expectedBytes, paused = true)
        )
    }

    fun cancel(context: Context, id: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(notificationId(id))
    }

    private fun build(
        context: Context,
        id: String,
        title: String,
        downloadedBytes: Long,
        totalBytes: Long,
        paused: Boolean
    ): Notification {
        ensureChannel(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val knownTotal = totalBytes > 0L
        val percent = if (knownTotal) ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0
        val downloaded = Formatter.formatFileSize(context, downloadedBytes.coerceAtLeast(0L))
        val total = if (knownTotal) Formatter.formatFileSize(context, totalBytes) else "غير معروف"
        val sizeLine = "$downloaded / $total"
        val status = if (paused) "التنزيل متوقف مؤقتاً" else "يتم تنزيل الملف الصوتي..."

        val compact = RemoteViews(context.packageName, R.layout.notification_download_compact).apply {
            setTextViewText(R.id.download_app_name, context.getString(R.string.app_name))
            setTextViewText(R.id.download_title, title)
            setTextViewText(R.id.download_size, if (knownTotal) "$sizeLine · $percent%" else "$downloaded · جارٍ حساب الحجم")
            setProgressBar(R.id.download_progress, 100, percent, !knownTotal)
        }
        val expanded = RemoteViews(context.packageName, R.layout.notification_download_expanded).apply {
            setTextViewText(R.id.download_app_name, context.getString(R.string.app_name))
            setTextViewText(R.id.download_title, title)
            setTextViewText(R.id.download_status, status)
            setTextViewText(R.id.download_size, sizeLine)
            setTextViewText(R.id.download_percent, if (knownTotal) "$percent%" else "—")
            setProgressBar(R.id.download_progress, 100, percent, !knownTotal)
            setOnClickPendingIntent(R.id.download_cancel, actionIntent(context, id, DownloadActionReceiver.ACTION_CANCEL))
            setOnClickPendingIntent(R.id.download_pause, actionIntent(context, id, DownloadActionReceiver.ACTION_PAUSE))
            setOnClickPendingIntent(R.id.download_resume, actionIntent(context, id, DownloadActionReceiver.ACTION_RESUME))
            setViewVisibility(R.id.download_pause, if (paused) android.view.View.GONE else android.view.View.VISIBLE)
            setViewVisibility(R.id.download_resume, if (paused) android.view.View.VISIBLE else android.view.View.GONE)
        }

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_quran)
            .setContentTitle(title)
            .setContentText("$sizeLine · $percent%")
            .setCustomContentView(compact)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setProgress(100, percent, !knownTotal)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(!paused)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .build()
    }

    private fun actionIntent(context: Context, id: String, action: String): PendingIntent {
        val intent = Intent(context, DownloadActionReceiver::class.java).apply {
            this.action = action
            putExtra(DownloadActionReceiver.EXTRA_DOWNLOAD_ID, id)
        }
        val requestCode = 31 * id.hashCode() + action.hashCode()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_LOW).apply {
                        description = "إشعارات تقدم تنزيل السور الصوتية وإدارتها"
                        setShowBadge(false)
                    }
                )
            }
        }
    }

    private fun notificationId(id: String): Int = id.hashCode() and 0x7fffffff
}