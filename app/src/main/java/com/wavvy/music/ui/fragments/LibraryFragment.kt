package com.wavvy.music.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.wavvy.music.R
import com.wavvy.music.adapters.PlaylistAdapter
import com.wavvy.music.adapters.SongListAdapter
import com.wavvy.music.databinding.FragmentLibraryBinding
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.utils.SharedPrefsManager

class LibraryFragment : Fragment() {

    private var _binding: FragmentLibraryBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLibraryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadLikedSongs()
        loadPlaylists()
        setupButtons()
    }

    override fun onResume() {
        super.onResume()
        // Refresh on return
        loadLikedSongs()
        loadPlaylists()
    }

    private fun loadLikedSongs() {
        val liked = SharedPrefsManager.getLikedSongs(requireContext())
        binding.tvLikedCount.text = getString(R.string.songs_count, liked.size)
        binding.cardLikedSongs.setOnClickListener {
            val intent = android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SongListActivity::class.java)
            intent.putExtra("LIST_TYPE", "LIKED")
            startActivity(intent)
        }
    }

    private fun loadPlaylists() {
        val playlists = SharedPrefsManager.getPlaylists(requireContext())
        if (playlists.isEmpty()) {
            binding.libraryEmptyState.visibility = View.VISIBLE
            binding.rvPlaylists.visibility = View.GONE
        } else {
            binding.libraryEmptyState.visibility = View.GONE
            binding.rvPlaylists.visibility = View.VISIBLE
            binding.rvPlaylists.layoutManager = LinearLayoutManager(requireContext())
            binding.rvPlaylists.adapter = PlaylistAdapter(playlists, onClick = { playlist ->
                val intent = android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SongListActivity::class.java)
                intent.putExtra("LIST_TYPE", "PLAYLIST")
                intent.putExtra("PLAYLIST_NAME", playlist.name)
                startActivity(intent)
            }, onPlaylistChanged = {
                loadPlaylists()
            })
        }
    }

    private fun setupButtons() {
        binding.btnCreatePlaylist.setOnClickListener { showCreatePlaylistDialog() }
        binding.btnCreateFirstPlaylist.setOnClickListener { showCreatePlaylistDialog() }
    }

    private fun showCreatePlaylistDialog() {
        val editText = EditText(requireContext()).apply {
            hint = getString(R.string.playlist_name_hint)
            setTextColor(resources.getColor(R.color.wavvy_text_primary, null))
            setHintTextColor(resources.getColor(R.color.wavvy_text_hint, null))
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(requireContext())
            .setTitle(getString(R.string.create_playlist))
            .setView(editText)
            .setPositiveButton(getString(R.string.create)) { _, _ ->
                val name = editText.text.toString().trim()
                if (name.isNotEmpty()) {
                    SharedPrefsManager.createPlaylist(requireContext(), name)
                    loadPlaylists()
                    Toast.makeText(context, "Playlist '$name' created!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
