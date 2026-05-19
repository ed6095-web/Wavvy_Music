package com.wavvy.music.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.wavvy.music.R
import com.wavvy.music.records.SongResponse
import com.wavvy.music.ui.activities.PlayerActivity
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.MediaMetadataCompat
import androidx.lifecycle.Observer

/**
 * MusicService — Foreground service for background playback.
 * ✅ Fix: startForeground() is always called to prevent system killing the app.
 * ✅ Fix: Notification includes play/pause, next controls.
 * ✅ Fix: Android 12+ foreground service type declared in manifest.
 */
class MusicService : Service() {

    private val binder = MusicBinder()
    private val NOTIFICATION_ID = 1001
    private val CHANNEL_ID = "wavvy_playback"
    private lateinit var mediaSession: MediaSessionCompat
    
    private val songObserver = Observer<SongResponse.Song?> { song ->
        song?.let {
            updateNotification(
                it.name ?: "Unknown",
                it.primaryArtists ?: "Unknown Artist",
                it.image?.lastOrNull()?.url,
                PlayerManager.isPlaying.value == true
            )
        }
    }
    
    private val playingObserver = Observer<Boolean> { isPlaying ->
        PlayerManager.currentSong.value?.let { song ->
            updateNotification(
                song.name ?: "Unknown",
                song.primaryArtists ?: "Unknown Artist",
                song.image?.lastOrNull()?.url,
                isPlaying
            )
        }
    }

    inner class MusicBinder : Binder() {
        fun getService(): MusicService = this@MusicService
    }

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSessionCompat(this, "WavvyMediaSession")
        mediaSession.isActive = true
        
        PlayerManager.init(this)
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification(null, false))
        
        PlayerManager.currentSong.observeForever(songObserver)
        PlayerManager.isPlaying.observeForever(playingObserver)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlayerManager.togglePlayPause()
            ACTION_NEXT -> PlayerManager.playNext()
            ACTION_PREV -> PlayerManager.playPrevious()
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    fun updateNotification(title: String, artist: String, artUrl: String?, isPlaying: Boolean) {
        Glide.with(this)
            .asBitmap()
            .load(artUrl)
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    // Update MediaSession metadata
                    val metadataBuilder = MediaMetadataCompat.Builder()
                        .putString(MediaMetadataCompat.METADATA_KEY_TITLE, title)
                        .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, artist)
                        .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, resource)
                    mediaSession.setMetadata(metadataBuilder.build())

                    val notification = buildNotification(resource, isPlaying, title, artist)
                    val nm = getSystemService(NotificationManager::class.java)
                    nm?.notify(NOTIFICATION_ID, notification)
                }
                override fun onLoadCleared(placeholder: Drawable?) {}
            })
    }

    private fun buildNotification(
        art: Bitmap? = null,
        isPlaying: Boolean = false,
        title: String = "Wavvy",
        artist: String = ""
    ): Notification {
        val playerIntent = Intent(this, PlayerActivity::class.java)
        val contentPendingIntent = PendingIntent.getActivity(
            this, 0, playerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val playPauseIcon = if (isPlaying) R.drawable.baseline_pause_24 else R.drawable.play_arrow_24px
        val playPauseAction = buildAction(ACTION_PLAY_PAUSE, "Play/Pause", playPauseIcon)
        val prevAction = buildAction(ACTION_PREV, "Previous", R.drawable.skip_previous_24px)
        val nextAction = buildAction(ACTION_NEXT, "Next", R.drawable.skip_next_24px)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setLargeIcon(art)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(contentPendingIntent)
            .addAction(prevAction)
            .addAction(playPauseAction)
            .addAction(nextAction)
            .setStyle(
                androidx.media.app.NotificationCompat.MediaStyle()
                    .setShowActionsInCompactView(0, 1, 2)
                    .setMediaSession(mediaSession.sessionToken)
            )
            .setOnlyAlertOnce(true)
            .setOngoing(isPlaying)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun buildAction(actionStr: String, label: String, icon: Int): NotificationCompat.Action {
        val intent = Intent(this, MusicService::class.java).apply { action = actionStr }
        val pi = PendingIntent.getService(
            this, actionStr.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Action(icon, label, pi)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Do NOT stop the service when user swipes away the app.
        // This keeps background playback alive. Android will still show the notification.
        // The service will be cleaned up naturally when the player finishes or user dismisses.
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        PlayerManager.currentSong.removeObserver(songObserver)
        PlayerManager.isPlaying.removeObserver(playingObserver)
        mediaSession.isActive = false
        mediaSession.release()
        PlayerManager.release()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.wavvy.music.PLAY_PAUSE"
        const val ACTION_NEXT = "com.wavvy.music.NEXT"
        const val ACTION_PREV = "com.wavvy.music.PREV"
    }
}
