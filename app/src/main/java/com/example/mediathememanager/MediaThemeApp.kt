package com.example.mediathememanager

import android.app.Application
import com.example.mediathememanager.data.AppDatabase
import com.example.mediathememanager.data.repository.ThemeRepository

class MediaThemeApp : Application() {
    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this) }
    val repository: ThemeRepository by lazy {
        ThemeRepository(database.themeDao(), database.nodeDao()) }
}
