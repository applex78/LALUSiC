"use client";

import { useEffect, useState } from "react";
import { LALusicProvider, useLALusic } from "./store";
import { MiniPlayer, NowPlaying } from "./player";
import {
  FavoritesScreen,
  HomeScreen,
  LibraryScreen,
  OnlineScreen,
  PlaylistDetailScreen,
  PlaylistsScreen,
  SettingsScreen,
} from "./screens";

type Tab = "home" | "library" | "online" | "playlists" | "favorites" | "settings";

const TABS: Array<{ key: Tab; label: string; icon: React.ReactNode }> = [
  {
    key: "home",
    label: "Home",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M12 3 2 12h3v9h6v-6h2v6h6v-9h3z" />
      </svg>
    ),
  },
  {
    key: "library",
    label: "Library",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M4 4h3v16H4zm5 0h3v16H9zm6.2.3 3 .8-4 15.4-3-.8z" />
      </svg>
    ),
  },
  {
    key: "online",
    label: "Online",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M12 2a10 10 0 1 0 0 20 10 10 0 0 0 0-20zm0 2c1.9 0 3.6.7 5 1.8-1.4.9-3 1.4-5 1.4s-3.6-.5-5-1.4A8 8 0 0 1 12 4zm-7 8c0-1.3.3-2.5.9-3.6 1.9 1.1 4.2 1.7 6.1 1.7s4.2-.6 6.1-1.7c.6 1.1.9 2.3.9 3.6a8 8 0 0 1-4.1 6.9c-.7-1.3-1-2.7-1-4.2 0-1.1.2-2.2.5-3.2-1.4.5-2.9.8-4.4.8s-3-.3-4.4-.8c.3 1 .5 2.1.5 3.2 0 1.5-.3 2.9-1 4.2A8 8 0 0 1 5 12zm7 8a8 8 0 0 1-3.5-.8c.7-1 1.1-2.2 1.1-3.6 0-1-.2-2-.5-2.9-.4.1-.9.1-1.3.1a8 8 0 0 0 0 1.6c0 1.9-.5 3.7-1.4 5.2A8 8 0 0 1 12 20z" />
      </svg>
    ),
  },
  {
    key: "playlists",
    label: "Playlists",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M3 6h12v2H3zm0 5h12v2H3zm0 5h8v2H3zm13.5-9L21 8.2V4l-1.5.6z" />
      </svg>
    ),
  },
  {
    key: "favorites",
    label: "Favourites",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" />
      </svg>
    ),
  },
  {
    key: "settings",
    label: "Settings",
    icon: (
      <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor">
        <path d="M19.4 13a7.8 7.8 0 0 0 0-2l2.1-1.6-2-3.4-2.5 1a7.6 7.6 0 0 0-1.7-1L15 3H9l-.3 2.6a7.6 7.6 0 0 0-1.7 1l-2.5-1-2 3.4L4.6 11a7.8 7.8 0 0 0 0 2l-2.1 1.6 2 3.4 2.5-1a7.6 7.6 0 0 0 1.7 1L9 21h6l.3-2.6a7.6 7.6 0 0 0 1.7-1l2.5 1 2-3.4zM12 15.5A3.5 3.5 0 1 1 12 8a3.5 3.5 0 0 1 0 7.5Z" />
      </svg>
    ),
  },
];

