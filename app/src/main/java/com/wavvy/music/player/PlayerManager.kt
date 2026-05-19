package com.wavvy.music.player

import android.content.Context
import androidx.lifecycle.MutableLiveData
import androidx.media3.common.C
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.AudioAttributes
import com.wavvy.music.network.ApiClient
import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.SharedPrefsManager

/**
 * PlayerManager — singleton controlling ExoPlayer playback.
 *
 * YouTube Music flow:
 *  Songs from the API have NO downloadUrl (empty list).
 *  When playSong() is called it first fetches the stream URL from
 *  the backend's /stream endpoint (via yt-dlp), then plays.
 *
 * Stability fixes:
 *  - setHandleAudioBecomingNoisy(true)  → no random stops on headphone unplug
 *  - setWakeMode(WAKE_MODE_LOCAL)       → CPU stays awake during playback
 *  - AudioAttributes set properly       → correct audio focus behaviour
 *  - ensureInit()                       → auto-recovers if system kills the player
 */
object PlayerManager {

    // LiveData for UI
    val currentSong: MutableLiveData<SongResponse.Song?> = MutableLiveData(null)
    val isPlaying: MutableLiveData<Boolean> = MutableLiveData(false)
    val duration: MutableLiveData<Long> = MutableLiveData(0L)
    val currentIndex: MutableLiveData<Int> = MutableLiveData(0)
    val isLoadingStream: MutableLiveData<Boolean> = MutableLiveData(false)

    var isShuffle: Boolean = false
    var repeatMode: Int = 0  // 0=off, 1=one, 2=all

    private var player: ExoPlayer? = null
    var playlist: List<SongResponse.Song> = emptyList()
        private set
    private var appContext: Context? = null

    // ── Init / Recovery ───────────────────────────────────────────────────────

    fun init(context: Context) {
        appContext = context.applicationContext
        if (player == null) {
            player = ExoPlayer.Builder(context.applicationContext).build().apply {
                setHandleAudioBecomingNoisy(true)
                setWakeMode(C.WAKE_MODE_LOCAL)

                val audioAttrs = AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build()
                setAudioAttributes(audioAttrs, true)

                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(playing: Boolean) {
                        this@PlayerManager.isPlaying.postValue(playing)
                    }

                    override fun onPlaybackStateChanged(state: Int) {
                        when (state) {
                            Player.STATE_READY ->
                                this@PlayerManager.duration.postValue(this@apply.duration.coerceAtLeast(0L))
                            Player.STATE_ENDED -> when (repeatMode) {
                                1 -> { this@apply.seekTo(0); this@apply.play() }
                                else -> playNext()
                            }
                            else -> {}
                        }
                    }

                    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                        playNext()
                    }
                })
            }
        }
    }

    /** Call on every Activity.onResume() to recover a killed player. */
    fun ensureInit(context: Context) {
        appContext = context.applicationContext
        if (player == null) init(context)
    }

    // ── Playback ──────────────────────────────────────────────────────────────

    /**
     * Start playing a song.
     * If the song has no stream URL (YouTube Music songs), fetches it first via /stream.
     */
    fun playSong(song: SongResponse.Song, songs: List<SongResponse.Song>) {
        playlist = songs
        currentIndex.postValue(songs.indexOf(song).coerceAtLeast(0))
        currentSong.postValue(song)

        // Auto-recover player if killed
        if (player == null) appContext?.let { init(it) }

        val existingUrl = song.downloadUrl?.lastOrNull()?.url
        if (!existingUrl.isNullOrBlank()) {
            // Direct URL available (shouldn't happen with YTMusic, but handle gracefully)
            playUrl(existingUrl)
        } else {
            // Fetch stream URL via yt-dlp backend
            val videoId = song.videoId ?: song.id
            if (videoId.isNullOrBlank()) return

            isLoadingStream.postValue(true)
            ApiClient.getStreamUrl(
                videoId = videoId,
                onSuccess = { streamUrl ->
                    isLoadingStream.postValue(false)
                    playUrl(streamUrl)
                },
                onError = {
                    isLoadingStream.postValue(false)
                    // Try next song on failure
                    playNext()
                }
            )
        }

        // Save to recently played
        appContext?.let { SharedPrefsManager.addToRecentlyPlayed(it, song) }
    }

    private fun playUrl(url: String) {
        player?.let { p ->
            p.setMediaItem(MediaItem.fromUri(url))
            p.prepare()
            p.play()
        }
    }

    fun togglePlayPause() {
        if (player == null) appContext?.let { init(it) }
        player?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun playNext() {
        val idx = currentIndex.value ?: 0
        val list = if (isShuffle) playlist.shuffled() else playlist
        if (list.isEmpty()) return
        val nextIdx = if (repeatMode == 2) (idx + 1) % list.size
                      else (idx + 1).coerceAtMost(list.size - 1)
        if (nextIdx < list.size) playSong(list[nextIdx], list)
    }

    fun playPrevious() {
        val idx = currentIndex.value ?: 0
        val prevIdx = (idx - 1).coerceAtLeast(0)
        if (playlist.isNotEmpty()) playSong(playlist[prevIdx], playlist)
    }

    fun seekTo(posMs: Long) { player?.seekTo(posMs) }

    fun getCurrentPosition(): Long = player?.currentPosition ?: 0L

    fun toggleShuffle() { isShuffle = !isShuffle }

    fun cycleRepeat() { repeatMode = (repeatMode + 1) % 3 }

    fun release() {
        player?.release()
        player = null
    }
}
