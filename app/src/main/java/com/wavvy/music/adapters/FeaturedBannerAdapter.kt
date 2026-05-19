package com.wavvy.music.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.load.resource.bitmap.CenterCrop
import com.bumptech.glide.load.resource.bitmap.RoundedCorners
import com.wavvy.music.R
import com.wavvy.music.records.SongResponse

class FeaturedBannerAdapter(
    private val items: List<SongResponse.Song>,
    private val onItemClick: (SongResponse.Song) -> Unit
) : RecyclerView.Adapter<FeaturedBannerAdapter.BannerViewHolder>() {

    inner class BannerViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivBanner: ImageView = view.findViewById(R.id.iv_banner)
        val tvTitle: TextView = view.findViewById(R.id.tv_banner_title)
        val tvSubtitle: TextView = view.findViewById(R.id.tv_banner_subtitle)

        init {
            view.setOnClickListener {
                onItemClick(items[adapterPosition])
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): BannerViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_featured_banner, parent, false)
        return BannerViewHolder(view)
    }

    override fun onBindViewHolder(holder: BannerViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitle.text = item.name
        holder.tvSubtitle.text = item.primaryArtists

        val imageUrl = item.image?.maxByOrNull { it.quality?.replace("x","")?.toIntOrNull() ?: 0 }?.url
        if (imageUrl != null) {
            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .transform(CenterCrop(), RoundedCorners(16))
                .into(holder.ivBanner)
        }
    }

    override fun getItemCount() = items.size
}
