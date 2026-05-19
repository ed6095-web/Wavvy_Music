# Wavvy 🎵

A premium, production-level music streaming app for Android — built on top of the unofficial JioSaavn API.

> **Redesigned from scratch.** Not a color swap — full architecture refactor, new UI, fixed player, new features.

---

## ✨ Features

- 🌙 **Dark-only premium UI** — #0A0A0A background, purple→pink gradient accents
- 🔤 **Poppins / Avenir typography** — clean, modern feel
- 🏠 **Home screen** — greeting, featured carousel, Trending, Recommended, Recently Played
- 🔍 **Search** — glass search bar, instant debounced results, tabs (Songs/Albums/Artists/Playlists)
- 🎵 **Full-screen player** — album art, gradient seekbar, shuffle/repeat, like button
- 📟 **Mini player** — fixed bottom bar, 65dp, marquee title, play/next controls
- ❤️ **Favorites / Like system** — heart songs, view in Library
- 🕓 **Recently Played tracking** — auto-updates as you listen
- 🗂️ **Playlist creation** — name playlists, add songs
- 🤖 **AI Recommendations** — based on recently played artist matches
- 🔔 **Notification controls** — play/pause/next from lock screen
- 🔋 **Background playback** — foreground service, `WAKE_MODE_LOCAL`, `handleAudioBecomingNoisy`
- ✨ **Animated splash screen** — Wavvy logo scale + fade animation

---

## 🏗️ Architecture

```
com.wavvy.music/
├── ui/
│   ├── activities/     SplashActivity, MainActivity, PlayerActivity
│   ├── fragments/      HomeFragment, SearchFragment, LibraryFragment
│   └── components/     (custom views)
├── player/
│   ├── PlayerManager   ExoPlayer singleton with stability fixes
│   └── MusicService    Foreground service with notification
├── network/
│   └── ApiClient       OkHttp + JioSaavn API (saavn.dev)
├── records/            SongResponse data classes
├── adapters/           SongCardAdapter, SongListAdapter, PlaylistAdapter
└── utils/
    ├── SharedPrefsManager   Recently played / Favorites / Playlists
    ├── RecommendationEngine AI-like song recommendations
    └── Constants
```

---

## 🔧 Critical Fixes Applied

| Issue | Fix |
|-------|-----|
| Player stops on headphone unplug | `setHandleAudioBecomingNoisy(true)` |
| Player stops in background | `setWakeMode(C.WAKE_MODE_LOCAL)` |
| App killed in background | `startForeground(NOTIFICATION_ID, notification)` |
| No notification controls | Added play/pause/next notification actions |
| Error crashes | `try/catch` on all API calls |
| Images broken | Glide with placeholder everywhere |

---

## 🎨 Design System

| Token | Value |
|-------|-------|
| Background | `#0A0A0A` |
| Surface | `#141414` |
| Card | `#1A1A1A` |
| Accent Start | `#6C2BD9` (purple) |
| Accent End | `#E91E8C` (pink) |
| Text Primary | `#FFFFFF` |
| Text Secondary | `#B3B3B3` |
| Font | Poppins (Regular/Medium/SemiBold/Bold) |

---

## 🚀 Build Instructions

1. Open `Wavvy/` in **Android Studio**
2. **Sync Project with Gradle Files**
3. Run on emulator or device (API 23+)
4. Build APK: `Build → Build Bundle(s) / APK(s) → Build APK(s)`
   - Output: `app/build/outputs/apk/debug/Wavvy-1.0.0-debug.apk`

---

## 📦 Dependencies

- ExoPlayer (media3) — audio playback
- OkHttp — HTTP client
- Glide — image loading
- Gson — JSON parsing
- Shimmer (Facebook) — loading skeletons
- Material Components — bottom nav, cards, tabs

---

## API

Uses [saavn.dev](https://saavn.dev) — unofficial JioSaavn REST API. No auth required.

---

*Made with 💜 — Wavvy v1.0.0*
