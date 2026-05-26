package com.frank_feng.mydoc

import android.app.Application
import com.frank_feng.mydoc.data.AppDatabase
import com.frank_feng.mydoc.data.repository.ThemeRepository

class MediaThemeApp : Application() {
    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(this) }
    val repository: ThemeRepository by lazy {
        ThemeRepository(database.themeDao(), database.nodeDao()) }
}
