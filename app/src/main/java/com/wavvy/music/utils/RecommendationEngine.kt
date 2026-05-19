package com.wavvy.music.utils

import android.content.Context
import com.wavvy.music.network.ApiClient
import com.wavvy.music.records.SongResponse

/**
 * RecommendationEngine — AI-like recommendations based on recently played.
 * Strategy: extract artist names from recently played, query API for each,
 * deduplicate, and return 10-20 new songs the user hasn't heard.
 */
object RecommendationEngine {

    fun getRecommendations(
        ctx: Context,
        recentlyPlayed: List<SongResponse.Song>,
        callback: (List<SongResponse.Song>) -> Unit
    ) {
        if (recentlyPlayed.isEmpty()) {
            // No history: return trending as fallback
            ApiClient.getTrending(onSuccess = { callback(it) }, onError = { callback(emptyList()) })
            return
        }

        // Extract unique artists from recently played
        val artists = recentlyPlayed
            .flatMap { it.artists?.primary?.map { a -> a.name } ?: listOf(it.primaryArtists) }
            .filterNotNull()
            .filter { it.isNotBlank() }
            .distinct()
            .take(3)

        if (artists.isEmpty()) {
            callback(emptyList())
            return
        }

        // Search for songs by first artist and return mix
        val recentIds = recentlyPlayed.mapNotNull { it.id }.toSet()
        var collected = mutableListOf<SongResponse.Song>()
        var pending = artists.size

        artists.forEach { artist ->
            ApiClient.search(
                query = artist,
                type = 0, // songs
                onSuccess = { songs ->
                    synchronized(collected) {
                        val fresh = songs.filter { it.id !in recentIds }
                        collected.addAll(fresh)
                        pending--
                        if (pending == 0) {
                            callback(collected.distinctBy { it.id }.shuffled().take(20))
                        }
                    }
                },
                onError = {
                    synchronized(collected) {
                        pending--
                        if (pending == 0) {
                            callback(collected.distinctBy { it.id }.shuffled().take(20))
                        }
                    }
                }
            )
        }
    }
}
