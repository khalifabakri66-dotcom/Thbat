package com.quran.app.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_DOWNLOAD_ID) ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val manager = AppDownloadManager(appContext)
                when (intent.action) {
                    ACTION_PAUSE -> {
                        manager.pause(id)
                        DownloadRegistryRepository(appContext).get(id)?.let {
                            DownloadNotification.showPaused(appContext, it)
                        }
                    }
                    ACTION_RESUME -> {
                        DownloadNotification.cancel(appContext, id)
                        manager.resume(id)
                    }
                    ACTION_CANCEL -> {
                        manager.cancel(id)
                        DownloadNotification.cancel(appContext, id)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_DOWNLOAD_ID = "download_id"
        const val ACTION_PAUSE = "com.quran.app.action.DOWNLOAD_PAUSE"
        const val ACTION_RESUME = "com.quran.app.action.DOWNLOAD_RESUME"
        const val ACTION_CANCEL = "com.quran.app.action.DOWNLOAD_CANCEL"
    }
}