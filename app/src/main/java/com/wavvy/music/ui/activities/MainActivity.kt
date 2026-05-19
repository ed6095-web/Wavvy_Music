package com.wavvy.music.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.wavvy.music.R
import com.wavvy.music.player.MusicService
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.ui.fragments.HomeFragment
import com.wavvy.music.ui.fragments.LibraryFragment
import com.wavvy.music.ui.fragments.SearchFragment

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_wavvy_main)

        bottomNav = findViewById(R.id.bottom_nav)

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(HomeFragment())
                R.id.nav_search -> loadFragment(SearchFragment())
                R.id.nav_library -> loadFragment(LibraryFragment())
                else -> false
            }
        }

        if (savedInstanceState == null) {
            bottomNav.selectedItemId = R.id.nav_home
        }

        // ── Modern back press handling ────────────────────────────────────
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (bottomNav.selectedItemId != R.id.nav_home) {
                    // Not on Home → go to Home first
                    bottomNav.selectedItemId = R.id.nav_home
                } else {
                    // Already on Home → actually go back / minimize
                    isEnabled = false           // disable this callback temporarily
                    onBackPressedDispatcher.onBackPressed()  // let system handle it
                    isEnabled = true            // re-enable for next time
                }
            }
        })

        // MiniPlayer click to open PlayerActivity
        val miniPlayerCard = findViewById<View>(R.id.miniPlayer)
        miniPlayerCard?.setOnClickListener {
            val intent = android.content.Intent(this, PlayerActivity::class.java)
            startActivity(intent)
        }

        setupMiniPlayerObservers()
    }

    override fun onResume() {
        super.onResume()
        // Re-initialize PlayerManager if it was killed by system
        PlayerManager.ensureInit(applicationContext)
        // Ensure MusicService is always running so notifications & background playback work
        startService(Intent(this, MusicService::class.java))
    }

    private fun setupMiniPlayerObservers() {
        val tvMiniTitle = findViewById<TextView>(R.id.mini_player_title)
        val tvMiniArtist = findViewById<TextView>(R.id.mini_player_artist)
        val ivMiniArt = findViewById<ImageView>(R.id.mini_player_album_art)
        val btnMiniPlayPause = findViewById<ImageButton>(R.id.mini_player_play_pause)
        val miniPlayerCard = findViewById<View>(R.id.miniPlayer)

        PlayerManager.currentSong.observe(this) { song ->
            if (song == null) {
                miniPlayerCard?.visibility = View.GONE
                return@observe
            }
            miniPlayerCard?.visibility = View.VISIBLE
            tvMiniTitle?.text = song.name ?: getString(R.string.unknown_album)
            tvMiniArtist?.text = song.primaryArtists ?: getString(R.string.unknown_artist)

            ivMiniArt?.let {
                Glide.with(this)
                    .load(song.image?.lastOrNull()?.url)
                    .placeholder(R.drawable.headphone)
                    .transform(RoundedCorners(12))
                    .into(it)
            }
        }

        PlayerManager.isPlaying.observe(this) { isPlaying ->
            btnMiniPlayPause?.setImageResource(
                if (isPlaying) R.drawable.baseline_pause_24 else R.drawable.play_arrow_24px
            )
        }

        btnMiniPlayPause?.setOnClickListener {
            PlayerManager.togglePlayPause()
        }
    }

    private fun loadFragment(fragment: Fragment): Boolean {
        supportFragmentManager.beginTransaction()
            .replace(R.id.nav_host_fragment, fragment)
            .commit()
        return true
    }
}
