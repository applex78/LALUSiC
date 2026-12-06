# LALUSiC — Native Android App

LALUSiC is an offline-first personal music player for Android. It plays MP3, M4A, AAC, FLAC,
WAV and OGG files stored on the device, with background playback, MediaSession notification
controls, playlists, favourites, a queue, search, sleep timer and system audio effects.

**Your Music. Your Control. Anytime. Anywhere.**

> No account, no login, no cloud, no `INTERNET` permission — audio never leaves the device.

---

## 1. Tech stack

| Concern            | Implementation                                                        |
| ------------------ | --------------------------------------------------------------------- |
| Language / UI      | Kotlin 2.0.21 + Jetpack Compose (Material 3), Compose BOM 2024.10.01    |
| Playback engine    | AndroidX Media3 ExoPlayer 1.4.1 + MediaSessionService                   |
| Audio effects      | `android.media.audiofx` Equalizer / BassBoost / Virtualizer            |
| Database           | Room 2.6.1 (KSP) — songs, playlists, playlist_songs, playback_history, app_settings |
| Preferences        | DataStore Preferences (`lalusic_prefs`)                                 |
| Local media access | MediaStore + Storage Access Framework fallback                          |
| Image loading      | Coil 2.7 (album art from MediaStore `albumart` URIs)                   |
| Min / target SDK   | minSdk 24 (Android 7.0) · targetSdk 35 (Android 15) · compileSdk 35    |

Package: `com.lalusic` (debug build uses `com.lalusic.debug`).

---

## 2. Build & install

### Prerequisites

* JDK 17
* Android SDK with platform **android-35** and build-tools **35.0.0**
* `ANDROID_HOME` set, or `sdk.dir` written to `android/local.properties`

### Using the Gradle wrapper (recommended)

```bash
cd android
./gradlew :app:assembleRelease      # signed release APK
./gradlew :app:assembleDebug        # debug APK
```

### Install on a device

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
# or
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Pre-built APKs are also committed under `release/` in the repository root.

### Release signing

The release variant is signed with the bundled keystore:

| Property        | Value    |
| --------------- | -------- |
| Keystore        | `android/app/lalusic-release.jks` |
| Store / key pass| `lalusic` |
| Key alias       | `lalusic` |

Replace the keystore for a real store release.

### First launch

1. The splash screen shows LALUSiC branding.
2. Onboarding explains exactly why audio permission is needed.
3. `READ_MEDIA_AUDIO` (Android 13+) / `READ_EXTERNAL_STORAGE` (Android 12 and below) and
   `POST_NOTIFICATIONS` are requested.
4. The library is scanned from MediaStore; every supported file is imported with metadata
   (title, artist, album, duration, artwork, path).

---

## 3. Architecture

```
com.lalusic
├── LALusicApp.kt            Application: DB + settings + player connection
├── MainActivity.kt          Compose root: nav, mini player, overlays, permissions
├── data
│   ├── MediaScanner.kt      MediaStore scan → Song entities
│   ├── db
│   │   ├── Entities.kt      Song, Playlist, PlaylistSong, PlaybackHistory, AppSettingsEntity
│   │   ├── Daos.kt          SongDao / PlaylistDao / HistoryDao / SettingsDao
│   │   └── AppDatabase.kt   Room database
│   └── prefs/SettingsStore.kt  DataStore-backed UserPreferences
├── player
│   ├── PlaybackService.kt   MediaSessionService + ExoPlayer + notification provider
│   ├── PlayerConnection.kt  MediaController wrapper + PlayerState mirror
│   └── AudioEffectsController.kt  Equalizer / BassBoost / Virtualizer
├── ui
│   ├── MusicViewModel.kt    All app state and actions
│   ├── theme/               Colour, typography, theme
│   ├── components/          Reusable Compose UI (artwork, rows, mini player, dialogs)
│   └── screens/             Home, Library, Playlists, Favourites, Settings, NowPlaying, Onboarding
└── util/Formats.kt          Duration / byte formatting, playback Uri resolution
```

### Data model

