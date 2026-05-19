package com.wavvy.music.ui.activities

import android.content.Context
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.chip.Chip
import com.wavvy.music.R
import com.wavvy.music.databinding.ActivityOnboardingBinding
import com.wavvy.music.utils.SharedPrefsManager

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private val totalSteps = 3

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        window.statusBarColor = android.graphics.Color.parseColor("#0A0A0A")
        window.navigationBarColor = android.graphics.Color.parseColor("#0A0A0A")

        // Set up ViewPager with 3 steps
        binding.onboardingPager.adapter = OnboardingAdapter(this)
        binding.onboardingPager.isUserInputEnabled = false

        updateDots(0)

        binding.btnNext.setOnClickListener { handleNext() }
        binding.btnSkip.setOnClickListener { finishOnboarding() }
    }

    private fun handleNext() {
        val current = binding.onboardingPager.currentItem

        when (current) {
            0 -> {
                // Validate name on step 1
                val fragment = supportFragmentManager.findFragmentByTag("f0") as? Step1NameFragment
                val name = fragment?.getName() ?: ""
                if (name.isBlank()) {
                    Toast.makeText(this, "Please enter your name", Toast.LENGTH_SHORT).show()
                    return
                }
                // Move to step 2
                binding.onboardingPager.currentItem = 1
                updateDots(1)
            }
            1 -> {
                // Save singers and move to step 3
                val fragment = supportFragmentManager.findFragmentByTag("f1") as? Step2SingersFragment
                val singers = fragment?.getSelectedSingers() ?: emptyList()
                // Save all collected data so far
                val nameFrag = supportFragmentManager.findFragmentByTag("f0") as? Step1NameFragment
                val name = nameFrag?.getName() ?: ""
                val singersStr = singers.joinToString(", ")
                SharedPrefsManager.saveUserProfile(this,
                    SharedPrefsManager.UserProfile(name, "", singersStr))

                binding.onboardingPager.currentItem = 2
                updateDots(2)
                binding.btnNext.text = "Get Started"
            }
            2 -> {
                // Save genres and finish
                val fragment = supportFragmentManager.findFragmentByTag("f2") as? Step3GenresFragment
                val genres = fragment?.getSelectedGenres() ?: emptyList()
                val current = SharedPrefsManager.getUserProfile(this)
                SharedPrefsManager.saveUserProfile(this,
                    SharedPrefsManager.UserProfile(
                        current?.name ?: "",
                        genres.joinToString(", "),
                        current?.singers ?: ""
                    ))
                finishOnboarding()
            }
        }
    }

    private fun finishOnboarding() {
        // Mark onboarding as done
        getSharedPreferences("wavvy_prefs", Context.MODE_PRIVATE)
            .edit().putBoolean("onboarding_done", true).apply()
        startActivity(android.content.Intent(this, MainActivity::class.java))
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        finish()
    }

    private fun updateDots(step: Int) {
        val pink = getColor(R.color.wavvy_pink)
        val gray = getColor(R.color.wavvy_text_hint)
        binding.dot1.setBackgroundColor(if (step == 0) pink else gray)
        binding.dot2.setBackgroundColor(if (step == 1) pink else gray)
        binding.dot3.setBackgroundColor(if (step == 2) pink else gray)
    }

    // ── ViewPager Adapter ─────────────────────────────────────────────────

    inner class OnboardingAdapter(fa: FragmentActivity) : FragmentStateAdapter(fa) {
        override fun getItemCount() = totalSteps
        override fun createFragment(position: Int) = when (position) {
            0 -> Step1NameFragment()
            1 -> Step2SingersFragment()
            else -> Step3GenresFragment()
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
//  Step 1 — Name
// ─────────────────────────────────────────────────────────────────────────────

class Step1NameFragment : Fragment() {
    private var etName: EditText? = null

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        val v = inf.inflate(R.layout.onboard_step1_name, c, false)
        etName = v.findViewById(R.id.et_onboard_name)
        // Pre-fill if already set
        val profile = SharedPrefsManager.getUserProfile(requireContext())
        if (!profile?.name.isNullOrBlank()) etName?.setText(profile?.name)
        return v
    }

    fun getName() = etName?.text?.toString()?.trim() ?: ""
}

// ─────────────────────────────────────────────────────────────────────────────
//  Step 2 — Singer Selection
// ─────────────────────────────────────────────────────────────────────────────

class Step2SingersFragment : Fragment() {

    private val popularSingers = listOf(
        "Arijit Singh", "Shreya Ghoshal", "Sonu Nigam", "Neha Kakkar",
        "Kumar Sanu", "Alka Yagnik", "Udit Narayan", "Sunidhi Chauhan",
        "Jubin Nautiyal", "Darshan Raval", "Armaan Malik", "Atif Aslam",
        "Badshah", "Yo Yo Honey Singh", "Diljit Dosanjh", "Guru Randhawa",
        "Shreya Ghoshal", "KK", "Mohit Chauhan", "Vishal Dadlani"
    )

    private val selectedSingers = mutableSetOf<String>()
    private var chipGroup: com.google.android.material.chip.ChipGroup? = null
    private var adapter: OnboardOptionAdapter? = null

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        val v = inf.inflate(R.layout.onboard_step2_singers, c, false)
        chipGroup = v.findViewById(R.id.chip_group_selected_singers)
        val rv = v.findViewById<RecyclerView>(R.id.rv_popular_singers)
        val searchEt = v.findViewById<EditText>(R.id.et_singer_search)

        adapter = OnboardOptionAdapter(popularSingers.toMutableList()) { singer, isSelected ->
            if (isSelected) addChip(singer) else removeChip(singer)
        }
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        // Pre-fill from saved profile
        val saved = SharedPrefsManager.getUserProfile(requireContext())?.singers ?: ""
        saved.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach {
            selectedSingers.add(it)
        }

        searchEt.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s?.toString() ?: ""
                if (q.length >= 2) {
                    val filtered = popularSingers.filter { it.contains(q, ignoreCase = true) }
                    adapter?.updateData(filtered)
                } else {
                    adapter?.updateData(popularSingers)
                }
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        return v
    }

    private fun addChip(singer: String) {
        if (selectedSingers.contains(singer)) return
        selectedSingers.add(singer)
        val chip = Chip(requireContext()).apply {
            text = singer
            isCloseIconVisible = true
            setOnCloseIconClickListener {
                selectedSingers.remove(singer)
                chipGroup?.removeView(this)
            }
        }
        chipGroup?.addView(chip)
    }

    private fun removeChip(singer: String) {
        selectedSingers.remove(singer)
        val chip = (0 until (chipGroup?.childCount ?: 0))
            .map { chipGroup?.getChildAt(it) }
            .filterIsInstance<Chip>()
            .firstOrNull { it.text == singer }
        chipGroup?.removeView(chip)
    }

    fun getSelectedSingers(): List<String> = selectedSingers.toList()
}

