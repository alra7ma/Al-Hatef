package com.example

import android.app.Application
import com.example.data.local.AlHatefDatabase
import com.example.data.prefs.PreferencesManager
import com.example.data.repository.PhoneRepository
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
}
