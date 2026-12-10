"use client";

import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { useLALusic } from "./store";
import { Artwork, EmptyState, Prompt, Section, SongRow, Stat } from "./ui";
import {
  audiusSongId,
  fetchTrendingAudius,
  searchAudius,
  trackToSong,
  type AudiusTrack,
} from "@/lib/lalusic/audius";

const ACCENTS = [
  { hex: "#A855F7", name: "Purple" },
  { hex: "#7C3AED", name: "Violet" },
  { hex: "#EC4899", name: "Pink" },
  { hex: "#3B82F6", name: "Blue" },
  { hex: "#06B6D4", name: "Cyan" },
  { hex: "#10B981", name: "Emerald" },
  { hex: "#F59E0B", name: "Amber" },
  { hex: "#EF4444", name: "Red" },
];

export function useImport() {
  const { importFiles } = useLALusic();
  const inputRef = useRef<HTMLInputElement>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState<string | null>(null);

  const pick = () => inputRef.current?.click();

  const onFiles = async (files: FileList | null) => {
    if (!files || files.length === 0) return;
    setBusy(true);
    try {
      const result = await importFiles(Array.from(files));
      setMessage(
        result.added > 0
          ? `Imported ${result.added} track${result.added === 1 ? "" : "s"}${result.skipped ? ` • ${result.skipped} already in library` : ""}`
          : "Those files are already in your library."
      );
    } catch (error) {
      setMessage(error instanceof Error ? error.message : "Import failed.");
    } finally {
      setBusy(false);
      if (inputRef.current) inputRef.current.value = "";
    }
  };

  const input = (
    <input
      ref={inputRef}
      type="file"
      accept="audio/*,.mp3,.m4a,.aac,.flac,.wav,.ogg"
      multiple
      className="hidden"
      onChange={(event) => onFiles(event.target.files)}
    />
  );

  return { pick, busy, message, input };
}

function greeting() {
  const hour = new Date().getHours();
  if (hour < 12) return "Good morning";
  if (hour < 17) return "Good afternoon";
  return "Good evening";
}