// ─────────────────────────────────────────────────────────────────────────────
//  Step 3 — Genre Selection
// ─────────────────────────────────────────────────────────────────────────────

class Step3GenresFragment : Fragment() {

    private val genres = listOf(
        "🎵" to "Bollywood", "🎸" to "Rock", "🎤" to "Pop",
        "🪘" to "Hip-Hop", "🎻" to "Classical", "🎷" to "Jazz",
        "🌙" to "Lo-fi", "💃" to "Dance / EDM", "❤️" to "Romantic",
        "🛐" to "Devotional", "🎺" to "Punjabi", "🌊" to "Indie",
        "😢" to "Sad Songs", "🎬" to "Movie Hits", "🌍" to "World Music"
    )
    private val selected = mutableSetOf<String>()

    override fun onCreateView(inf: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        val v = inf.inflate(R.layout.onboard_step3_genres, c, false)
        val rv = v.findViewById<RecyclerView>(R.id.rv_genres)
        rv.layoutManager = LinearLayoutManager(requireContext())

        // Pre-select saved genres
        val saved = SharedPrefsManager.getUserProfile(requireContext())?.genres ?: ""
        saved.split(",").map { it.trim() }.filter { it.isNotBlank() }.forEach { selected.add(it) }

        rv.adapter = OnboardOptionAdapter(genres.map { "${it.first} ${it.second}" }.toMutableList()) { genre, isSelected ->
            val cleanName = genre.substringAfter(" ").trim()
            if (isSelected) selected.add(cleanName) else selected.remove(cleanName)
        }
        return v
    }

    fun getSelectedGenres(): List<String> = selected.toList()
}

// ─────────────────────────────────────────────────────────────────────────────
//  Reusable adapter for singer / genre options
// ─────────────────────────────────────────────────────────────────────────────

class OnboardOptionAdapter(
    private var items: MutableList<String>,
    private val onToggle: (String, Boolean) -> Unit
) : RecyclerView.Adapter<OnboardOptionAdapter.VH>() {

    private val selected = mutableSetOf<String>()

    fun updateData(newItems: List<String>) {
        items = newItems.toMutableList()
        notifyDataSetChanged()
    }

    inner class VH(v: View) : RecyclerView.ViewHolder(v) {
        val tvEmoji: TextView = v.findViewById(R.id.tv_genre_emoji)
        val tvName: TextView = v.findViewById(R.id.tv_genre_name)
        val ivCheck: ImageView = v.findViewById(R.id.iv_genre_check)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_onboard_option, parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        // Check if item has emoji prefix
        val parts = item.split(" ", limit = 2)
        if (parts.size == 2 && parts[0].length <= 2) {
            holder.tvEmoji.text = parts[0]
            holder.tvName.text = parts[1]
        } else {
            holder.tvEmoji.text = "🎵"
            holder.tvName.text = item
        }

        val isSelected = selected.contains(item)
        holder.ivCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
        holder.itemView.alpha = if (isSelected) 1f else 0.75f

        holder.itemView.setOnClickListener {
            val nowSelected = !selected.contains(item)
            if (nowSelected) selected.add(item) else selected.remove(item)
            holder.ivCheck.visibility = if (nowSelected) View.VISIBLE else View.GONE
            holder.itemView.alpha = if (nowSelected) 1f else 0.75f
            onToggle(item, nowSelected)
        }
    }
}
