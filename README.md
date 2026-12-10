# LALUSiC — Premium Offline Music Player

**Your Music. Your Control. Anytime. Anywhere.**

LALUSiC is an offline-first personal music player. It plays the audio already on your device —
MP3, M4A, AAC, FLAC, WAV and OGG — with a premium dark interface, background playback,
notification and lock-screen controls, playlists, favourites, a live queue, instant search,
a sleep timer and system audio effects.

Nothing is uploaded. No account is required. The Android app uses no internet permission at all.
The web prototype additionally offers an optional online catalogue powered by Audius — see
[Web PWA prototype](#web-pwa-prototype-secondary).

---

## Repository layout

| Path        | What it is                                                                 |
| ----------- | -------------------------------------------------------------------------- |
| `android/`  | **The native Android application** (Kotlin + Jetpack Compose + Media3 + Room). This is the primary deliverable — see [`android/README.md`](android/README.md). |
| `release/`  | Pre-built installable APKs (`LALUSiC-1.0.0-release.apk`, `LALUSiC-1.0.0-debug.apk`). |
| `src/`      | **Web PWA prototype** — a separate, clearly-scoped companion build of the same product for browsers. It is not the Android app and does not share code with it. |

### The two implementations are deliberately separate

The brief asked for a native Android APK and allowed a responsive PWA prototype as a fallback
for environments that cannot ship Android builds. Both are provided here and they are **not**
interchangeable:

* **`android/`** — the real product. Kotlin, Compose, Media3 ExoPlayer, Room, DataStore,
  MediaStore scanning, MediaSession background playback, system audio effects, APK included.
* **`src/`** — a browser prototype used to demo the interaction design. It uses the File API,
  IndexedDB, the Web Audio API and the Media Session API. It is labelled as a prototype in the
  app itself (sidebar note and Settings → About).

---

## Native Android app (primary)

```bash
cd android
./gradlew :app:assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Highlights:

* Jetpack Compose UI with the LALUSiC design system (`#09090D` background, `#A855F7` accent,
  `#7C3AED` secondary accent, rounded cards, purple neon glow).
* Five tabs — Home, Library, Playlists, Favourites, Settings — with a persistent mini player
  above the bottom navigation.
* Media3 `MediaSessionService` → foreground playback, media notification, lock-screen and
  Bluetooth/wired-headphone controls, audio focus and noisy-audio handling.
* Room database: songs, playlists, playlist_songs, playback_history, app_settings.
* DataStore preferences: theme, accent colour, equalizer preset, bass boost, virtualizer,
  excluded folders, onboarding state.
* MediaStore scanning with metadata and album-art extraction, plus rescan and empty states.
* Full-screen Now Playing: expandable artwork, scrubbing, ±10 s seek, shuffle, repeat all/one,
  favourites, add-to-playlist, playback speed, volume, sleep timer, equalizer, queue management.

Full documentation, build instructions, database schema and a device test checklist are in
[`android/README.md`](android/README.md).

---

## Web PWA prototype (secondary)

```bash
bun install
bun run dev      # http://localhost:4000
```

* Import local audio with the file picker; MP3/M4A metadata (ID3v2 & iTunes-style MP4 atoms) and
  embedded artwork are parsed in the browser.
* Library browsing by songs, artists, albums and folders, with search and sorting.
* Playlists, favourites, queue (add, play next, reorder, clear, save as playlist), search,
  sleep timer, Web Audio equalizer with presets, bass boost and virtualizer.
* Everything persists in IndexedDB; the app shell is cached by a service worker for offline use.
* OS media controls (lock screen, keyboard media keys) via the Media Session API.

### Online catalogue (Audius)

The **Online** tab adds streaming search on top of the local library. It is powered by the public
[Audius](https://audius.co) API — no account, key or paid service is required.

| Route                        | Purpose                                                                   |
| ---------------------------- | ------------------------------------------------------------------------- |
| `GET /api/audius/search`     | Server-side search. Normalises results to `id, title, artist, artwork, duration, genre, mood, streamUrl`. |
| `GET /api/audius/trending`   | Trending tracks, used as the default Online view.                          |
| `GET /api/audius/stream/:id` | Same-origin streaming proxy. Follows the Audius redirect and passes `Range` requests through as `206 Partial Content`, so scrubbing works. |

Design notes:

* **Audio is always proxied.** The engine feeds the media element into a Web Audio graph
  (`createMediaElementSource`), which requires a CORS-clean source. Routing audio through the
  same-origin proxy guarantees that the equalizer, bass boost and virtualizer keep working for
  online tracks, and keeps the browser from talking to arbitrary creator nodes directly.
* **No remote audio is persisted.** Only track metadata (title, artist, artwork URL, stream path)
  is written to IndexedDB, in a dedicated `audiusSongs` store. Local files keep using the `blobs`
  store exactly as before. The service worker explicitly skips `/api/*`, so streamed audio is never
  cached either.
* **Attribution.** Audius requires credit: the Online header carries a "Powered by Audius" link to
  `audius.co`, the footer repeats it, and Settings → About states that the online catalogue is
  powered by Audius and that tracks remain the property of the artists who shared them.
* The Android app in `android/` is **unchanged** and remains fully offline — it declares no
  `INTERNET` permission.


---

## Design system

| Token            | Value     |
| ---------------- | --------- |
| Background       | `#09090D` |
| Secondary surface| `#12121A` |
| Card surface     | `#191923` |
| Primary accent   | `#A855F7` |
| Secondary accent | `#7C3AED` |
| Main text        | `#FFFFFF` |
| Secondary text   | `#A1A1AA` |

Accent colour is user-selectable in Settings (8 presets) and is applied to both implementations.
