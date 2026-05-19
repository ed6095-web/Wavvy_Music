"""
Wavvy – YouTube Music Backend
Uses ytmusicapi for metadata and yt-dlp for audio stream URLs.
No authentication required for search, charts, and suggestions.
"""

import asyncio
from concurrent.futures import ThreadPoolExecutor
from typing import Optional

import yt_dlp
import uvicorn
from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from ytmusicapi import YTMusic

# ── App setup ─────────────────────────────────────────────────────────────────

app = FastAPI(title="Wavvy YTMusic API", version="1.0.0")
app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

yt = YTMusic()  # No auth needed for public endpoints
executor = ThreadPoolExecutor(max_workers=6)

# ── Helpers ───────────────────────────────────────────────────────────────────

def _parse_duration(item: dict) -> int:
    """Return duration in seconds from ytmusicapi result."""
    dur = item.get("duration_seconds")
    if dur:
        return int(dur)
    dur_str = item.get("duration", "") or ""
    parts = str(dur_str).split(":")
    try:
        if len(parts) == 2:
            return int(parts[0]) * 60 + int(parts[1])
        if len(parts) == 3:
            return int(parts[0]) * 3600 + int(parts[1]) * 60 + int(parts[2])
    except Exception:
        pass
    return 0


def _parse_artists(item: dict) -> str:
    """Return comma-separated artist names."""
    artists = item.get("artists", [])
    if isinstance(artists, list):
        return ", ".join(a.get("name", "") for a in artists if isinstance(a, dict) and a.get("name"))
    return ""


def _parse_thumbnails(item: dict) -> list:
    """Return list of {quality, url} dicts from thumbnails."""
    thumbs = item.get("thumbnails", [])
    result = []
    for t in thumbs:
        if not isinstance(t, dict):
            continue
        url = t.get("url", "")
        # Force HTTPS and get the highest-quality thumbnail
        url = url.replace("http://", "https://")
        # Strip YouTube's size parameters to get full-res image
        if "=w" in url:
            url = url.split("=w")[0] + "=w500-h500-l90-rj"
        w = t.get("width", 0)
        h = t.get("height", 0)
        result.append({"quality": f"{w}x{h}", "url": url})
    return result


def format_song(item: dict) -> dict:
    """Convert a ytmusicapi result dict to Wavvy's Song JSON format."""
    video_id = item.get("videoId", "")
    title = item.get("title", item.get("name", "Unknown"))
    album_obj = item.get("album", {})
    album_name = album_obj.get("name", "") if isinstance(album_obj, dict) else ""

    return {
        "id": video_id,
        "name": title,
        "primaryArtists": _parse_artists(item),
        "image": _parse_thumbnails(item),
        "downloadUrl": [],        # Fetched on demand via /stream
        "duration": _parse_duration(item),
        "album": album_name,
        "videoId": video_id,
        "year": item.get("year", ""),
    }


def format_album(item: dict) -> dict:
    """Convert album/artist/playlist result to Wavvy Song format (for display)."""
    title = item.get("title", item.get("name", "Unknown"))
    artists = item.get("artists", [])
    artists_str = ", ".join(a.get("name", "") for a in artists if isinstance(a, dict))
    browse_id = item.get("browseId", item.get("playlistId", ""))
    return {
        "id": browse_id,
        "name": title,
        "primaryArtists": artists_str,
        "image": _parse_thumbnails(item),
        "downloadUrl": [],
        "duration": 0,
        "album": item.get("type", ""),
        "videoId": "",
        "year": item.get("year", ""),
    }


# ── Endpoints ─────────────────────────────────────────────────────────────────

@app.get("/health")
async def health():
    return {"status": "ok", "message": "Wavvy YTMusic API is running 🎵"}


@app.get("/search")
async def search(
    q: str = Query(..., description="Search query"),
    type: str = Query("songs", description="songs | albums | artists | playlists"),
    limit: int = Query(20),
):
    """Search YouTube Music."""
    filter_map = {
        "songs": "songs",
        "albums": "albums",
        "artists": "artists",
        "playlists": "playlists",
    }
    yt_filter = filter_map.get(type, "songs")

    loop = asyncio.get_event_loop()
    try:
        results = await loop.run_in_executor(
            executor, lambda: yt.search(q, filter=yt_filter, limit=limit)
        )
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Search failed: {e}")

    if yt_filter == "songs":
        songs = [format_song(r) for r in results if r.get("videoId")]
    else:
        songs = [format_album(r) for r in results]

    return {"data": {"results": songs[:limit]}}


