"use client";

import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { AudioEngine, EQ_PRESETS } from "@/lib/lalusic/engine";
import { idb, STORES } from "@/lib/lalusic/idb";
import { parseFileName, parseMetadata } from "@/lib/lalusic/metadata";
import { audiusSongId, trackToSong, type AudiusTrack } from "@/lib/lalusic/audius";
import {
  DEFAULT_SETTINGS,
  type HistoryEntry,
  type Playlist,
  type RepeatMode,
  type Settings,
  type Song,
} from "@/lib/lalusic/types";

type ImportResult = { added: number; skipped: number };

type LALusicContextValue = {
  ready: boolean;
  songs: Song[];
  remoteSongs: Song[];
  allSongs: Song[];
  playlists: Playlist[];
  history: HistoryEntry[];
  settings: Settings;
  queue: string[];
  queueIndex: number;
  currentSongId: string | null;
  isPlaying: boolean;
  position: number;
  duration: number;
  search: string;
  setSearch: (value: string) => void;
  playbackError: string | null;
  clearPlaybackError: () => void;
  importFiles: (files: File[]) => Promise<ImportResult>;
  removeSong: (id: string) => Promise<void>;
  toggleFavorite: (id: string) => Promise<void>;
  createPlaylist: (name: string) => string;
  renamePlaylist: (id: string, name: string) => Promise<void>;
  deletePlaylist: (id: string) => Promise<void>;
  togglePlaylistFavorite: (id: string) => Promise<void>;
  addToPlaylist: (playlistId: string, songIds: string[]) => Promise<void>;
  removeFromPlaylist: (playlistId: string, songId: string) => Promise<void>;
  reorderPlaylist: (playlistId: string, songIds: string[]) => Promise<void>;
  playSongs: (songs: Song[], index?: number) => void;
  playShuffled: (songs: Song[]) => void;
  playSong: (song: Song) => void;
  registerOnlineSongs: (tracks: AudiusTrack[]) => Song[];
  togglePlay: () => void;
  next: () => void;
  previous: () => void;
  seek: (time: number) => void;
  setSpeed: (speed: number) => void;
  setVolume: (volume: number) => void;
  setShuffle: (value: boolean) => void;
  setRepeat: (value: RepeatMode) => void;
  setEqPreset: (preset: string) => void;
  setBassBoost: (value: number) => void;
  setVirtualizer: (value: number) => void;
  setAccent: (color: string) => void;
  addToQueue: (songs: Song[]) => void;
  playNext: (songs: Song[]) => void;
  removeFromQueue: (index: number) => void;
  moveInQueue: (from: number, to: number) => void;
  clearQueue: () => void;
  saveQueueAsPlaylist: (name: string) => void;
  sleepTimer: number;
  setSleepTimer: (minutes: number) => void;
  clearHistory: () => Promise<void>;
  resetSettings: () => void;
  objectUrlFor: (song: Song) => string | null;
};

const LALusicContext = createContext<LALusicContextValue | null>(null);

export function useLALusic() {
  const context = useContext(LALusicContext);
  if (!context) throw new Error("useLALusic must be used inside LALusicProvider");
  return context;
}

const uid = () => Math.random().toString(36).slice(2, 10) + Date.now().toString(36);

const MAX_ONLINE_METADATA = 200;

