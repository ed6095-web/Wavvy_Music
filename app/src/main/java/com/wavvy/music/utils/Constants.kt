package com.wavvy.music.utils

object Constants {
    // ─── YouTube Music Backend (Render) ───────────────────────────────────────
    // After deploying to Render, paste your service URL here.
    // Format: "https://wavvy-ytmusic-api.onrender.com"
    const val BASE_URL = "https://wavvy-ytmusic-api.onrender.com"

    // API Endpoints
    const val API_SEARCH         = "/search"
    const val API_SUGGESTIONS    = "/suggestions"
    const val API_TRENDING       = "/trending"
    const val API_FEATURED       = "/featured"
    const val API_STREAM         = "/stream"

    // Search type query params
    const val TYPE_SONGS     = "songs"
    const val TYPE_ALBUMS    = "albums"
    const val TYPE_ARTISTS   = "artists"
    const val TYPE_PLAYLISTS = "playlists"

    // Prefs
    const val PREFS_NAME = "wavvy_prefs"

    // Notification
    const val NOTIFICATION_ID      = 1001
    const val NOTIFICATION_CHANNEL = "wavvy_playback"

    // Pagination
    const val PAGE_SIZE = 20
}
