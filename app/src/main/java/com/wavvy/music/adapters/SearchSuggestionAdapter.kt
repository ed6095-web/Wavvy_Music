package com.wavvy.music.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.wavvy.music.R

/**
 * Unified adapter for:
 *  - TYPE_HEADER: section labels (Recent Searches / Suggestions)
 *  - TYPE_HISTORY: past search queries (with clock icon)
 *  - TYPE_SUGGESTION: live suggestion text (with search icon + fill arrow)
 */
class SearchSuggestionAdapter(
    private val onSuggestionClick: (String) -> Unit,
    private val onFillClick: (String) -> Unit,
    private val onClearHistory: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_HISTORY = 1
        const val TYPE_SUGGESTION = 2
    }

    sealed class Item {
        data class Header(val title: String, val showClear: Boolean = false) : Item()
        data class History(val query: String) : Item()
        data class Suggestion(val text: String) : Item()
    }

    private var items: List<Item> = emptyList()

    fun submitHistory(history: List<String>) {
        val newItems = mutableListOf<Item>()
        if (history.isNotEmpty()) {
            newItems.add(Item.Header("Recent Searches", showClear = true))
            history.forEach { newItems.add(Item.History(it)) }
        }
        items = newItems
        notifyDataSetChanged()
    }

    fun submitSuggestions(suggestions: List<String>, songs: List<com.wavvy.music.records.SongResponse.Song>) {
        val newItems = mutableListOf<Item>()
        if (suggestions.isNotEmpty()) {
            suggestions.forEach { newItems.add(Item.Suggestion(it)) }
        }
        items = newItems
        notifyDataSetChanged()
    }

    fun clear() {
        items = emptyList()
        notifyDataSetChanged()
    }

    override fun getItemViewType(position: Int) = when (items[position]) {
        is Item.Header -> TYPE_HEADER
        is Item.History -> TYPE_HISTORY
        is Item.Suggestion -> TYPE_SUGGESTION
    }

    override fun getItemCount() = items.size

    // ── ViewHolder classes ──────────────────────────────────────────────────

    inner class HeaderVH(v: View) : RecyclerView.ViewHolder(v) {
        val tvTitle: TextView = v.findViewById(R.id.tv_section_header)
        val tvClear: TextView = v.findViewById(R.id.tv_section_action)
    }

    inner class RowVH(v: View) : RecyclerView.ViewHolder(v) {
        val ivIcon: ImageView = v.findViewById(R.id.iv_suggestion_icon)
        val tvText: TextView = v.findViewById(R.id.tv_suggestion_text)
        val ivFill: ImageView = v.findViewById(R.id.iv_suggestion_fill)
    }

    // ── Inflation ───────────────────────────────────────────────────────────

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inf = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_HEADER -> HeaderVH(inf.inflate(R.layout.item_search_header, parent, false))
            else -> RowVH(inf.inflate(R.layout.item_search_suggestion, parent, false))
        }
    }

    // ── Binding ─────────────────────────────────────────────────────────────

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is Item.Header -> {
                val vh = holder as HeaderVH
                vh.tvTitle.text = item.title
                if (item.showClear) {
                    vh.tvClear.visibility = View.VISIBLE
                    vh.tvClear.setOnClickListener { onClearHistory() }
                } else {
                    vh.tvClear.visibility = View.GONE
                }
            }
            is Item.History -> {
                val vh = holder as RowVH
                vh.tvText.text = item.query
                vh.ivIcon.setImageResource(R.drawable.search_24px)
                vh.ivIcon.setColorFilter(0x888888.or(0xFF000000.toInt()))
                // clock tint stays gray; fill arrow fills back the query
                vh.ivFill.visibility = View.VISIBLE
                vh.itemView.setOnClickListener { onSuggestionClick(item.query) }
                vh.ivFill.setOnClickListener { onFillClick(item.query) }
            }
            is Item.Suggestion -> {
                val vh = holder as RowVH
                vh.tvText.text = item.text
                vh.ivIcon.setImageResource(R.drawable.search_24px)
                vh.ivFill.visibility = View.VISIBLE
                vh.itemView.setOnClickListener { onSuggestionClick(item.text) }
                vh.ivFill.setOnClickListener { onFillClick(item.text) }
            }
        }
    }
}