export function LALusicProvider({ children }: { children: ReactNode }) {
  const [ready, setReady] = useState(false);
  const [songs, setSongs] = useState<Song[]>([]);
  const [remoteSongs, setRemoteSongs] = useState<Song[]>([]);
  const [playlists, setPlaylists] = useState<Playlist[]>([]);
  const [history, setHistory] = useState<HistoryEntry[]>([]);
  const [settings, setSettings] = useState<Settings>(DEFAULT_SETTINGS);
  const [queue, setQueue] = useState<string[]>([]);
  const [queueIndex, setQueueIndex] = useState(-1);
  const [currentSongId, setCurrentSongId] = useState<string | null>(null);
  const [isPlaying, setIsPlaying] = useState(false);
  const [position, setPosition] = useState(0);
  const [duration, setDuration] = useState(0);
  const [search, setSearch] = useState("");
  const [playbackError, setPlaybackError] = useState<string | null>(null);
  const [sleepTimer, setSleepTimerState] = useState(0);

  const urlCache = useRef(new Map<string, string>());
  const songsRef = useRef<Song[]>([]);
  const remoteSongsRef = useRef<Song[]>([]);
  const queueRef = useRef<string[]>([]);
  const queueIndexRef = useRef(-1);
  const currentRef = useRef<string | null>(null);
  const shuffleRef = useRef(false);
  const repeatRef = useRef<RepeatMode>("off");
  const sleepRef = useRef(0);
  const engineRef = useRef<AudioEngine | null>(null);
  const loadIndexRef = useRef<(index: number) => void>(() => {});
  const historyRef = useRef<HistoryEntry[]>([]);

  useEffect(() => {
    songsRef.current = songs;
  }, [songs]);
  useEffect(() => {
    remoteSongsRef.current = remoteSongs;
  }, [remoteSongs]);
  useEffect(() => {
    queueRef.current = queue;
    queueIndexRef.current = queueIndex;
  }, [queue, queueIndex]);
  useEffect(() => {
    historyRef.current = history;
  }, [history]);

  const objectUrlFor = useCallback((song: Song) => {
    if (song.artworkUrl) return song.artworkUrl;
    const cached = urlCache.current.get(song.id);
    if (cached) return cached;
    if (!song.artwork) return null;
    const url = URL.createObjectURL(song.artwork);
    urlCache.current.set(song.id, url);
    return url;
  }, []);

  const allSongs = useMemo(() => [...songs, ...remoteSongs], [songs, remoteSongs]);

  const findSong = useCallback((id: string) => {
    return songsRef.current.find((item) => item.id === id) ?? remoteSongsRef.current.find((item) => item.id === id);
  }, []);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        const [storedSongs, storedPlaylists, storedHistory, storedSettings, storedRemote] = await Promise.all([
          idb.getAll<Song>(STORES.songs),
          idb.getAll<Playlist>(STORES.playlists),
          idb.getAll<HistoryEntry>(STORES.history),
          idb.get<Settings>(STORES.settings, "settings"),
          idb.getAll<Song>(STORES.audius),
        ]);
        if (cancelled) return;
        const hydrated = storedSongs.map((song) => ({
          ...song,
          artworkUrl: song.artwork ? URL.createObjectURL(song.artwork) : song.artworkUrl,
        }));
        hydrated.forEach((song) => {
          if (song.artworkUrl) urlCache.current.set(song.id, song.artworkUrl);
        });
        setSongs(hydrated);
        setRemoteSongs(
          storedRemote.map((song) => ({
            ...song,
            streamUrl: song.audiusId ? `/api/audius/stream/${song.audiusId}` : song.streamUrl,
          }))
        );
        setPlaylists(storedPlaylists);
        setHistory(storedHistory.sort((a, b) => b.playedAt - a.playedAt));
        if (storedSettings) setSettings({ ...DEFAULT_SETTINGS, ...storedSettings });
        setReady(true);
      } catch {
        setReady(true);
      }
    })();
    return () => {
      cancelled = true;
    };
  }, []);

  const persistSettings = useCallback((next: Settings) => {
    setSettings(next);
    void idb.put(STORES.settings, next, "settings");
  }, []);

  const [engine, setEngine] = useState<AudioEngine | null>(null);

  useEffect(() => {
    const instance = new AudioEngine({
      onTime: (time) => setPosition(time),
      onLoaded: (value) => setDuration(value),
      onError: (message) => {
        setIsPlaying(false);
        setPlaybackError(message);
      },
      onEnded: () => {
        setIsPlaying(false);
        if (repeatRef.current === "one") {
          engineRef.current?.seek(0);
          setPosition(0);
          void engineRef.current?.play();
          setIsPlaying(true);
          return;
        }
        const nextIndex = queueIndexRef.current + 1;
        if (nextIndex < queueRef.current.length) {
          loadIndexRef.current(nextIndex);
        } else if (repeatRef.current === "all" && queueRef.current.length > 0) {
          loadIndexRef.current(0);
        }
      },
    });
    engineRef.current = instance;
    setEngine(instance);
    return () => {
      instance.destroy();
      engineRef.current = null;
    };
  }, []);

  const loadIndex = useCallback(
    async (index: number) => {
      const list = queueRef.current;
      const songId = list[index];
      if (!songId) return;
      const song = findSong(songId);
      if (!song) return;

      let url: string;
      if (song.source === "audius") {
        url = song.streamUrl ?? `/api/audius/stream/${song.audiusId ?? ""}`;
      } else {
        const blob = await idb.get<Blob>(STORES.blobs, song.id);
        if (!blob) return;
        url = URL.createObjectURL(blob);
      }

      setQueueIndex(index);
      queueIndexRef.current = index;
      setCurrentSongId(song.id);
      currentRef.current = song.id;
      setPosition(0);

      await engine?.load(url);
      await engine?.play();
      setIsPlaying(true);

      const entry: HistoryEntry = { id: uid(), songId: song.id, playedAt: Date.now() };
      setHistory((prev) => [entry, ...prev].slice(0, 200));
      void idb.put(STORES.history, entry);
      const bump = (item: Song) =>
        item.id === song.id ? { ...item, playCount: item.playCount + 1, lastPlayedAt: entry.playedAt } : item;
      setSongs((prev) => prev.map(bump));
      setRemoteSongs((prev) => prev.map(bump));
    },
    [engine, findSong]
  );

  useEffect(() => {
    loadIndexRef.current = loadIndex;
  }, [loadIndex]);

  const playSongs = useCallback(
    (list: Song[], index = 0) => {
      if (!list.length) return;
      const ids = list.map((song) => song.id);
      setQueue(ids);
      queueRef.current = ids;
      void loadIndex(index);
    },
    [loadIndex]
  );

  const playShuffled = useCallback(
    (list: Song[]) => {
      if (!list.length) return;
      const shuffled = [...list].sort(() => Math.random() - 0.5);
      shuffleRef.current = true;
      setSettings((prev) => ({ ...prev, shuffle: true }));
      void idb.put(STORES.settings, { ...settings, shuffle: true }, "settings");
      playSongs(shuffled, 0);
    },
    [playSongs, settings]
  );

  const playSong = useCallback(
    (song: Song) => {
      playSongs([song], 0);
    },
    [playSongs]
  );

  const registerOnlineSongs = useCallback((tracks: AudiusTrack[]) => {
    const merged = new Map<string, Song>();
    remoteSongsRef.current.forEach((song) => merged.set(song.id, song));

    tracks.forEach((track) => {
      const id = audiusSongId(track.id);
      const existing = merged.get(id);
      const song = trackToSong(track, existing?.isFavorite ?? false);
      merged.set(id, song);
      void idb.put(STORES.audius, song);
    });

    const next = Array.from(merged.values());
    remoteSongsRef.current = next;
    setRemoteSongs(next);

    // Keep the metadata store bounded: favourites are never pruned.
    const prunable = next.filter((song) => !song.isFavorite);
    if (prunable.length > MAX_ONLINE_METADATA) {
      const excess = prunable
        .slice()
        .sort((a, b) => a.dateAdded - b.dateAdded)
        .slice(0, prunable.length - MAX_ONLINE_METADATA);
      excess.forEach((song) => void idb.delete(STORES.audius, song.id));
      const kept = next.filter((song) => !excess.includes(song));
      remoteSongsRef.current = kept;
      setRemoteSongs(kept);
    }

    return tracks
      .map((track) => next.find((song) => song.id === audiusSongId(track.id)))
      .filter((song): song is Song => Boolean(song));
  }, []);

  const togglePlay = useCallback(() => {
    if (!currentRef.current) return;
    if (engine?.paused) {
      void engine?.play();
      setIsPlaying(true);
    } else {
      engine?.pause();
      setIsPlaying(false);
    }
  }, [engine]);

  const next = useCallback(() => {
    const list = queueRef.current;
    if (!list.length) return;
    const nextIndex = (queueIndexRef.current + 1) % list.length;
    void loadIndex(nextIndex);
  }, [loadIndex]);

  const previous = useCallback(() => {
    const list = queueRef.current;
    if (!list.length) return;
    if ((engine?.currentTime ?? 0) > 4) {
      engine?.seek(0);
      setPosition(0);
      return;
    }
    const prevIndex = (queueIndexRef.current - 1 + list.length) % list.length;
    void loadIndex(prevIndex);
  }, [engine, loadIndex]);

  const seek = useCallback(
    (time: number) => {
      engine?.seek(time);
      setPosition(time);
    },
    [engine]
  );

  const setShuffle = useCallback(
    (value: boolean) => {
      shuffleRef.current = value;
      persistSettings({ ...settings, shuffle: value });
    },
    [persistSettings, settings]
  );

  const setRepeat = useCallback(
    (value: RepeatMode) => {
      repeatRef.current = value;
      persistSettings({ ...settings, repeat: value });
    },
    [persistSettings, settings]
  );

  const setSpeed = useCallback(
    (value: number) => {
      engine?.setSpeed(value);
      persistSettings({ ...settings, speed: value });
    },
    [engine, persistSettings, settings]
  );

  const setVolume = useCallback(
    (value: number) => {
      engine?.setVolume(value);
      persistSettings({ ...settings, volume: value });
    },
    [engine, persistSettings, settings]
  );

  const setEqPreset = useCallback(
    (preset: string) => {
      engine?.setEqPreset(preset);
      persistSettings({ ...settings, eqPreset: preset });
    },
    [engine, persistSettings, settings]
  );

  const setBassBoost = useCallback(
    (value: number) => {
      engine?.setBassBoost(value);
      persistSettings({ ...settings, bassBoost: value });
    },
    [engine, persistSettings, settings]
  );

  const setVirtualizer = useCallback(
    (value: number) => {
      engine?.setVirtualizer(value);
      persistSettings({ ...settings, virtualizer: value });
    },
    [engine, persistSettings, settings]
  );

  const setAccent = useCallback(
    (color: string) => {
      persistSettings({ ...settings, accent: color });
    },
    [persistSettings, settings]
  );

  useEffect(() => {
    engine?.setEqPreset(settings.eqPreset);
    engine?.setBassBoost(settings.bassBoost);
    engine?.setVirtualizer(settings.virtualizer);
    engine?.setSpeed(settings.speed);
    engine?.setVolume(settings.volume);
    shuffleRef.current = settings.shuffle;
    repeatRef.current = settings.repeat;
    sleepRef.current = settings.sleepTimerMinutes;
  }, [engine, settings]);

  const importFiles = useCallback(
    async (files: File[]) => {
      const audioFiles = files.filter(
        (file) =>
          file.type.startsWith("audio/") ||
          /\.(mp3|m4a|aac|flac|wav|ogg|oga|opus|3gp)$/i.test(file.name)
      );
      let added = 0;
      let skipped = 0;

      for (const file of audioFiles) {
        const nameBased = parseFileName(file.name);
        let metadata: Awaited<ReturnType<typeof parseMetadata>> = {};
        try {
          metadata = await parseMetadata(file);
        } catch {
          metadata = {};
        }
        const id = `${file.name}-${file.size}-${file.lastModified}`;
        const existing = await idb.get<Song>(STORES.songs, id);
        if (existing) {
          skipped++;
          continue;
        }
        const song: Song = {
          id,
          title: metadata.title || nameBased.title,
          artist: metadata.artist || nameBased.artist,
          album: metadata.album || "Unknown Album",
          duration: 0,
          fileName: file.name,
          mimeType: file.type || "audio/mpeg",
          sizeBytes: file.size,
          artwork: metadata.artwork,
          dateAdded: Date.now(),
          playCount: 0,
          isFavorite: false,
        };
        await idb.put(STORES.blobs, file, song.id);
        await idb.put(STORES.songs, song);
        if (metadata.artwork) song.artworkUrl = URL.createObjectURL(metadata.artwork);
        setSongs((prev) => [...prev, song]);
        added++;
      }
      return { added, skipped };
    },
    []
  );

  const removeSong = useCallback(async (id: string) => {
    const song = findSong(id);
    const isRemote = song?.source === "audius";
    if (isRemote) {
      await idb.delete(STORES.audius, id);
      remoteSongsRef.current = remoteSongsRef.current.filter((item) => item.id !== id);
      setRemoteSongs((prev) => prev.filter((item) => item.id !== id));
    } else {
      await idb.delete(STORES.songs, id);
      await idb.delete(STORES.blobs, id);
    }
    const url = urlCache.current.get(id);
    if (url) {
      URL.revokeObjectURL(url);
      urlCache.current.delete(id);
    }
    setSongs((prev) => prev.filter((song) => song.id !== id));
    setQueue((prev) => prev.filter((songId) => songId !== id));
  }, [findSong]);

  const toggleFavorite = useCallback(async (id: string) => {
    const song = findSong(id);
    if (!song) return;
    const next = { ...song, isFavorite: !song.isFavorite };
    if (song.source === "audius") {
      await idb.put(STORES.audius, next);
      remoteSongsRef.current = remoteSongsRef.current.map((item) => (item.id === id ? next : item));
      setRemoteSongs((prev) => prev.map((item) => (item.id === id ? next : item)));
      return;
    }
    await idb.put(STORES.songs, { ...next, artworkUrl: undefined });
    setSongs((prev) => prev.map((item) => (item.id === id ? next : item)));
  }, [findSong]);

  const createPlaylist = useCallback(
    (name: string) => {
      const playlist: Playlist = {
        id: uid(),
        name: name.trim() || "New Playlist",
        createdAt: Date.now(),
        updatedAt: Date.now(),
        isFavorite: false,
        songIds: [],
      };
      void idb.put(STORES.playlists, playlist);
      setPlaylists((prev) => [playlist, ...prev]);
      return playlist.id;
    },
    []
  );

  const persistPlaylist = useCallback((playlist: Playlist) => {
    void idb.put(STORES.playlists, playlist);
    setPlaylists((prev) => prev.map((item) => (item.id === playlist.id ? playlist : item)));
  }, []);

  const renamePlaylist = useCallback(
    async (id: string, name: string) => {
      const playlist = playlists.find((item) => item.id === id);
      if (!playlist) return;
      persistPlaylist({ ...playlist, name: name.trim() || playlist.name, updatedAt: Date.now() });
    },
    [persistPlaylist, playlists]
  );

  const deletePlaylist = useCallback(
    async (id: string) => {
      await idb.delete(STORES.playlists, id);
      setPlaylists((prev) => prev.filter((item) => item.id !== id));
    },
    []
  );

  const togglePlaylistFavorite = useCallback(
    async (id: string) => {
      const playlist = playlists.find((item) => item.id === id);
      if (!playlist) return;
      persistPlaylist({ ...playlist, isFavorite: !playlist.isFavorite, updatedAt: Date.now() });
    },
    [persistPlaylist, playlists]
  );

  const addToPlaylist = useCallback(
    async (playlistId: string, songIds: string[]) => {
      const playlist = playlists.find((item) => item.id === playlistId);
      if (!playlist) return;
      const merged = Array.from(new Set([...playlist.songIds, ...songIds]));
      persistPlaylist({ ...playlist, songIds: merged, updatedAt: Date.now() });
    },
    [persistPlaylist, playlists]
  );

  const removeFromPlaylist = useCallback(
    async (playlistId: string, songId: string) => {
      const playlist = playlists.find((item) => item.id === playlistId);
      if (!playlist) return;
      persistPlaylist({
        ...playlist,
        songIds: playlist.songIds.filter((id) => id !== songId),
        updatedAt: Date.now(),
      });
    },
    [persistPlaylist, playlists]
  );

  const reorderPlaylist = useCallback(
    async (playlistId: string, songIds: string[]) => {
      const playlist = playlists.find((item) => item.id === playlistId);
      if (!playlist) return;
      persistPlaylist({ ...playlist, songIds, updatedAt: Date.now() });
    },
    [persistPlaylist, playlists]
  );

  const addToQueue = useCallback((list: Song[]) => {
    setQueue((prev) => [...prev, ...list.map((song) => song.id)]);
  }, []);

  const playNext = useCallback((list: Song[]) => {
    setQueue((prev) => {
      const insertAt = Math.max(0, queueIndexRef.current + 1);
      return [...prev.slice(0, insertAt), ...list.map((song) => song.id), ...prev.slice(insertAt)];
    });
  }, []);

  const removeFromQueue = useCallback((index: number) => {
    setQueue((prev) => {
      const next = prev.filter((_, i) => i !== index);
      if (index < queueIndexRef.current) {
        queueIndexRef.current -= 1;
        setQueueIndex(queueIndexRef.current);
      }
      return next;
    });
  }, []);

  const moveInQueue = useCallback((from: number, to: number) => {
    setQueue((prev) => {
      const next = [...prev];
      const [moved] = next.splice(from, 1);
      next.splice(to, 0, moved);
      return next;
    });
  }, []);

  const clearQueue = useCallback(() => {
    setQueue([]);
    setQueueIndex(-1);
    queueRef.current = [];
    queueIndexRef.current = -1;
    engine?.pause();
    setIsPlaying(false);
    setCurrentSongId(null);
    currentRef.current = null;
  }, [engine]);

  const saveQueueAsPlaylist = useCallback(
    (name: string) => {
      const playlist: Playlist = {
        id: uid(),
        name: name.trim() || "Saved Queue",
        createdAt: Date.now(),
        updatedAt: Date.now(),
        isFavorite: false,
        songIds: [...queueRef.current],
      };
      void idb.put(STORES.playlists, playlist);
      setPlaylists((prev) => [playlist, ...prev]);
    },
    []
  );

  const setSleepTimer = useCallback(
    (minutes: number) => {
      sleepRef.current = minutes;
      setSleepTimerState(minutes);
      persistSettings({ ...settings, sleepTimerMinutes: minutes });
    },
    [persistSettings, settings]
  );

  useEffect(() => {
    if (sleepTimer <= 0) return;
    const timeout = window.setTimeout(() => {
      engine?.pause();
      setIsPlaying(false);
      setSleepTimer(0);
    }, sleepTimer * 60 * 1000);
    return () => window.clearTimeout(timeout);
  }, [sleepTimer, engine, setSleepTimer]);

  const clearPlaybackError = useCallback(() => setPlaybackError(null), []);

  const clearHistory = useCallback(async () => {
    await idb.clear(STORES.history);
    setHistory([]);
  }, []);

  const resetSettings = useCallback(() => {
    persistSettings(DEFAULT_SETTINGS);
  }, [persistSettings]);

  useEffect(() => {
    if (typeof navigator === "undefined" || !("mediaSession" in navigator)) return;
    const song = allSongs.find((item) => item.id === currentSongId);
    if (!song) return;
    navigator.mediaSession.metadata = new MediaMetadata({
      title: song.title,
      artist: song.artist,
      album: song.album,
      artwork: song.artworkUrl ? [{ src: song.artworkUrl, sizes: "512x512" }] : [],
    });
  }, [currentSongId, allSongs]);

  useEffect(() => {
    if (typeof navigator === "undefined" || !("mediaSession" in navigator)) return;
    navigator.mediaSession.setActionHandler("play", () => {
      void engine?.play();
      setIsPlaying(true);
    });
    navigator.mediaSession.setActionHandler("pause", () => {
      engine?.pause();
      setIsPlaying(false);
    });
    navigator.mediaSession.setActionHandler("previoustrack", previous);
    navigator.mediaSession.setActionHandler("nexttrack", next);
  }, [engine, next, previous]);

  const value: LALusicContextValue = {
    ready,
    songs,
    remoteSongs,
    allSongs,
    playlists,
    history,
    settings,
    queue,
    queueIndex,
    currentSongId,
    isPlaying,
    position,
    duration,
    search,
    setSearch,
    playbackError,
    clearPlaybackError,
    importFiles,
    removeSong,
    toggleFavorite,
    createPlaylist,
    renamePlaylist,
    deletePlaylist,
    togglePlaylistFavorite,
    addToPlaylist,
    removeFromPlaylist,
    reorderPlaylist,
    playSongs,
    playShuffled,
    playSong,
    registerOnlineSongs,
    togglePlay,
    next,
    previous,
    seek,
    setSpeed,
    setVolume,
    setShuffle,
    setRepeat,
    setEqPreset,
    setBassBoost,
    setVirtualizer,
    setAccent,
    addToQueue,
    playNext,
    removeFromQueue,
    moveInQueue,
    clearQueue,
    saveQueueAsPlaylist,
    sleepTimer,
    setSleepTimer,
    clearHistory,
    resetSettings,
    objectUrlFor,
  };

  return <LALusicContext.Provider value={value}>{children}</LALusicContext.Provider>;
}
