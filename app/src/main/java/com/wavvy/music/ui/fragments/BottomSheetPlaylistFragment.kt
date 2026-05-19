package com.wavvy.music.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.wavvy.music.R
import com.wavvy.music.adapters.PlaylistAdapter
import com.wavvy.music.databinding.BottomSheetPlaylistBinding
import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.SharedPrefsManager

class BottomSheetPlaylistFragment(
    private val song: SongResponse.Song
) : BottomSheetDialogFragment() {

    private var _binding: BottomSheetPlaylistBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetPlaylistBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        loadPlaylists()

        binding.btnCreatePlaylist.setOnClickListener {
            showCreatePlaylistDialog()
        }
    }

    private fun loadPlaylists() {
        val playlists = SharedPrefsManager.getPlaylists(requireContext())
        binding.rvBottomSheetPlaylists.layoutManager = LinearLayoutManager(requireContext())
        binding.rvBottomSheetPlaylists.adapter = PlaylistAdapter(playlists, onClick = { playlist ->
            SharedPrefsManager.addSongToPlaylist(requireContext(), playlist.name, song)
            Toast.makeText(context, "Added to ${playlist.name}", Toast.LENGTH_SHORT).show()
            dismiss()
        }, onPlaylistChanged = {
            loadPlaylists()
        })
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
                    SharedPrefsManager.addSongToPlaylist(requireContext(), name, song)
                    Toast.makeText(context, "Playlist created & song added!", Toast.LENGTH_SHORT).show()
                    dismiss()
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
