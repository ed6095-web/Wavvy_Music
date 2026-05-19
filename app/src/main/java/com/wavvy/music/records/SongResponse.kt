package com.wavvy.music.records

/**
 * SongResponse — data models for the YouTube Music backend (ytmusicapi).
 * videoId is the YouTube video ID used to fetch the stream URL on demand.
 */
class SongResponse {

    data class Song(
        val id: String? = null,          // YouTube videoId
        val name: String? = null,
        val duration: Int? = null,
        val year: String? = null,
        val releaseDate: String? = null,
        val label: String? = null,
        val primaryArtists: String? = null,
        val featuredArtists: String? = null,
        val explicitContent: Int? = null,
        val playCount: Int? = null,
        val language: String? = null,
        val hasLyrics: Boolean? = null,
        val url: String? = null,
        val copyright: String? = null,
        val image: List<ImageItem>? = null,
        val downloadUrl: List<DownloadUrl>? = null,   // Populated on demand via /stream
        val artists: Artists? = null,
        val album: Album? = null,
        val videoId: String? = null      // YouTube videoId (same as id for YTMusic songs)
    )

    data class ImageItem(
        val quality: String? = null,
        val url: String? = null
    )

    data class DownloadUrl(
        val quality: String? = null,
        val url: String? = null
    )

    data class Artists(
        val primary: List<ArtistMini>? = null,
        val featured: List<ArtistMini>? = null,
        val all: List<ArtistMini>? = null
    )

    data class ArtistMini(
        val id: String? = null,
        val name: String? = null,
        val image: List<ImageItem>? = null,
        val url: String? = null,
        val type: String? = null,
        val role: String? = null
    )

    data class Album(
        val id: String? = null,
        val name: String? = null,
        val url: String? = null
    )
}
