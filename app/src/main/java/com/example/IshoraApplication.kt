package com.example

import android.app.Application
import com.example.data.SettingsRepository

class IshoraApplication : Application() {
    lateinit var settingsRepository: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
    }
}
