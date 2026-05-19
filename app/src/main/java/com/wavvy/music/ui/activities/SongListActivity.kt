package com.wavvy.music.ui.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.wavvy.music.R
import com.wavvy.music.adapters.SongListAdapter
import com.wavvy.music.databinding.ActivitySongListBinding
import com.wavvy.music.network.ApiClient
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.RecommendationEngine
import com.wavvy.music.utils.SharedPrefsManager

class SongListActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySongListBinding
    private var listType: String? = null
    private var playlistName: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySongListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = android.graphics.Color.parseColor("#0A0A0A")
        window.navigationBarColor = android.graphics.Color.parseColor("#0A0A0A")

        listType = intent.getStringExtra("LIST_TYPE")
        playlistName = intent.getStringExtra("PLAYLIST_NAME")

        setupTitle()
        
        binding.btnCloseList.setOnClickListener {
            onBackPressed()
        }

        binding.rvSongList.layoutManager = LinearLayoutManager(this)
        loadData()
    }

    private fun setupTitle() {
        binding.tvListTitle.text = when (listType) {
            "RECENT" -> "Recently Played"
            "TRENDING" -> "Trending Now"
            "RECOMMENDED" -> "Recommended for You"
            "LIKED" -> "Liked Songs"
            "PLAYLIST" -> playlistName ?: "Playlist"
            else -> "Songs"
        }
    }

    private fun loadData() {
        when (listType) {
            "RECENT" -> {
                val songs = SharedPrefsManager.getRecentlyPlayed(this)
                setupAdapter(songs)
            }
            "LIKED" -> {
                val songs = SharedPrefsManager.getLikedSongs(this)
                setupAdapter(songs)
            }
            "PLAYLIST" -> {
                val playlists = SharedPrefsManager.getPlaylists(this)
                val pl = playlists.find { it.name == playlistName }
                setupAdapter(pl?.songs ?: emptyList())
            }
            "TRENDING" -> {
                showLoading()
                ApiClient.getTrending(
                    onSuccess = { songs ->
                        runOnUiThread {
                            hideLoading()
                            setupAdapter(songs)
                        }
                    },
                    onError = {
                        runOnUiThread {
                            hideLoading()
                            Toast.makeText(this, "Failed to load trending", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            }
            "RECOMMENDED" -> {
                showLoading()
                val recent = SharedPrefsManager.getRecentlyPlayed(this)
                RecommendationEngine.getRecommendations(this, recent) { songs ->
                    runOnUiThread {
                        hideLoading()
                        setupAdapter(songs)
                    }
                }
            }
        }
    }

    private fun setupAdapter(songs: List<SongResponse.Song>) {
        if (songs.isEmpty()) {
            Toast.makeText(this, "No songs found", Toast.LENGTH_SHORT).show()
            return
        }
        val adapter = SongListAdapter(songs) { song ->
            PlayerManager.playSong(song, songs)
        }
        binding.rvSongList.adapter = adapter
    }

    private fun showLoading() {
        binding.shimmerList.visibility = View.VISIBLE
        binding.shimmerList.startShimmer()
        binding.rvSongList.visibility = View.GONE
    }

    private fun hideLoading() {
        binding.shimmerList.visibility = View.GONE
        binding.shimmerList.stopShimmer()
        binding.rvSongList.visibility = View.VISIBLE
    }
}
