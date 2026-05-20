package com.example.mediathememanager

import android.app.Application
import com.example.mediathememanager.data.AppDatabase

class MediaThemeApp : Application() {
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
}
