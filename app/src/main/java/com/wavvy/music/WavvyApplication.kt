package com.wavvy.music

import android.app.Application
import android.content.Intent
import android.os.Build
import com.wavvy.music.player.MusicService
import com.wavvy.music.player.PlayerManager

class WavvyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        
        // Initialize player
        PlayerManager.init(this)
        
        // Start foreground service for background playback
        val intent = Intent(this, MusicService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
    }
}
