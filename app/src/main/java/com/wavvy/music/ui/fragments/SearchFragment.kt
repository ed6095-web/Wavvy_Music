package com.wavvy.music.ui.fragments

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.tabs.TabLayout
import com.wavvy.music.adapters.SearchSuggestionAdapter
import com.wavvy.music.adapters.SongListAdapter
import com.wavvy.music.databinding.FragmentSearchBinding
import com.wavvy.music.network.ApiClient
import com.wavvy.music.player.PlayerManager
import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.SharedPrefsManager

class SearchFragment : Fragment() {

    private var _binding: FragmentSearchBinding? = null
    private val binding get() = _binding!!

    private val debounceHandler = Handler(Looper.getMainLooper())
    private val suggestDebounce = Handler(Looper.getMainLooper())
    private var debounceRunnable: Runnable? = null
    private var suggestRunnable: Runnable? = null

    private var currentTab = 0
    private var lastQuery = ""

    private lateinit var suggestionAdapter: SearchSuggestionAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSearchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupTabs()
        setupSuggestionAdapter()
        setupSearch()
        showIdleState()
    }

    // ── Adapter ────────────────────────────────────────────────────────────

    private fun setupSuggestionAdapter() {
        suggestionAdapter = SearchSuggestionAdapter(
            onSuggestionClick = { query ->
                // Perform search directly with this text
                binding.etSearch.setText(query)
                binding.etSearch.setSelection(query.length)
                SharedPrefsManager.addSearchHistory(requireContext(), query)
                triggerSearch(query)
            },
            onFillClick = { query ->
                // Just fill the search box; user can edit further
                binding.etSearch.setText(query)
                binding.etSearch.setSelection(query.length)
            },
            onClearHistory = {
                SharedPrefsManager.clearSearchHistory(requireContext())
                showIdleState()
            }
        )
        binding.rvSuggestions.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSuggestions.adapter = suggestionAdapter
    }

    // ── Tabs ───────────────────────────────────────────────────────────────

    private fun setupTabs() {
        listOf("SONGS", "ALBUMS", "ARTISTS", "PLAYLISTS")
            .forEach { binding.tabLayout.addTab(binding.tabLayout.newTab().setText(it)) }

        binding.tabLayout.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab?) {
                currentTab = tab?.position ?: 0
                val q = binding.etSearch.text.toString()
                if (q.length >= 2) triggerSearch(q)
            }
            override fun onTabUnselected(tab: TabLayout.Tab?) {}
            override fun onTabReselected(tab: TabLayout.Tab?) {}
        })
    }

    // ── Search input ───────────────────────────────────────────────────────

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString() ?: ""
                binding.ivClearSearch.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE

                // Cancel previous debounces
                debounceRunnable?.let { debounceHandler.removeCallbacks(it) }
                suggestRunnable?.let { suggestDebounce.removeCallbacks(it) }

                if (query.length < 2) {
                    // Show history or empty state
                    showIdleState()
                    return
                }

                // Live suggestions: fast (150ms)
                suggestRunnable = Runnable { fetchSuggestions(query) }
                suggestDebounce.postDelayed(suggestRunnable!!, 150L)

                // Full search: slightly slower (350ms)
                debounceRunnable = Runnable { triggerSearch(query) }
                debounceHandler.postDelayed(debounceRunnable!!, 350L)
            }
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
        })

        // On keyboard "Search" press
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val q = binding.etSearch.text.toString().trim()
                if (q.length >= 2) {
                    SharedPrefsManager.addSearchHistory(requireContext(), q)
                    triggerSearch(q)
                }
                true
            } else false
        }

        binding.ivClearSearch.setOnClickListener {
            binding.etSearch.setText("")
            showIdleState()
        }
    }

    // ── Idle state: show history or empty prompt ───────────────────────────

    private fun showIdleState() {
        val history = SharedPrefsManager.getSearchHistory(requireContext())
        if (history.isNotEmpty()) {
            binding.suggestionPanel.visibility = View.VISIBLE
            binding.searchPromptContainer.visibility = View.GONE
            binding.searchResultsContainer.visibility = View.GONE
            suggestionAdapter.submitHistory(history)
        } else {
            binding.suggestionPanel.visibility = View.GONE
            binding.searchPromptContainer.visibility = View.VISIBLE
            binding.searchResultsContainer.visibility = View.GONE
        }
    }

    // ── Live suggestions ───────────────────────────────────────────────────

    private fun fetchSuggestions(query: String) {
        if (!isAdded) return
        ApiClient.getSuggestions(
            query = query,
            onSuccess = { suggestions ->
                if (!isAdded || binding.etSearch.text.toString() != query) return@getSuggestions
                requireActivity().runOnUiThread {
                    if (binding.etSearch.text.toString() == query) {
                        // Show suggestion panel ABOVE the results
                        binding.suggestionPanel.visibility = View.VISIBLE
                        binding.searchPromptContainer.visibility = View.GONE
                        suggestionAdapter.submitSuggestions(suggestions, emptyList())
                    }
                }
            },
            onError = {}
        )
    }

    // ── Full search ────────────────────────────────────────────────────────

    private fun triggerSearch(query: String) {
        lastQuery = query
        showLoading()
        ApiClient.search(
            query = query,
            type = currentTab,
            onSuccess = { results ->
                if (!isAdded || lastQuery != query) return@search
                requireActivity().runOnUiThread {
                    // Hide suggestion panel, show results
                    binding.suggestionPanel.visibility = View.GONE
                    hideLoading()
                    if (results.isEmpty()) showNoResults() else showResults(results, query)
                }
            },
            onError = {
                if (!isAdded) return@search
                requireActivity().runOnUiThread {
                    binding.suggestionPanel.visibility = View.GONE
                    hideLoading()
                    showNoResults()
                }
            }
        )
    }

    // ── Result display helpers ─────────────────────────────────────────────

    private fun showResults(results: List<SongResponse.Song>, query: String) {
        binding.searchPromptContainer.visibility = View.GONE
        binding.searchResultsContainer.visibility = View.VISIBLE
        binding.rvSearchResults.visibility = View.VISIBLE
        binding.noResultsContainer.visibility = View.GONE
        binding.rvSearchResults.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSearchResults.adapter = SongListAdapter(results) { song ->
            SharedPrefsManager.addSearchHistory(requireContext(), query)
            PlayerManager.playSong(song, results)
        }
    }

    private fun showLoading() {
        binding.searchPromptContainer.visibility = View.GONE
        binding.searchResultsContainer.visibility = View.VISIBLE
        binding.shimmerSearch.visibility = View.VISIBLE
        binding.shimmerSearch.startShimmer()
        binding.rvSearchResults.visibility = View.GONE
        binding.noResultsContainer.visibility = View.GONE
    }

    private fun hideLoading() {
        binding.shimmerSearch.stopShimmer()
        binding.shimmerSearch.visibility = View.GONE
    }

    private fun showNoResults() {
        binding.searchPromptContainer.visibility = View.GONE
        binding.searchResultsContainer.visibility = View.VISIBLE
        binding.rvSearchResults.visibility = View.GONE
        binding.noResultsContainer.visibility = View.VISIBLE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        debounceRunnable?.let { debounceHandler.removeCallbacks(it) }
        suggestRunnable?.let { suggestDebounce.removeCallbacks(it) }
        _binding = null
    }
}
