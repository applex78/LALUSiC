package com.lalusic

import android.app.Application
import com.lalusic.data.db.AppDatabase
import com.lalusic.data.prefs.SettingsStore
import com.lalusic.player.PlayerConnection

class LALusicApp : Application() {

    lateinit var database: AppDatabase
        private set
    lateinit var settings: SettingsStore
        private set
    lateinit var player: PlayerConnection
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.get(this)
        settings = SettingsStore(this)
        player = PlayerConnection(this)
        player.connect()
    }
}