export function HomeScreen({
  onOpenLibrary,
  onOpenPlaylist,
  onOpenFavorites,
}: {
  onOpenLibrary: () => void;
  onOpenPlaylist: (id: string) => void;
  onOpenFavorites: () => void;
}) {
  const { songs, playlists, history, playSongs, playShuffled } = useLALusic();
  const { pick, busy, message, input } = useImport();

  const recentlyAdded = useMemo(
    () => [...songs].sort((a, b) => b.dateAdded - a.dateAdded).slice(0, 12),
    [songs]
  );
  const mostPlayed = useMemo(
    () => [...songs].filter((song) => song.playCount > 0).sort((a, b) => b.playCount - a.playCount).slice(0, 12),
    [songs]
  );
  const continueSong = useMemo(() => {
    const last = history[0];
    return last ? songs.find((song) => song.id === last.songId) : undefined;
  }, [history, songs]);
  const favorites = songs.filter((song) => song.isFavorite);
  const artists = new Set(songs.map((song) => song.artist)).size;
  const albums = new Set(songs.map((song) => song.album)).size;
  const totalSeconds = songs.reduce((sum, song) => sum + song.duration, 0);

  return (
    <div className="space-y-1">
      {input}
      <header className="relative overflow-hidden rounded-3xl bg-gradient-to-br from-[var(--accent)]/25 via-[#12121A] to-[#12121A] px-5 py-6">
        <p className="text-[11px] font-semibold uppercase tracking-[0.25em] text-[var(--accent)]">LALUSiC</p>
        <h1 className="mt-1 text-[32px] font-bold tracking-tight text-white">{greeting()}</h1>
        <p className="text-[13px] text-[#A1A1AA]">Your music. Your control. Anytime. Anywhere.</p>

        <button
          onClick={pick}
          disabled={busy}
          className="mt-5 inline-flex items-center gap-2 rounded-xl bg-[var(--accent)] px-4 py-2.5 text-sm font-semibold text-white shadow-[0_12px_30px_-12px_var(--accent)] transition hover:brightness-110 disabled:opacity-60"
        >
          <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
            <path d="M17.65 6.35A8 8 0 1 0 19.73 14h-2.08A6 6 0 1 1 12 6a5.9 5.9 0 0 1 4.22 1.78L13 11h7V4z" />
          </svg>
          {busy ? "Importing…" : "Scan / import music"}
        </button>
        {message ? <p className="mt-3 text-xs text-[#A1A1AA]">{message}</p> : null}
      </header>

      <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4">
        <Stat label="Tracks" value={String(songs.length)} />
        <Stat label="Artists" value={String(artists)} />
        <Stat label="Albums" value={String(albums)} />
        <Stat
          label="Runtime"
          value={totalSeconds ? `${Math.round(totalSeconds / 60)} min` : "0 min"}
        />
      </div>

      {continueSong ? (
        <Section title="Continue listening">
          <button
            onClick={() => playSongs([continueSong])}
            className="flex w-full items-center gap-4 rounded-2xl bg-[#12121A] p-4 text-left transition hover:bg-white/5"
          >
            <Artwork url={continueSong.artworkUrl} title={continueSong.title} size={72} radius={18} glow />
            <span className="min-w-0">
              <span className="block truncate text-[15px] font-semibold text-white">{continueSong.title}</span>
              <span className="block truncate text-[13px] text-[#A1A1AA]">{continueSong.artist}</span>
              <span className="mt-2 inline-flex items-center gap-1 text-[12px] font-semibold text-[var(--accent)]">
                <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor"><path d="M8 5v14l11-7z" /></svg>
                Resume playback
              </span>
            </span>
          </button>
        </Section>
      ) : null}

      {songs.length === 0 ? (
        <div className="mt-6">
          <EmptyState
            title="Your library is empty"
            message="Import MP3, M4A, AAC, FLAC, WAV or OGG files from your device. Everything is stored locally in your browser — nothing is uploaded."
            actionLabel={busy ? "Importing…" : "Import music"}
            onAction={pick}
          />
        </div>
      ) : null}

      {recentlyAdded.length ? (
        <Section title="Recently added" action="See all" onAction={onOpenLibrary}>
          <div className="flex gap-3 overflow-x-auto pb-2">
            {recentlyAdded.map((song) => (
              <button
                key={song.id}
                onClick={() => playSongs([song])}
                className="w-[136px] shrink-0 text-left"
              >
                <Artwork url={song.artworkUrl} title={song.title} size={136} radius={16} glow />
                <p className="mt-2 truncate text-[13px] font-semibold text-white">{song.title}</p>
                <p className="truncate text-[12px] text-[#A1A1AA]">{song.artist}</p>
              </button>
            ))}
          </div>
        </Section>
      ) : null}

      {mostPlayed.length ? (
        <Section title="Most played" action="Shuffle" onAction={() => playShuffled(mostPlayed)}>
          <div className="space-y-0.5 rounded-2xl bg-[#12121A] px-2 py-1">
            {mostPlayed.slice(0, 8).map((song) => (
              <SongRow
                key={song.id}
                title={song.title}
                subtitle={`${song.artist} • ${song.playCount} plays`}
                artwork={song.artworkUrl}
                onPlay={() => playSongs(mostPlayed, mostPlayed.indexOf(song))}
              />
            ))}
          </div>
        </Section>
      ) : null}

      {favorites.length ? (
        <Section title="Favourite tracks" action="Open" onAction={onOpenFavorites}>
          <div className="flex gap-3 overflow-x-auto pb-2">
            {favorites.slice(0, 12).map((song) => (
              <button key={song.id} onClick={() => playSongs([song])} className="w-[136px] shrink-0 text-left">
                <Artwork url={song.artworkUrl} title={song.title} size={136} radius={16} />
                <p className="mt-2 truncate text-[13px] font-semibold text-white">{song.title}</p>
                <p className="truncate text-[12px] text-[#A1A1AA]">{song.artist}</p>
              </button>
            ))}
          </div>
        </Section>
      ) : null}

      {playlists.length ? (
        <Section title="Your playlists">
          <div className="flex gap-3 overflow-x-auto pb-2">
            {playlists.map((playlist) => (
              <button
                key={playlist.id}
                onClick={() => onOpenPlaylist(playlist.id)}
                className="w-[136px] shrink-0 text-left"
              >
                <Artwork size={136} radius={16} />
                <p className="mt-2 truncate text-[13px] font-semibold text-white">{playlist.name}</p>
                <p className="text-[12px] text-[#A1A1AA]">{playlist.songIds.length} tracks</p>
              </button>
            ))}
          </div>
        </Section>
      ) : null}
    </div>
  );
}

type SortKey = "title" | "artist" | "album" | "dateAdded";

