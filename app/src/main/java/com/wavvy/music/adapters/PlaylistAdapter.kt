package com.wavvy.music.adapters

import android.app.AlertDialog
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageButton
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.wavvy.music.R
import com.wavvy.music.utils.SharedPrefsManager

class PlaylistAdapter(
    private var playlists: List<SharedPrefsManager.Playlist>,
    private val onClick: (SharedPrefsManager.Playlist) -> Unit,
    private val onPlaylistChanged: () -> Unit
) : RecyclerView.Adapter<PlaylistAdapter.VH>() {

    fun updateData(newPlaylists: List<SharedPrefsManager.Playlist>) {
        playlists = newPlaylists
        notifyDataSetChanged()
    }

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.tv_list_song_title)
        val count: TextView = v.findViewById(R.id.tv_list_song_artist)
        val btnMore: ImageButton = v.findViewById(R.id.btn_song_more)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song_list, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val playlist = playlists[position]
        holder.name.text = playlist.name
        holder.count.text = holder.itemView.context.getString(R.string.songs_count, playlist.songs.size)
        holder.itemView.setOnClickListener { onClick(playlist) }
        holder.itemView.findViewById<View>(R.id.btn_song_like)?.visibility = View.GONE
        
        holder.btnMore.setOnClickListener {
            val popup = PopupMenu(holder.itemView.context, holder.btnMore)
            popup.menu.add(0, 1, 0, "Rename")
            popup.menu.add(0, 2, 0, "Delete")
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    1 -> showRenameDialog(holder.itemView.context, playlist.name)
                    2 -> {
                        SharedPrefsManager.deletePlaylist(holder.itemView.context, playlist.name)
                        onPlaylistChanged()
                    }
                }
                true
            }
            popup.show()
        }
    }

    private fun showRenameDialog(ctx: Context, oldName: String) {
        val editText = EditText(ctx).apply {
            setText(oldName)
            setTextColor(resources.getColor(R.color.wavvy_text_primary, null))
            setPadding(48, 32, 48, 32)
        }
        AlertDialog.Builder(ctx)
            .setTitle("Rename Playlist")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                val newName = editText.text.toString().trim()
                if (newName.isNotEmpty() && newName != oldName) {
                    SharedPrefsManager.renamePlaylist(ctx, oldName, newName)
                    onPlaylistChanged()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun getItemCount() = playlists.size
}
