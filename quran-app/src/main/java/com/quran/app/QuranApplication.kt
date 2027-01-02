package com.quran.app

import android.app.Application
import android.content.Context
import com.quran.app.data.download.AppDownloadManager
import com.quran.app.data.preferences.UserPreferencesRepository
import com.quran.app.data.remote.AlQuranCloudRecitersRepository
import com.quran.app.data.remote.AlQuranCloudTafsirEditionsRepository

/**
 * Application-scoped dependency container.
 *
 * Keeps repositories and managers out of Composables and ViewModels' Android
 * lifecycle dependencies while providing one shared source of app data.
 */
class QuranApplication : Application() {
    lateinit var container: QuranAppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = QuranAppContainer(applicationContext)
    }
}

class QuranAppContainer(context: Context) {
    val userPreferencesRepository = UserPreferencesRepository(context)
    val reciterCatalogueRepository = AlQuranCloudRecitersRepository()
    val tafsirEditionsRepository = AlQuranCloudTafsirEditionsRepository()
    val appDownloadManager = AppDownloadManager(context)
}
