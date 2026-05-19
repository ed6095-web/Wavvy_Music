package com.wavvy.music.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wavvy.music.records.SongResponse

/**
 * SharedPrefsManager — handles:
 *  - Recently played (last 20 songs)
 *  - Liked / Favorite songs
 *  - User-created playlists
 */
object SharedPrefsManager {

    private const val PREFS_NAME = "wavvy_prefs"
    private const val KEY_RECENTLY_PLAYED = "recently_played"
    private const val KEY_LIKED_SONGS = "liked_songs"
    private const val KEY_PLAYLISTS = "user_playlists"
    private const val KEY_USER_PROFILE = "user_profile"
    private const val KEY_SEARCH_HISTORY = "search_history"
    private const val MAX_RECENT = 20
    private const val MAX_HISTORY = 10

    private val gson = Gson()

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // ──────────────────────────────────────
    //  User Profile
    // ──────────────────────────────────────

    data class UserProfile(
        val name: String,
        val genres: String,
        val singers: String
    )

    fun saveUserProfile(ctx: Context, profile: UserProfile) {
        prefs(ctx).edit().putString(KEY_USER_PROFILE, gson.toJson(profile)).apply()
    }

    fun getUserProfile(ctx: Context): UserProfile? {
        val json = prefs(ctx).getString(KEY_USER_PROFILE, null) ?: return null
        return try {
            gson.fromJson(json, UserProfile::class.java)
        } catch (e: Exception) { null }
    }

    // ──────────────────────────────────────
    //  Search History
    // ──────────────────────────────────────

    fun addSearchHistory(ctx: Context, query: String) {
        if (query.isBlank()) return
        val history = getSearchHistory(ctx).toMutableList()
        history.removeAll { it.equals(query, ignoreCase = true) }
        history.add(0, query)
        if (history.size > MAX_HISTORY) history.subList(MAX_HISTORY, history.size).clear()
        prefs(ctx).edit().putString(KEY_SEARCH_HISTORY, gson.toJson(history)).apply()
    }

    fun getSearchHistory(ctx: Context): List<String> {
        val json = prefs(ctx).getString(KEY_SEARCH_HISTORY, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    fun clearSearchHistory(ctx: Context) {
        prefs(ctx).edit().remove(KEY_SEARCH_HISTORY).apply()
    }

    // ──────────────────────────────────────
    //  Recently Played
    // ──────────────────────────────────────

    fun addToRecentlyPlayed(ctx: Context, song: SongResponse.Song) {
        val list = getRecentlyPlayed(ctx).toMutableList()
        list.removeAll { it.id == song.id }
        list.add(0, song)
        if (list.size > MAX_RECENT) list.subList(MAX_RECENT, list.size).clear()
        prefs(ctx).edit().putString(KEY_RECENTLY_PLAYED, gson.toJson(list)).apply()
    }

    fun getRecentlyPlayed(ctx: Context): List<SongResponse.Song> {
        val json = prefs(ctx).getString(KEY_RECENTLY_PLAYED, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SongResponse.Song>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    // ──────────────────────────────────────
    //  Liked Songs
    // ──────────────────────────────────────

    fun toggleLike(ctx: Context, songId: String, song: SongResponse.Song): Boolean {
        val liked = getLikedSongs(ctx).toMutableList()
        val wasLiked = liked.any { it.id == songId }
        if (wasLiked) {
            liked.removeAll { it.id == songId }
        } else {
            liked.add(0, song)
        }
        prefs(ctx).edit().putString(KEY_LIKED_SONGS, gson.toJson(liked)).apply()
        return !wasLiked
    }

    fun isLiked(ctx: Context, songId: String): Boolean =
        getLikedSongs(ctx).any { it.id == songId }

    fun getLikedSongs(ctx: Context): List<SongResponse.Song> {
        val json = prefs(ctx).getString(KEY_LIKED_SONGS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<SongResponse.Song>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    // ──────────────────────────────────────
    //  Playlists
    // ──────────────────────────────────────

    fun createPlaylist(ctx: Context, name: String) {
        val playlists = getPlaylists(ctx).toMutableList()
        playlists.add(Playlist(name = name, songs = emptyList()))
        prefs(ctx).edit().putString(KEY_PLAYLISTS, gson.toJson(playlists)).apply()
    }

    fun addSongToPlaylist(ctx: Context, playlistName: String, song: SongResponse.Song) {
        val playlists = getPlaylists(ctx).toMutableList()
        val idx = playlists.indexOfFirst { it.name == playlistName }
        if (idx >= 0) {
            val songs = playlists[idx].songs.toMutableList()
            if (songs.none { it.id == song.id }) songs.add(song)
            playlists[idx] = playlists[idx].copy(songs = songs)
            prefs(ctx).edit().putString(KEY_PLAYLISTS, gson.toJson(playlists)).apply()
        }
    }

    fun getPlaylists(ctx: Context): List<Playlist> {
        val json = prefs(ctx).getString(KEY_PLAYLISTS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<Playlist>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (e: Exception) { emptyList() }
    }

    fun deletePlaylist(ctx: Context, name: String) {
        val playlists = getPlaylists(ctx).toMutableList()
        playlists.removeAll { it.name == name }
        prefs(ctx).edit().putString(KEY_PLAYLISTS, gson.toJson(playlists)).apply()
    }

    fun renamePlaylist(ctx: Context, oldName: String, newName: String) {
        val playlists = getPlaylists(ctx).toMutableList()
        val idx = playlists.indexOfFirst { it.name == oldName }
        if (idx >= 0) {
            playlists[idx] = playlists[idx].copy(name = newName)
            prefs(ctx).edit().putString(KEY_PLAYLISTS, gson.toJson(playlists)).apply()
        }
    }

    data class Playlist(
        val name: String,
        val songs: List<SongResponse.Song>
    )
}
