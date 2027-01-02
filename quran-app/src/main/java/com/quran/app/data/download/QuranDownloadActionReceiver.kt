package com.quran.app.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class QuranDownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(QuranDownloadNotifications.EXTRA_DOWNLOAD_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager = AppDownloadManager(appContext)
                when (intent.action) {
                    QuranDownloadNotifications.ACTION_PAUSE -> manager.pause(id)
                    QuranDownloadNotifications.ACTION_RESUME -> manager.resume(id)
                    QuranDownloadNotifications.ACTION_CANCEL -> manager.cancel(id)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
