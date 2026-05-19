package com.wavvy.music.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.wavvy.music.R
import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.SharedPrefsManager

class SongListAdapter(
    private val songs: List<SongResponse.Song>,
    private val onClick: (SongResponse.Song) -> Unit
) : RecyclerView.Adapter<SongListAdapter.VH>() {

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val art: ImageView = v.findViewById(R.id.iv_list_song_art)
        val title: TextView = v.findViewById(R.id.tv_list_song_title)
        val artist: TextView = v.findViewById(R.id.tv_list_song_artist)
        val likeBtn: ImageButton = v.findViewById(R.id.btn_song_like)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_song_list, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val song = songs[position]
        val ctx = holder.itemView.context

        holder.title.text = song.name ?: ""
        holder.artist.text = song.primaryArtists ?: ""

        Glide.with(ctx)
            .load(song.image?.lastOrNull()?.url)
            .placeholder(R.drawable.headphone)
            .into(holder.art)

        // Like state
        val isLiked = SharedPrefsManager.isLiked(ctx, song.id ?: "")
        updateLikeIcon(holder, isLiked, ctx)

        holder.itemView.setOnClickListener { onClick(song) }

        holder.likeBtn.setOnClickListener {
            val nowLiked = SharedPrefsManager.toggleLike(ctx, song.id ?: "", song)
            updateLikeIcon(holder, nowLiked, ctx)
            holder.likeBtn.animate().scaleX(1.3f).scaleY(1.3f).setDuration(120)
                .withEndAction { holder.likeBtn.animate().scaleX(1f).scaleY(1f).setDuration(120).start() }
                .start()
        }
    }

    private fun updateLikeIcon(holder: VH, isLiked: Boolean, ctx: android.content.Context) {
        holder.likeBtn.setImageResource(
            if (isLiked) R.drawable.favorite_24px else R.drawable.favorite_outline_24px
        )
        holder.likeBtn.setColorFilter(
            ctx.getColor(if (isLiked) R.color.wavvy_pink else R.color.wavvy_text_secondary)
        )
    }

    override fun getItemCount() = songs.size
}