@app.get("/suggestions")
async def suggestions(q: str = Query(...)):
    """Get search autocomplete suggestions."""
    loop = asyncio.get_event_loop()
    try:
        raw = await loop.run_in_executor(
            executor, lambda: yt.get_search_suggestions(q)
        )
        # ytmusicapi returns strings or dicts depending on version
        clean = []
        for item in raw:
            if isinstance(item, str):
                clean.append(item)
            elif isinstance(item, dict):
                text = item.get("suggestion", item.get("query", ""))
                if text:
                    clean.append(text)
        return {"suggestions": clean[:8]}
    except Exception:
        return {"suggestions": []}


@app.get("/trending")
async def trending(limit: int = Query(20)):
    """Get trending/charts songs from YouTube Music India."""
    loop = asyncio.get_event_loop()
    try:
        charts = await loop.run_in_executor(
            executor, lambda: yt.get_charts(country="IN")
        )
        songs = []

        # Primary: charts songs section
        chart_songs = charts.get("songs", {})
        if isinstance(chart_songs, dict):
            items = chart_songs.get("items", [])
            for item in items:
                if item.get("videoId"):
                    songs.append(format_song(item))

        # Fallback: trending section
        if not songs:
            trending_items = charts.get("trending", {})
            if isinstance(trending_items, dict):
                items = trending_items.get("items", [])
                for item in items:
                    if item.get("videoId"):
                        songs.append(format_song(item))

        # Last resort: search
        if not songs:
            results = await loop.run_in_executor(
                executor, lambda: yt.search("top hindi songs 2024", filter="songs", limit=limit)
            )
            songs = [format_song(r) for r in results if r.get("videoId")]

        return {"data": {"results": songs[:limit]}}
    except Exception as e:
        # Graceful fallback to search
        try:
            results = await loop.run_in_executor(
                executor, lambda: yt.search("top hindi songs", filter="songs", limit=limit)
            )
            return {"data": {"results": [format_song(r) for r in results if r.get("videoId")][:limit]}}
        except Exception:
            raise HTTPException(status_code=500, detail=str(e))


@app.get("/featured")
async def featured(limit: int = Query(5)):
    """Get featured/banner songs."""
    loop = asyncio.get_event_loop()
    try:
        results = await loop.run_in_executor(
            executor, lambda: yt.search("best bollywood hits 2024", filter="songs", limit=limit)
        )
        songs = [format_song(r) for r in results if r.get("videoId")]
        return {"data": {"results": songs[:limit]}}
    except Exception as e:
        raise HTTPException(status_code=500, detail=str(e))


@app.get("/stream")
async def get_stream(videoId: str = Query(...)):
    """
    Extract a streamable audio URL for a YouTube videoId using yt-dlp.
    This is called by the Android app right before playing a song.
    """
    ydl_opts = {
        "format": "bestaudio[ext=m4a]/bestaudio[ext=webm]/bestaudio/best",
        "quiet": True,
        "no_warnings": True,
        "noplaylist": True,
        "skip_download": True,
        "socket_timeout": 10,
    }

    def _extract():
        with yt_dlp.YoutubeDL(ydl_opts) as ydl:
            info = ydl.extract_info(
                f"https://www.youtube.com/watch?v={videoId}", download=False
            )
            if not info:
                return None, None

            fmt = info.get("requested_formats") or info.get("formats") or []

            # Prefer audio-only streams
            audio_only = [
                f for f in fmt
                if f.get("acodec") not in (None, "none")
                and f.get("vcodec") in (None, "none")
            ]

            if audio_only:
                # Best bitrate first
                audio_only.sort(
                    key=lambda x: x.get("tbr") or x.get("abr") or 0, reverse=True
                )
                best = audio_only[0]
                return best.get("url", ""), best.get("ext", "m4a")

            # Fallback: use direct url from info
            return info.get("url", ""), info.get("ext", "m4a")

    loop = asyncio.get_event_loop()
    try:
        stream_url, ext = await loop.run_in_executor(executor, _extract)
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"yt-dlp error: {e}")

    if not stream_url:
        raise HTTPException(status_code=404, detail="Stream URL not found")

    return {"url": stream_url, "videoId": videoId, "ext": ext}


# ── Entry point ───────────────────────────────────────────────────────────────

if __name__ == "__main__":
    print("🎵 Wavvy YTMusic API starting on http://0.0.0.0:8000")
    print("   → Health check: http://localhost:8000/health")
    print("   → On your phone use: http://<YOUR_PC_IP>:8000")
    uvicorn.run(app, host="0.0.0.0", port=8000, reload=False)
