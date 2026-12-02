package com.sanobld.laststats

import android.app.Application
import com.sanobld.laststats.system.AndroidSystem

class LastStatsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
        AndroidPlatform.app = this
        // The hosts must exist before the shared start-up and before any background worker runs.
        AndroidSystem.install(this)
        AppBootstrap.start()
        AndroidSystem.createChannels()
    }

    companion object {
        lateinit var instance: LastStatsApp
            private set
    }
}
