package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import com.example.data.local.AlHatefDatabase
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.PhoneRepository
import com.example.ui.components.clearContactPhotoCache
import com.example.util.TelecomHelper

class AlHatefApp : Application() {
    lateinit var database: AlHatefDatabase
        private set
    lateinit var preferences: PreferencesManager
        private set
    lateinit var telecomHelper: TelecomHelper
        private set
    lateinit var repository: PhoneRepository
        private set

    override fun onCreate() {
        super.onCreate()
        database = AlHatefDatabase.getInstance(this)
        preferences = PreferencesManager(this)
        telecomHelper = TelecomHelper(this)
        repository = PhoneRepository(this, database.dao(), telecomHelper)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            clearContactPhotoCache()
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        clearContactPhotoCache()
    }
}