function Shell() {
  const { settings, ready, songs, playbackError, clearPlaybackError } = useLALusic();
  const [tab, setTab] = useState<Tab>("home");
  const [playlistId, setPlaylistId] = useState<string | null>(null);
  const [playerOpen, setPlayerOpen] = useState(false);
  const [showSplash, setShowSplash] = useState(true);

  useEffect(() => {
    const timer = window.setTimeout(() => setShowSplash(false), 1200);
    return () => window.clearTimeout(timer);
  }, []);

  const style = { "--accent": settings.accent } as React.CSSProperties;

  return (
    <div style={style} className="min-h-screen bg-[#09090D] text-white">
      {showSplash ? <Splash /> : null}

      <div className="mx-auto flex w-full max-w-6xl gap-6 px-4 pb-32 pt-5 sm:px-6">
        <aside className="hidden w-[168px] shrink-0 flex-col gap-1 pt-4 md:flex">
          {TABS.map((item) => (
            <button
              key={item.key}
              onClick={() => {
                setTab(item.key);
                setPlaylistId(null);
              }}
              className={`flex items-center gap-3 rounded-2xl px-3.5 py-2.5 text-[14px] font-semibold transition ${
                tab === item.key && !playlistId
                  ? "bg-[var(--accent)]/15 text-[var(--accent)]"
                  : "text-[#A1A1AA] hover:bg-white/5"
              }`}
            >
              {item.icon}
              {item.label}
            </button>
          ))}
          <div className="mt-auto rounded-2xl bg-[#12121A] p-3 text-[11px] leading-relaxed text-[#A1A1AA]">
            <p className="font-semibold text-white/80">LALUSiC</p>
            <p className="mt-1">Web PWA prototype of the native Android app (Kotlin + Compose + Media3).</p>
            <p className="mt-1">Offline-first • no account • no uploads.</p>
            <p className="mt-1">
              Online catalogue powered by{" "}
              <a href="https://audius.co" target="_blank" rel="noreferrer noopener" className="font-semibold text-[var(--accent)] hover:underline">
                Audius
              </a>
              .
            </p>
          </div>
        </aside>

        <main className="min-w-0 flex-1">
          {playbackError ? (
            <div className="mb-3 flex items-start gap-3 rounded-2xl border border-red-500/30 bg-red-500/10 px-4 py-3 text-[13px] text-red-100">
              <span className="flex-1">{playbackError}</span>
              <button
                onClick={clearPlaybackError}
                className="rounded-full p-1 text-red-200/80 hover:bg-white/10"
                aria-label="Dismiss"
              >
                <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor">
                  <path d="M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 5.7 18.3 4.3 16.9 10.6 10.6 4.3 4.3 5.7 2.9 12 9.2l4.9-4.9z" />
                </svg>
              </button>
            </div>
          ) : null}
          {playlistId ? (
            <PlaylistDetailScreen playlistId={playlistId} onBack={() => setPlaylistId(null)} />
          ) : tab === "home" ? (
            <HomeScreen
              onOpenLibrary={() => setTab("library")}
              onOpenPlaylist={(id) => setPlaylistId(id)}
              onOpenFavorites={() => setTab("favorites")}
            />
          ) : tab === "library" ? (
            <LibraryScreen />
          ) : tab === "online" ? (
            <OnlineScreen />
          ) : tab === "playlists" ? (
            <PlaylistsScreen onOpen={(id) => setPlaylistId(id)} />
          ) : tab === "favorites" ? (
            <FavoritesScreen />
          ) : (
            <SettingsScreen />
          )}
        </main>
      </div>

      <div className="fixed inset-x-0 bottom-0 z-30">
        <div className="mx-auto w-full max-w-6xl px-2 sm:px-4">
          <MiniPlayer onExpand={() => setPlayerOpen(true)} />
        </div>
        <nav className="border-t border-white/5 bg-[#12121A]/95 backdrop-blur md:hidden">
          <div className="flex items-stretch justify-around px-2 py-1.5">
            {TABS.map((item) => (
              <button
                key={item.key}
                onClick={() => {
                  setTab(item.key);
                  setPlaylistId(null);
                }}
                className={`flex flex-1 flex-col items-center gap-0.5 rounded-xl py-1.5 text-[10px] font-semibold ${
                  tab === item.key && !playlistId ? "text-[var(--accent)]" : "text-[#A1A1AA]"
                }`}
              >
                {item.icon}
                {item.label}
              </button>
            ))}
          </div>
        </nav>
      </div>

      {playerOpen ? <NowPlaying onClose={() => setPlayerOpen(false)} /> : null}

      {!ready ? (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#09090D]">
          <div className="h-8 w-8 animate-spin rounded-full border-2 border-[var(--accent)] border-t-transparent" />
        </div>
      ) : null}

      {ready && songs.length === 0 && !showSplash ? null : null}
    </div>
  );
}

function Splash() {
  return (
    <div className="fixed inset-0 z-50 flex flex-col items-center justify-center bg-[#09090D]">
      <div className="flex h-24 w-24 items-center justify-center rounded-[26px] bg-gradient-to-br from-[var(--accent)] to-[#7C3AED] shadow-[0_20px_60px_-20px_var(--accent)]">
        <svg viewBox="0 0 24 24" width="46" height="46" fill="white">
          <path d="M12 3v10.55A4 4 0 1 0 14 17V7h4V3h-6Z" />
        </svg>
      </div>
      <h1 className="mt-5 text-[30px] font-bold tracking-tight text-white">LALUSiC</h1>
      <p className="mt-1 text-[11px] font-semibold uppercase tracking-[0.2em] text-[var(--accent)]">
        Your music. Your control. Anytime. Anywhere.
      </p>
    </div>
  );
}

export default function LALusicApp() {
  return (
    <LALusicProvider>
      <Shell />
    </LALusicProvider>
  );
}