export function LibraryScreen() {
  const { songs, playSongs, playShuffled, toggleFavorite } = useLALusic();
  const [tab, setTab] = useState<"songs" | "artists" | "albums" | "folders">("songs");
  const [query, setQuery] = useState("");
  const [sortKey, setSortKey] = useState<SortKey>("title");
  const [asc, setAsc] = useState(true);

  const filtered = useMemo(() => {
    const needle = query.trim().toLowerCase();
    const list = needle
      ? songs.filter(
          (song) =>
            song.title.toLowerCase().includes(needle) ||
            song.artist.toLowerCase().includes(needle) ||
            song.album.toLowerCase().includes(needle)
        )
      : [...songs];
    const direction = asc ? 1 : -1;
    return list.sort((a, b) => {
      if (sortKey === "dateAdded") return (a.dateAdded - b.dateAdded) * direction;
      return a[sortKey].localeCompare(b[sortKey]) * direction;
    });
  }, [songs, query, sortKey, asc]);

  const groups = useMemo(() => {
    if (tab === "songs") return [];
    const map = new Map<string, typeof songs>();
    filtered.forEach((song) => {
      const key =
        tab === "artists" ? song.artist : tab === "albums" ? song.album : song.fileName.split("/").slice(0, -1).join("/") || "Unknown folder";
      map.set(key, [...(map.get(key) ?? []), song]);
    });
    return Array.from(map.entries());
  }, [filtered, tab]);

  const tabs: Array<[typeof tab, string]> = [
    ["songs", "Songs"],
    ["artists", "Artists"],
    ["albums", "Albums"],
    ["folders", "Folders"],
  ];

  return (
    <div>
      <h1 className="text-[32px] font-bold tracking-tight text-white">Library</h1>
      <div className="relative mt-4">
        <input
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Search songs, artists, albums"
          className="w-full rounded-2xl border border-white/5 bg-[#12121A] px-4 py-3 pr-10 text-sm text-white outline-none placeholder:text-[#A1A1AA] focus:border-[var(--accent)]/60"
        />
        {query ? (
          <button
            onClick={() => setQuery("")}
            className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full p-1 text-[#A1A1AA] hover:bg-white/10"
            aria-label="Clear search"
          >
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor"><path d="M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 5.7 18.3 4.3 16.9 10.6 10.6 4.3 4.3 5.7 2.9 12 9.2l4.9-4.9z" /></svg>
          </button>
        ) : null}
      </div>

      <div className="mt-3 flex gap-2 overflow-x-auto pb-1">
        {tabs.map(([key, label]) => (
          <button
            key={key}
            onClick={() => setTab(key)}
            className={`shrink-0 rounded-xl px-3.5 py-2 text-[13px] font-semibold ${
              tab === key ? "bg-[var(--accent)]/18 text-[var(--accent)]" : "bg-[#12121A] text-[#A1A1AA]"
            }`}
          >
            {label}
          </button>
        ))}
      </div>

      <div className="mt-3 flex items-center gap-2">
        <select
          value={sortKey}
          onChange={(event) => setSortKey(event.target.value as SortKey)}
          className="rounded-xl bg-[#12121A] px-3 py-2 text-[13px] text-[#A1A1AA] outline-none"
        >
          <option value="title">Title</option>
          <option value="artist">Artist</option>
          <option value="album">Album</option>
          <option value="dateAdded">Date added</option>
        </select>
        <button
          onClick={() => setAsc((value) => !value)}
          className="rounded-xl bg-[#12121A] px-3 py-2 text-[13px] text-[#A1A1AA]"
        >
          {asc ? "Ascending" : "Descending"}
        </button>
        {tab === "songs" && filtered.length ? (
          <button
            onClick={() => playShuffled(filtered)}
            className="ml-auto rounded-xl bg-[#12121A] px-3 py-2 text-[13px] text-[#A1A1AA]"
          >
            Shuffle all
          </button>
        ) : null}
      </div>

      {filtered.length === 0 ? (
        <div className="mt-6">
          <EmptyState
            title={query ? "No results" : "No music found"}
            message={
              query
                ? "Nothing matched your search. Try another title, artist or album."
                : "Import local audio files to build your library."
            }
          />
        </div>
      ) : tab === "songs" ? (
        <div className="mt-2 space-y-0.5">
          {filtered.map((song) => (
            <SongRow
              key={song.id}
              title={song.title}
              subtitle={`${song.artist} • ${song.album}`}
              artwork={song.artworkUrl}
              favorite={song.isFavorite}
              onFavorite={() => toggleFavorite(song.id)}
              onPlay={() => playSongs(filtered, filtered.indexOf(song))}
            />
          ))}
        </div>
      ) : (
        <div className="mt-2 space-y-0.5">
          {groups.map(([name, list]) => (
            <SongRow
              key={name}
              title={name}
              subtitle={`${list.length} tracks`}
              artwork={list[0]?.artworkUrl}
              onPlay={() => playSongs(list)}
            />
          ))}
        </div>
      )}
    </div>
  );
}

export function OnlineScreen() {
  const { remoteSongs, registerOnlineSongs, playSongs, playShuffled, addToQueue, playNext, toggleFavorite } =
    useLALusic();

  const [query, setQuery] = useState("");
  const [tracks, setTracks] = useState<AudiusTrack[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [online, setOnline] = useState(true);
  const requestRef = useRef(0);
  const wasOnlineRef = useRef(true);

  const load = useCallback(
    async (value: string) => {
      const requestId = requestRef.current + 1;
      requestRef.current = requestId;
      setLoading(true);
      setError(null);
      try {
        const result = value.trim()
          ? await searchAudius(value.trim(), 20)
          : await fetchTrendingAudius(20);
        if (requestRef.current !== requestId) return;
        setTracks(result.tracks);
        registerOnlineSongs(result.tracks);
      } catch (cause) {
        if (requestRef.current !== requestId) return;
        setTracks([]);
        setError(
          cause instanceof Error ? cause.message : "Could not reach the Audius catalogue. Try again shortly."
        );
      } finally {
        if (requestRef.current === requestId) setLoading(false);
      }
    },
    [registerOnlineSongs]
  );

  useEffect(() => {
    const timer = window.setTimeout(() => {
      void load(query);
    }, query.trim() ? 400 : 0);
    return () => window.clearTimeout(timer);
  }, [query, load]);

  useEffect(() => {
    const update = () => setOnline(navigator.onLine);
    update();
    window.addEventListener("online", update);
    window.addEventListener("offline", update);
    return () => {
      window.removeEventListener("online", update);
      window.removeEventListener("offline", update);
    };
  }, []);

  useEffect(() => {
    const wasOnline = wasOnlineRef.current;
    wasOnlineRef.current = online;
    if (online && !wasOnline) void load(query);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [online]);

  const songs = useMemo(
    () =>
      tracks.map((track) =>
        trackToSong(
          track,
          remoteSongs.find((song) => song.id === audiusSongId(track.id))?.isFavorite ?? false
        )
      ),
    [tracks, remoteSongs]
  );

  const favorites = useMemo(
    () => new Set(remoteSongs.filter((song) => song.isFavorite).map((song) => song.id)),
    [remoteSongs]
  );

  return (
    <div>
      <div className="flex items-center justify-between gap-3">
        <h1 className="text-[32px] font-bold tracking-tight text-white">Online</h1>
        <a
          href="https://audius.co"
          target="_blank"
          rel="noreferrer noopener"
          className="flex items-center gap-1.5 rounded-xl border border-white/10 px-3 py-1.5 text-[11px] font-semibold text-[#A1A1AA] hover:bg-white/5"
        >
          Powered by Audius
          <svg viewBox="0 0 24 24" width="12" height="12" fill="currentColor">
            <path d="M14 3v5h5v2h-5v6a3 3 0 0 1-3 3H9v-2h2a1 1 0 0 0 1-1V3z" />
          </svg>
        </a>
      </div>
      <p className="mt-1 text-[13px] text-[#A1A1AA]">
        Search and stream music shared by artists on Audius. Playlists you build stay on this device.
      </p>

      {!online ? (
        <div className="mt-4 rounded-2xl border border-[var(--accent)]/40 bg-[var(--accent)]/10 px-4 py-3 text-[13px] text-white/85">
          You are offline. Local music keeps working — online search and streaming resume automatically once the
          connection is back.
        </div>
      ) : null}

      <div className="relative mt-4">
        <input
          value={query}
          onChange={(event) => setQuery(event.target.value)}
          placeholder="Search Audius for tracks, artists or moods"
          className="w-full rounded-2xl border border-white/5 bg-[#12121A] px-4 py-3 pr-10 text-sm text-white outline-none placeholder:text-[#A1A1AA] focus:border-[var(--accent)]/60"
        />
        {query ? (
          <button
            onClick={() => setQuery("")}
            className="absolute right-3 top-1/2 -translate-y-1/2 rounded-full p-1 text-[#A1A1AA] hover:bg-white/10"
            aria-label="Clear search"
          >
            <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
              <path d="M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 5.7 18.3 4.3 16.9 10.6 10.6 4.3 4.3 5.7 2.9 12 9.2l4.9-4.9z" />
            </svg>
          </button>
        ) : null}
      </div>

      <div className="mt-3 flex items-center gap-2">
        <button
          onClick={() => void load(query)}
          disabled={loading}
          className="rounded-xl bg-[var(--accent)] px-3.5 py-2 text-[13px] font-semibold text-white disabled:opacity-60"
        >
          {loading ? "Searching…" : "Search"}
        </button>
        {songs.length ? (
          <>
            <button
              onClick={() => playSongs(songs)}
              className="rounded-xl bg-[#12121A] px-3.5 py-2 text-[13px] font-semibold text-white"
            >
              Play all
            </button>
            <button
              onClick={() => playShuffled(songs)}
              className="rounded-xl bg-[#12121A] px-3.5 py-2 text-[13px] font-semibold text-white"
            >
              Shuffle
            </button>
          </>
        ) : null}
        <span className="ml-auto text-[12px] text-[#A1A1AA]">
          {loading ? "Loading…" : error ? "Unavailable" : `${tracks.length} result${tracks.length === 1 ? "" : "s"}`}
        </span>
      </div>

      {error ? (
        <div className="mt-4 rounded-2xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-[13px] text-red-200">
          {error}
        </div>
      ) : null}

      {loading && tracks.length === 0 ? (
        <div className="mt-4 space-y-2">
          {[0, 1, 2, 3].map((row) => (
            <div key={row} className="flex animate-pulse items-center gap-3 rounded-2xl bg-[#12121A] p-3">
              <div className="h-12 w-12 rounded-xl bg-white/5" />
              <div className="flex-1 space-y-2">
                <div className="h-3 w-2/5 rounded bg-white/8" />
                <div className="h-3 w-1/4 rounded bg-white/5" />
              </div>
            </div>
          ))}
        </div>
      ) : null}

      {!loading && !error && tracks.length === 0 ? (
        <div className="mt-6">
          <EmptyState
            title={query ? "No online matches" : "Nothing to show yet"}
            message={
              query
                ? "Audius could not find tracks for that search. Try a different title, artist or mood."
                : "Trending tracks from Audius will appear here once the catalogue loads."
            }
          />
        </div>
      ) : null}

      {tracks.length ? (
        <div className="mt-3 space-y-0.5">
          {tracks.map((track, index) => {
            const song = songs[index];
            return (
              <div key={track.id} className="flex items-center gap-1">
                <div className="min-w-0 flex-1">
                  <SongRow
                    title={track.title}
                    subtitle={[track.artist, track.genre, track.mood].filter(Boolean).join(" • ")}
                    artwork={track.artworkUrl}
                    artworkUrls={track.artworkUrls}
                    favorite={favorites.has(audiusSongId(track.id))}
                    onFavorite={() => toggleFavorite(audiusSongId(track.id))}
                    onPlay={() => playSongs(songs, index)}
                  />
                </div>
                <button
                  onClick={() => addToQueue([song])}
                  className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10"
                  aria-label={`Add ${track.title} to queue`}
                >
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                    <path d="M3 6h12v2H3zm0 5h12v2H3zm0 5h8v2H3zm13.5-9L21 8.2V4l-1.5.6z" />
                  </svg>
                </button>
                <button
                  onClick={() => playNext([song])}
                  className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10"
                  aria-label={`Play ${track.title} next`}
                >
                  <svg viewBox="0 0 24 24" width="16" height="16" fill="currentColor">
                    <path d="M6 6l9 6-9 6zm11 0h2v12h-2z" />
                  </svg>
                </button>
              </div>
            );
          })}
        </div>
      ) : null}

      <p className="mt-8 text-center text-[11px] leading-relaxed text-[#A1A1AA]/80">
        Music on this screen is streamed from Audius and belongs to the artists who shared it.
        <br />
        <a
          href="https://audius.co"
          target="_blank"
          rel="noreferrer noopener"
          className="font-semibold text-[var(--accent)] hover:underline"
        >
          Discover more on audius.co
        </a>
      </p>
    </div>
  );
}

export function PlaylistsScreen({ onOpen }: { onOpen: (id: string) => void }) {
  const { playlists, createPlaylist } = useLALusic();
  const [creating, setCreating] = useState(false);

  return (
    <div>
      <div className="flex items-center justify-between">
        <h1 className="text-[32px] font-bold tracking-tight text-white">Playlists</h1>
        <button
          onClick={() => setCreating(true)}
          className="rounded-xl bg-[var(--accent)] px-3.5 py-2 text-[13px] font-semibold text-white shadow-[0_12px_30px_-14px_var(--accent)]"
        >
          New playlist
        </button>
      </div>
      <Prompt
        open={creating}
        title="New playlist"
        placeholder="Playlist name"
        onSubmit={(value) => {
          const id = createPlaylist(value);
          onOpen(id);
        }}
        onClose={() => setCreating(false)}
      />

      {playlists.length === 0 ? (
        <div className="mt-6">
          <EmptyState
            title="No playlists yet"
            message="Create a playlist to group the tracks you love. Playlists are stored on this device only."
            actionLabel="Create playlist"
            onAction={() => setCreating(true)}
          />
        </div>
      ) : (
        <div className="mt-4 space-y-2">
          {playlists.map((playlist) => (
            <button
              key={playlist.id}
              onClick={() => onOpen(playlist.id)}
              className="flex w-full items-center gap-3 rounded-2xl bg-[#12121A] p-3 text-left transition hover:bg-white/5"
            >
              <Artwork
                url={playlist.songIds[0] ? undefined : undefined}
                size={60}
                radius={16}
              />
              <span className="min-w-0 flex-1">
                <span className="block truncate text-[15px] font-semibold text-white">{playlist.name}</span>
                <span className="block truncate text-[13px] text-[#A1A1AA]">{playlist.songIds.length} tracks</span>
              </span>
              {playlist.isFavorite ? (
                <svg viewBox="0 0 24 24" width="18" height="18" fill="var(--accent)"><path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" /></svg>
              ) : null}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

export function PlaylistDetailScreen({
  playlistId,
  onBack,
}: {
  playlistId: string;
  onBack: () => void;
}) {
  const {
    playlists,
    allSongs,
    playSongs,
    playShuffled,
    removeFromPlaylist,
    reorderPlaylist,
    renamePlaylist,
    deletePlaylist,
    togglePlaylistFavorite,
    toggleFavorite,
  } = useLALusic();
  const playlist = playlists.find((item) => item.id === playlistId);
  const [renaming, setRenaming] = useState(false);
  const playlistSongs = useMemo(
    () =>
      (playlist?.songIds ?? []).map((id) => allSongs.find((song) => song.id === id)).filter(Boolean) as typeof allSongs,
    [playlist?.songIds, allSongs]
  );

  if (!playlist) {
    return (
      <div>
        <button onClick={onBack} className="text-sm text-[var(--accent)]">← Back</button>
        <div className="mt-4">
          <EmptyState title="Playlist not found" message="This playlist may have been deleted." />
        </div>
      </div>
    );
  }

  return (
    <div>
      <div className="flex items-center gap-2">
        <button onClick={onBack} className="rounded-full p-2 text-white/80 hover:bg-white/10" aria-label="Back">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M20 11H7.8l5.6-5.6L12 4l-8 8 8 8 1.4-1.4L7.8 13H20z" /></svg>
        </button>
        <h1 className="min-w-0 flex-1 truncate text-[26px] font-bold tracking-tight text-white">{playlist.name}</h1>
        <button onClick={() => setRenaming(true)} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="Rename">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M3 17.25V21h3.75L17.8 9.94l-3.75-3.75zM20.7 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75z" /></svg>
        </button>
        <button onClick={() => togglePlaylistFavorite(playlist.id)} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="Favourite playlist">
          <svg viewBox="0 0 24 24" width="18" height="18" fill={playlist.isFavorite ? "var(--accent)" : "none"} stroke={playlist.isFavorite ? "var(--accent)" : "currentColor"} strokeWidth="1.8"><path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" /></svg>
        </button>
        <button onClick={() => { deletePlaylist(playlist.id); onBack(); }} className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10" aria-label="Delete playlist">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="currentColor"><path d="M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6zM19 4h-3.5l-1-1h-5l-1 1H5v2h14z" /></svg>
        </button>
      </div>

      <Prompt
        open={renaming}
        title="Rename playlist"
        initialValue={playlist.name}
        onSubmit={(value) => renamePlaylist(playlist.id, value)}
        onClose={() => setRenaming(false)}
      />

      <div className="mt-4 flex items-center gap-3 rounded-2xl bg-[#12121A] p-4">
        <Artwork size={92} radius={22} glow />
        <div className="min-w-0">
          <p className="truncate text-[20px] font-bold text-white">{playlist.name}</p>
          <p className="text-[13px] text-[#A1A1AA]">{playlistSongs.length} tracks</p>
          <div className="mt-3 flex gap-2">
            <button onClick={() => playSongs(playlistSongs)} className="rounded-xl bg-[var(--accent)] px-3.5 py-2 text-[13px] font-semibold text-white">Play</button>
            <button onClick={() => playShuffled(playlistSongs)} className="rounded-xl bg-white/10 px-3.5 py-2 text-[13px] font-semibold text-white">Shuffle</button>
          </div>
        </div>
      </div>

      {playlistSongs.length === 0 ? (
        <div className="mt-4">
          <EmptyState title="This playlist is empty" message="Use the ⋮ menu on any track to add it here." />
        </div>
      ) : (
        <div className="mt-2 space-y-0.5">
          {playlistSongs.map((song, index) => (
            <div key={song.id} className="flex items-center gap-1">
              <div className="min-w-0 flex-1">
                <SongRow
                  title={song.title}
                  subtitle={song.artist}
                  artwork={song.artworkUrl}
                  favorite={song.isFavorite}
                  onFavorite={() => toggleFavorite(song.id)}
                  onPlay={() => playSongs(playlistSongs, index)}
                />
              </div>
              <div className="flex flex-col">
                <button
                  onClick={() => {
                    const ids = [...playlist.songIds];
                    const [moved] = ids.splice(index, 1);
                    ids.splice(Math.max(0, index - 1), 0, moved);
                    reorderPlaylist(playlist.id, ids);
                  }}
                  className="rounded-full p-1 text-[#A1A1AA] hover:bg-white/10"
                  aria-label="Move up"
                >
                  <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor"><path d="M12 8l-6 6h12z" /></svg>
                </button>
                <button
                  onClick={() => {
                    const ids = [...playlist.songIds];
                    const [moved] = ids.splice(index, 1);
                    ids.splice(Math.min(ids.length, index + 1), 0, moved);
                    reorderPlaylist(playlist.id, ids);
                  }}
                  className="rounded-full p-1 text-[#A1A1AA] hover:bg-white/10"
                  aria-label="Move down"
                >
                  <svg viewBox="0 0 24 24" width="13" height="13" fill="currentColor"><path d="M12 16l6-6H6z" /></svg>
                </button>
              </div>
              <button
                onClick={() => removeFromPlaylist(playlist.id, song.id)}
                className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10"
                aria-label="Remove from playlist"
              >
                <svg viewBox="0 0 24 24" width="15" height="15" fill="currentColor"><path d="M6 19a2 2 0 0 0 2 2h8a2 2 0 0 0 2-2V7H6zM19 4h-3.5l-1-1h-5l-1 1H5v2h14z" /></svg>
              </button>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

export function FavoritesScreen() {
  const { allSongs, playSongs, playShuffled, toggleFavorite } = useLALusic();
  const [query, setQuery] = useState("");
  const favorites = useMemo(
    () =>
      allSongs
        .filter((song) => song.isFavorite)
        .filter((song) =>
          query.trim()
            ? `${song.title} ${song.artist}`.toLowerCase().includes(query.trim().toLowerCase())
            : true
        ),
    [allSongs, query]
  );

  return (
    <div>
      <h1 className="text-[32px] font-bold tracking-tight text-white">Favourites</h1>
      {allSongs.some((song) => song.isFavorite) ? (
        <>
          <input
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search favourites"
            className="mt-4 w-full rounded-2xl border border-white/5 bg-[#12121A] px-4 py-3 text-sm text-white outline-none placeholder:text-[#A1A1AA] focus:border-[var(--accent)]/60"
          />
          <div className="mt-3 flex gap-2">
            <button onClick={() => playSongs(favorites)} className="rounded-xl bg-[var(--accent)] px-3.5 py-2 text-[13px] font-semibold text-white">Play all</button>
            <button onClick={() => playShuffled(favorites)} className="rounded-xl bg-[#12121A] px-3.5 py-2 text-[13px] font-semibold text-white">Shuffle</button>
          </div>
        </>
      ) : null}

      {favorites.length === 0 ? (
        <div className="mt-6">
          <EmptyState
            title="No favourites yet"
            message="Tap the heart next to any track to keep it here. Favourites are saved locally and survive restarts."
          />
        </div>
      ) : (
        <div className="mt-2 space-y-0.5">
          {favorites.map((song) => (
            <SongRow
              key={song.id}
              title={song.title}
              subtitle={song.artist}
              artwork={song.artworkUrl}
              favorite
              onFavorite={() => toggleFavorite(song.id)}
              onPlay={() => playSongs(favorites, favorites.indexOf(song))}
            />
          ))}
        </div>
      )}
    </div>
  );
}

export function SettingsScreen() {
  const {
    settings,
    setAccent,
    setEqPreset,
    setBassBoost,
    setVirtualizer,
    setSleepTimer,
    clearHistory,
    resetSettings,
    history,
    songs,
  } = useLALusic();
  const { pick, busy, message, input } = useImport();

  return (
    <div>
      {input}
      <h1 className="text-[32px] font-bold tracking-tight text-white">Settings</h1>

      <Card title="Appearance">
        <p className="text-[13px] text-[#A1A1AA]">Accent colour</p>
        <div className="mt-2 flex flex-wrap gap-2">
          {ACCENTS.map((accent) => (
            <button
              key={accent.hex}
              onClick={() => setAccent(accent.hex)}
              aria-label={accent.name}
              className={`h-8 w-8 rounded-full border-2 ${settings.accent === accent.hex ? "border-white" : "border-transparent"}`}
              style={{ background: accent.hex }}
            />
          ))}
        </div>
      </Card>

      <Card title="Audio & equalizer">
        <div className="grid grid-cols-3 gap-2">
          {["Normal", "Rock", "Pop", "Classical", "Jazz", "Custom"].map((preset) => (
            <button
              key={preset}
              onClick={() => setEqPreset(preset)}
              className={`rounded-xl px-3 py-2 text-xs font-semibold ${
                settings.eqPreset === preset ? "bg-[var(--accent)]/18 text-[var(--accent)]" : "bg-white/5 text-white/75"
              }`}
            >
              {preset}
            </button>
          ))}
        </div>
        <label className="mt-4 block text-xs text-[#A1A1AA]">
          Bass boost — {Math.round(settings.bassBoost * 100)}%
          <input type="range" min={0} max={1} step={0.05} value={settings.bassBoost} onChange={(event) => setBassBoost(Number(event.target.value))} className="mt-1 w-full accent-[var(--accent)]" />
        </label>
        <label className="mt-3 block text-xs text-[#A1A1AA]">
          Virtualizer — {Math.round(settings.virtualizer * 100)}%
          <input type="range" min={0} max={1} step={0.05} value={settings.virtualizer} onChange={(event) => setVirtualizer(Number(event.target.value))} className="mt-1 w-full accent-[var(--accent)]" />
        </label>
      </Card>

      <Card title="Library">
        <button
          onClick={pick}
          disabled={busy}
          className="w-full rounded-xl bg-[var(--accent)] px-4 py-2.5 text-sm font-semibold text-white disabled:opacity-60"
        >
          {busy ? "Importing…" : "Scan / import music"}
        </button>
        {message ? <p className="mt-2 text-xs text-[#A1A1AA]">{message}</p> : null}
        <div className="mt-3 flex items-center justify-between text-[13px]">
          <span className="text-[#A1A1AA]">Tracks imported</span>
          <span className="font-semibold text-white">{songs.length}</span>
        </div>
        <div className="mt-2 flex items-center justify-between text-[13px]">
          <span className="text-[#A1A1AA]">Playback history entries</span>
          <span className="font-semibold text-white">{history.length}</span>
        </div>
        <button
          onClick={clearHistory}
          className="mt-4 w-full rounded-xl border border-white/10 px-4 py-2.5 text-sm text-white/80 hover:bg-white/5"
        >
          Clear playback history
        </button>
      </Card>

      <Card title="Sleep timer">
        <div className="grid grid-cols-4 gap-2">
          {[15, 30, 45, 60].map((minutes) => (
            <button
              key={minutes}
              onClick={() => setSleepTimer(settings.sleepTimerMinutes === minutes ? 0 : minutes)}
              className={`rounded-xl px-3 py-2 text-xs font-semibold ${
                settings.sleepTimerMinutes === minutes ? "bg-[var(--accent)]/18 text-[var(--accent)]" : "bg-white/5 text-white/75"
              }`}
            >
              {minutes}m
            </button>
          ))}
        </div>
      </Card>

      <Card title="About LALUSiC">
        <p className="text-[13px] font-semibold text-white">Version 1.0.0 • Offline-first music player</p>
        <p className="mt-1 text-[13px] text-[#A1A1AA]">
          This web build is the PWA prototype of the native Android application (Kotlin + Jetpack Compose + Media3),
          which lives in the <code className="text-white/80">/android</code> folder of this repository. Imported audio never
          leaves your device.
        </p>
        <p className="mt-2 text-[13px] text-[#A1A1AA]">
          The Online tab streams music from Audius through a same-origin proxy. Audio is never downloaded to persistent
          storage — only track metadata (title, artist, artwork URL) is kept locally.
        </p>
        <p className="mt-2 text-[12px] text-[#A1A1AA]/80">
          Online catalogue powered by{" "}
          <a href="https://audius.co" target="_blank" rel="noreferrer noopener" className="font-semibold text-[var(--accent)] hover:underline">
            Audius
          </a>
          . All tracks remain the property of the artists who shared them.
        </p>
        <button
          onClick={resetSettings}
          className="mt-4 w-full rounded-xl border border-white/10 px-4 py-2.5 text-sm text-white/80 hover:bg-white/5"
        >
          Reset preferences
        </button>
      </Card>
    </div>
  );
}

function Card({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <section className="mt-4 rounded-2xl bg-[#12121A] p-4">
      <h2 className="mb-3 text-[15px] font-bold text-white">{title}</h2>
      {children}
    </section>
  );
}
