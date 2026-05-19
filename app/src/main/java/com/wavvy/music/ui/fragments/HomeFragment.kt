package com.wavvy.music.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.wavvy.music.adapters.FeaturedBannerAdapter
import com.wavvy.music.adapters.SongCardAdapter
import com.wavvy.music.databinding.FragmentHomeBinding
import com.wavvy.music.network.ApiClient
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.utils.Constants
import com.wavvy.music.utils.RecommendationEngine
import com.wavvy.music.utils.SharedPrefsManager
import java.util.Calendar

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupGreeting()
        setupClickListeners()
        loadFeatured()
        loadRecentlyPlayed()
        loadTrending()
        loadRecommended()
    }

    override fun onResume() {
        super.onResume()
        setupGreeting()
    }

    private fun setupClickListeners() {
        binding.btnSettings.setOnClickListener {
            startActivity(android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SettingsActivity::class.java))
        }
        
        binding.tvRecentSeeAll.setOnClickListener {
            val intent = android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SongListActivity::class.java)
            intent.putExtra("LIST_TYPE", "RECENT")
            startActivity(intent)
        }
        
        binding.tvTrendingSeeAll.setOnClickListener {
            val intent = android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SongListActivity::class.java)
            intent.putExtra("LIST_TYPE", "TRENDING")
            startActivity(intent)
        }
        
        binding.tvRecommendedSeeAll.setOnClickListener {
            val intent = android.content.Intent(requireContext(), com.wavvy.music.ui.activities.SongListActivity::class.java)
            intent.putExtra("LIST_TYPE", "RECOMMENDED")
            startActivity(intent)
        }
    }

    private fun loadFeatured() {
        ApiClient.getFeatured(
            onSuccess = { songs ->
                if (!isAdded) return@getFeatured
                requireActivity().runOnUiThread {
                    binding.vpFeatured.adapter = FeaturedBannerAdapter(songs) { song ->
                        PlayerManager.playSong(song, songs)
                    }
                }
            },
            onError = {
                // Optionally handle error
            }
        )
    }

    private fun setupGreeting() {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when (hour) {
            in 5..11 -> getString(com.wavvy.music.R.string.greeting_morning)
            in 12..17 -> getString(com.wavvy.music.R.string.greeting_afternoon)
            else -> getString(com.wavvy.music.R.string.greeting_evening)
        }
        
        val profile = SharedPrefsManager.getUserProfile(requireContext())
        val name = profile?.name
        binding.tvGreeting.text = if (!name.isNullOrBlank()) {
            "$timeGreeting, $name"
        } else {
            timeGreeting
        }
    }

    private fun loadRecentlyPlayed() {
        val recent = SharedPrefsManager.getRecentlyPlayed(requireContext())
        if (recent.isEmpty()) {
            binding.rvRecentlyPlayed.visibility = View.GONE
            return
        }
        binding.rvRecentlyPlayed.layoutManager = LinearLayoutManager(
            requireContext(), LinearLayoutManager.HORIZONTAL, false
        )
        binding.rvRecentlyPlayed.adapter = SongCardAdapter(recent) { song ->
            PlayerManager.playSong(song, recent)
        }
        binding.rvRecentlyPlayed.visibility = View.VISIBLE
    }

    private fun loadTrending() {
        binding.shimmerTrending.startShimmer()
        binding.shimmerTrending.visibility = View.VISIBLE
        binding.rvTrending.visibility = View.GONE

        ApiClient.getTrending(
            onSuccess = { songs ->
                if (!isAdded) return@getTrending
                requireActivity().runOnUiThread {
                    binding.shimmerTrending.stopShimmer()
                    binding.shimmerTrending.visibility = View.GONE
                    binding.rvTrending.visibility = View.VISIBLE
                    binding.rvTrending.layoutManager = LinearLayoutManager(
                        requireContext(), LinearLayoutManager.HORIZONTAL, false
                    )
                    binding.rvTrending.adapter = SongCardAdapter(songs) { song ->
                        PlayerManager.playSong(song, songs)
                    }
                }
            },
            onError = {
                if (!isAdded) return@getTrending
                requireActivity().runOnUiThread {
                    binding.shimmerTrending.stopShimmer()
                    binding.shimmerTrending.visibility = View.GONE
                }
            }
        )
    }

    private fun loadRecommended() {
        binding.shimmerRecommended.startShimmer()
        binding.shimmerRecommended.visibility = View.VISIBLE
        binding.rvRecommended.visibility = View.GONE

        val recent = SharedPrefsManager.getRecentlyPlayed(requireContext())
        RecommendationEngine.getRecommendations(requireContext(), recent) { recommended ->
            if (!isAdded) return@getRecommendations
            requireActivity().runOnUiThread {
                binding.shimmerRecommended.stopShimmer()
                binding.shimmerRecommended.visibility = View.GONE
                if (recommended.isNotEmpty()) {
                    binding.rvRecommended.visibility = View.VISIBLE
                    binding.rvRecommended.layoutManager = LinearLayoutManager(
                        requireContext(), LinearLayoutManager.HORIZONTAL, false
                    )
                    binding.rvRecommended.adapter = SongCardAdapter(recommended) { song ->
                        PlayerManager.playSong(song, recommended)
                    }
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