* **Songs** — id, title, artist, album, duration, filePath, artworkUri, dateAdded, playCount,
  isFavorite (+ lastPlayedAt, mediaStoreId, mimeType, sizeBytes for the web parity build).
* **Playlists** — id, name, artworkUri, createdAt, updatedAt, isFavorite.
* **PlaylistSongs** — id, playlistId, songId, position (FK cascade, indexed).
* **PlaybackHistory** — id, songId, playedAt.
* **AppSettings** — theme, accentColor, shuffleEnabled, repeatMode, playbackSpeed, sleepTimer
  (plus EQ preset, bass boost, virtualizer and onboarding flag).

### Background playback

`PlaybackService` extends `MediaSessionService`, so Media3 owns the foreground service,
the media notification, lock-screen controls, Bluetooth/wired headphone buttons and audio
focus handling. `setHandleAudioBecomingNoisy(true)` pauses when headphones are unplugged, and
playback resumes where it left off after interruptions (calls, alarms).

---

## 4. Feature map

| Requirement                    | Where it lives                                                                   |
| ------------------------------ | -------------------------------------------------------------------------------- |
| Scan / import local music      | `MediaScanner.kt`, Home + Settings "Scan music"                                   |
| Play / pause / next / previous | `PlayerConnection.kt`, `NowPlayingScreen.kt`, mini player, notification            |
| Seek ±10 s, progress scrubbing | `NowPlayingScreen.kt`                                                              |
| Shuffle / repeat all / one     | `PlayerConnection.setShuffle / setRepeatMode`                                     |
| Full-screen Now Playing        | `NowPlayingScreen.kt` (tap artwork to expand)                                     |
| Playback speed 0.5×–2×         | Now Playing → speed sheet                                                         |
| Volume control                 | Now Playing volume slider (device dependent)                                      |
| Sleep timer (15/30/45/60/custom + end of song) | `MusicViewModel.startSleepTimer`, Now Playing timer sheet          |
| Queue (add, play next, remove, reorder, clear, save as playlist) | `PlayerConnection` + queue sheet in `NowPlayingScreen.kt` |
| Playlists (create, rename, delete, add/remove, reorder, artwork, play, shuffle) | `PlaylistDao` + `PlaylistsScreen.kt` / `PlaylistDetailScreen.kt` |
| Favourites (add/remove, play all, shuffle, sort, search) | `SongDao.setFavorite` + `FavoritesScreen.kt`                     |
| Instant search + recent searches | `LibraryScreen.kt` + `SettingsStore.addRecentSearch`                             |
| Equalizer, bass boost, virtualizer, presets | `AudioEffectsController.kt` + Settings / Now Playing sheets          |
| Persistent settings            | DataStore + Room                                                                     |
| Onboarding, empty states, splash, haptics-free polished UI | `OnboardingScreen.kt`, `EmptyState`, `SplashScreen`          |

---

## 5. Privacy

* No `INTERNET` permission is declared (only `ACCESS_NETWORK_STATE` transitively by Media3).
* Audio is read through MediaStore; nothing is uploaded or transmitted.
* All data (library, playlists, favourites, history, preferences) stays in the app's private
  Room database and DataStore.

---

## 6. Testing the playback workflow on a device

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell pm grant com.lalusic android.permission.READ_MEDIA_AUDIO
adb shell appops set com.lalusic POST_NOTIFICATION allow
adb logcat | grep -i lalusic
```

Checklist:

1. Copy an MP3/M4A to the device (`adb push song.mp3 /sdcard/Music/`), trigger a media scan.
2. Open LALUSiC → tap **Scan / import music** → the track appears on Home and in Library.
3. Tap a track → Now Playing opens; audio plays; progress advances.
4. Press Home / lock the screen → playback continues; the notification shows controls.
5. Use Bluetooth or wired headphone buttons → previous/next/pause work.
6. Create a playlist, add tracks, reorder, play the playlist, shuffle it.
7. Favourite a track, force-stop the app, relaunch → favourites persist.
8. Set a sleep timer, add songs to the queue, reorder the queue, save it as a playlist.
9. Change the accent colour and theme in Settings → persists across restarts.
