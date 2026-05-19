package com.wavvy.music.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.wavvy.music.R
import com.wavvy.music.records.SongResponse

class SongCardAdapter(
    private val songs: List<SongResponse.Song>,
    private val onClick: (SongResponse.Song) -> Unit
) : RecyclerView.Adapter<SongCardAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val art: ImageView = v.findViewById(R.id.iv_song_art)
        val title: TextView = v.findViewById(R.id.tv_song_title)
        val artist: TextView = v.findViewById(R.id.tv_song_artist)
        val playBtn: ImageView = v.findViewById(R.id.iv_play_overlay)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song_card, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val song = songs[position]
        holder.title.text = song.name ?: ""
        holder.artist.text = song.primaryArtists ?: ""

        Glide.with(holder.itemView.context)
            .load(song.image?.lastOrNull()?.url)
            .placeholder(R.drawable.headphone)
            .into(holder.art)

        holder.itemView.setOnClickListener {
            it.animate().scaleX(0.95f).scaleY(0.95f).setDuration(100)
                .withEndAction { it.animate().scaleX(1f).scaleY(1f).setDuration(100).start() }
                .start()
            onClick(song)
        }
        holder.playBtn.setOnClickListener { onClick(song) }
    }

    override fun getItemCount() = songs.size
}
