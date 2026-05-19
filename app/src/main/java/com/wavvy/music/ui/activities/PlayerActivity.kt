package com.wavvy.music.ui.activities

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.wavvy.music.R
import com.wavvy.music.databinding.ActivityPlayerFullBinding
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.utils.SharedPrefsManager
import java.util.Locale
import java.util.concurrent.TimeUnit
import androidx.recyclerview.widget.LinearLayoutManager
import com.wavvy.music.adapters.SongListAdapter

class PlayerActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPlayerFullBinding
    private val handler = Handler(Looper.getMainLooper())
    private var progressRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPlayerFullBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = android.graphics.Color.parseColor("#0A0A0A")
        window.navigationBarColor = android.graphics.Color.parseColor("#0A0A0A")

        setupQueue()
        setupObservers()
        setupControls()
        startProgressUpdate()
    }

    private fun setupQueue() {
        binding.rvNextWave.layoutManager = LinearLayoutManager(this)
    }

    private fun setupObservers() {
        PlayerManager.currentSong.observe(this) { song ->
            song ?: return@observe
            binding.tvPlayerTitle.text = song.name ?: getString(R.string.unknown_album)
            binding.tvPlayerArtist.text = song.primaryArtists ?: getString(R.string.unknown_artist)

            // Main album art (no background blur needed anymore)
            Glide.with(this)
                .load(song.image?.lastOrNull()?.url)
                .placeholder(R.drawable.headphone)
                .into(binding.ivPlayerAlbumArt)

            // Check if liked
            val isLiked = SharedPrefsManager.isLiked(this, song.id ?: "")
            binding.ivLikeIcon.setImageResource(
                if (isLiked) R.drawable.favorite_24px else R.drawable.favorite_outline_24px
            )
            binding.ivLikeIcon.setColorFilter(
                if (isLiked) getColor(R.color.wavvy_pink) else getColor(R.color.white)
            )
            binding.tvLikeCount.text = if (isLiked) "Liked" else "Like"

            // Update Next WAVE queue
            updateQueue()
        }

        PlayerManager.isPlaying.observe(this) { isPlaying ->
            binding.btnPlayPause.setImageResource(
                if (isPlaying) R.drawable.baseline_pause_24 else R.drawable.play_arrow_24px
            )
        }

        PlayerManager.duration.observe(this) { duration ->
            binding.tvTimeTotal.text = formatTime(duration)
            binding.seekbarPlayer.max = duration.toInt()
        }
    }

    private fun setupControls() {
        binding.btnPlayerClose.setOnClickListener {
            onBackPressed()
        }

        binding.btnPlayPause.setOnClickListener {
            PlayerManager.togglePlayPause()
            // Scale animation feedback
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100)
                .withEndAction { it.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
                .start()
        }

        binding.btnNext.setOnClickListener {
            PlayerManager.playNext()
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100)
                .withEndAction { it.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
                .start()
        }

        binding.btnPrev.setOnClickListener {
            PlayerManager.playPrevious()
            it.animate().scaleX(0.85f).scaleY(0.85f).setDuration(100)
                .withEndAction { it.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
                .start()
        }

        binding.btnShuffle.setOnClickListener {
            PlayerManager.toggleShuffle()
            updateShuffleRepeatUI()
        }

        binding.btnRepeat.setOnClickListener {
            PlayerManager.cycleRepeat()
            updateShuffleRepeatUI()
        }

        binding.btnLikePill.setOnClickListener {
            val song = PlayerManager.currentSong.value ?: return@setOnClickListener
            val songId = song.id ?: return@setOnClickListener
            val isNowLiked = SharedPrefsManager.toggleLike(this, songId, song)
            binding.ivLikeIcon.setImageResource(
                if (isNowLiked) R.drawable.favorite_24px else R.drawable.favorite_outline_24px
            )
            binding.ivLikeIcon.setColorFilter(
                if (isNowLiked) getColor(R.color.wavvy_pink) else getColor(R.color.white)
            )
            binding.tvLikeCount.text = if (isNowLiked) "Liked" else "Like"
            // Pulse animation
            binding.btnLikePill.animate().scaleX(1.1f).scaleY(1.1f).setDuration(150)
                .withEndAction { binding.btnLikePill.animate().scaleX(1f).scaleY(1f).setDuration(150).start() }
                .start()
        }

        binding.btnAddLibraryPill.setOnClickListener {
            val song = PlayerManager.currentSong.value ?: return@setOnClickListener
            val bottomSheet = com.wavvy.music.ui.fragments.BottomSheetPlaylistFragment(song)
            bottomSheet.show(supportFragmentManager, "BottomSheetPlaylist")
        }

        binding.seekbarPlayer.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    binding.tvTimeCurrent.text = formatTime(progress.toLong())
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                seekBar?.progress?.let { PlayerManager.seekTo(it.toLong()) }
            }
        })
    }

    private fun updateQueue() {
        val currentIndex = PlayerManager.currentIndex.value ?: 0
        val playlist = PlayerManager.playlist
        
        val queueList = if (playlist.isNotEmpty() && currentIndex < playlist.size - 1) {
            playlist.subList(currentIndex + 1, playlist.size)
        } else {
            emptyList()
        }
        
        binding.rvNextWave.adapter = SongListAdapter(queueList) { song ->
            PlayerManager.playSong(song, playlist)
        }
        
        if (queueList.isEmpty()) {
            binding.queueSection.visibility = View.GONE
        } else {
            binding.queueSection.visibility = View.VISIBLE
        }
    }

    private fun startProgressUpdate() {
        progressRunnable = object : Runnable {
            override fun run() {
                val pos = PlayerManager.getCurrentPosition()
                binding.seekbarPlayer.progress = pos.toInt()
                binding.tvTimeCurrent.text = formatTime(pos)
                handler.postDelayed(this, 500L)
            }
        }
        handler.post(progressRunnable!!)
    }

    private fun updateShuffleRepeatUI() {
        val shuffleColor = if (PlayerManager.isShuffle)
            getColor(R.color.wavvy_pink) else getColor(R.color.wavvy_text_secondary)
        binding.btnShuffle.setColorFilter(shuffleColor)

        val repeatIcon = when (PlayerManager.repeatMode) {
            1 -> R.drawable.repeat_one_24px
            else -> R.drawable.repeat_24px
        }
        binding.btnRepeat.setImageResource(repeatIcon)
        val repeatColor = if (PlayerManager.repeatMode != 0)
            getColor(R.color.wavvy_pink) else getColor(R.color.wavvy_text_secondary)
        binding.btnRepeat.setColorFilter(repeatColor)
    }

    private fun formatTime(ms: Long): String {
        val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
        val seconds = TimeUnit.MILLISECONDS.toSeconds(ms) - TimeUnit.MINUTES.toSeconds(minutes)
        return String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        progressRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun finish() {
        super.finish()
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right)
    }
}
