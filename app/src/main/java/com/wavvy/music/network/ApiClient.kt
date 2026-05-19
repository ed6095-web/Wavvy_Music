package com.wavvy.music.network

import com.wavvy.music.records.SongResponse
import com.wavvy.music.utils.Constants
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * ApiClient — wraps Wavvy YouTube Music backend (ytmusicapi + yt-dlp).
 * All endpoints point to the local Python FastAPI server.
 *
 * Flow:
 *  1. search/trending/featured → returns Song list with videoId, NO stream URL yet
 *  2. User taps song → PlayerManager calls getStreamUrl(videoId) → gets real audio URL
 *  3. ExoPlayer plays the stream URL
 */
object ApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)  // yt-dlp extraction can take a few seconds
        .build()

    // ── Search ────────────────────────────────────────────────────────────────

    fun search(
        query: String,
        type: Int = 0,
        onSuccess: (List<SongResponse.Song>) -> Unit,
        onError: () -> Unit
    ) {
        val typeParam = when (type) {
            0 -> Constants.TYPE_SONGS
            1 -> Constants.TYPE_ALBUMS
            2 -> Constants.TYPE_ARTISTS
            3 -> Constants.TYPE_PLAYLISTS
            else -> Constants.TYPE_SONGS
        }
        val url = "${Constants.BASE_URL}${Constants.API_SEARCH}" +
                "?q=${query.encodeUrl()}&type=$typeParam&limit=${Constants.PAGE_SIZE}"
        get(url, onError) { json -> onSuccess(parseSongs(json)) }
    }

    // ── Autocomplete suggestions ───────────────────────────────────────────────

    fun getSuggestions(
        query: String,
        onSuccess: (List<String>) -> Unit,
        onError: () -> Unit
    ) {
        val url = "${Constants.BASE_URL}${Constants.API_SUGGESTIONS}?q=${query.encodeUrl()}"
        get(url, onError) { json ->
            val arr = json.optJSONArray("suggestions")
            val list = mutableListOf<String>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) list.add(s)
                }
            }
            onSuccess(list)
        }
    }

    // ── Trending ──────────────────────────────────────────────────────────────

    fun getTrending(
        onSuccess: (List<SongResponse.Song>) -> Unit,
        onError: () -> Unit
    ) {
        val url = "${Constants.BASE_URL}${Constants.API_TRENDING}?limit=20"
        get(url, onError) { json -> onSuccess(parseSongs(json)) }
    }

    // ── Featured banner ───────────────────────────────────────────────────────

    fun getFeatured(
        onSuccess: (List<SongResponse.Song>) -> Unit,
        onError: () -> Unit
    ) {
        val url = "${Constants.BASE_URL}${Constants.API_FEATURED}?limit=5"
        get(url, onError) { json -> onSuccess(parseSongs(json)) }
    }

    // ── Stream URL (called before playing) ────────────────────────────────────

    /**
     * Fetches the actual streamable audio URL for a YouTube videoId via yt-dlp.
     * This is a blocking-style call — PlayerManager awaits it before starting ExoPlayer.
     */
    fun getStreamUrl(
        videoId: String,
        onSuccess: (String) -> Unit,
        onError: () -> Unit
    ) {
        val url = "${Constants.BASE_URL}${Constants.API_STREAM}?videoId=${videoId.encodeUrl()}"
        get(url, onError) { json ->
            val streamUrl = json.optString("url")
            if (streamUrl.isNullOrBlank()) onError()
            else onSuccess(streamUrl)
        }
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private fun get(
        url: String,
        onError: () -> Unit,
        onSuccess: (JSONObject) -> Unit
    ) {
        try {
            val request = Request.Builder().url(url).build()
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) { onError() }
                override fun onResponse(call: Call, response: Response) {
                    try {
                        if (!response.isSuccessful) { onError(); return }
                        val body = response.body?.string() ?: run { onError(); return }
                        onSuccess(JSONObject(body))
                    } catch (e: Exception) {
                        onError()
                    } finally {
                        response.close()
                    }
                }
            })
        } catch (e: Exception) {
            onError()
        }
    }

    /** Parse the standard {"data":{"results":[...]}} envelope. */
    private fun parseSongs(json: JSONObject): List<SongResponse.Song> {
        return try {
            val data = json.optJSONObject("data") ?: return emptyList()
            val results = data.optJSONArray("results") ?: return emptyList()
            (0 until results.length()).mapNotNull { i ->
                try { parseSongItem(results.getJSONObject(i)) }
                catch (_: Exception) { null }
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun parseSongItem(item: JSONObject): SongResponse.Song {
        val id = item.optString("id")
        val videoId = item.optString("videoId").ifEmpty { id }
        val name = item.optString("name")
        val artists = item.optString("primaryArtists")
        val albumName = item.optString("album")
        val duration = item.optInt("duration", 0)
        val year = item.optString("year")

        // Images
        val imageArr = item.optJSONArray("image")
        val images = if (imageArr != null) {
            (0 until imageArr.length()).map { i ->
                val img = imageArr.getJSONObject(i)
                SongResponse.ImageItem(
                    quality = img.optString("quality"),
                    url = img.optString("url").replace("http://", "https://")
                )
            }
        } else emptyList()

        // downloadUrl is empty — filled in by PlayerManager after /stream call
        return SongResponse.Song(
            id = videoId,           // store videoId as id
            name = name,
            primaryArtists = artists,
            image = images,
            downloadUrl = emptyList(),
            duration = duration,
            year = year,
            album = SongResponse.Album(name = albumName),
            videoId = videoId
        )
    }

    private fun String.encodeUrl(): String =
        java.net.URLEncoder.encode(this, "UTF-8")
}
