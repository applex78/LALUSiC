"use client";

import { useEffect, useMemo, useRef, useState } from "react";
import { EQ_PRESETS } from "@/lib/lalusic/engine";
import { useLALusic } from "./store";
import { Artwork, Modal } from "./ui";

function formatTime(seconds: number) {
  if (!Number.isFinite(seconds) || seconds < 0) return "0:00";
  const total = Math.floor(seconds);
  const hours = Math.floor(total / 3600);
  const minutes = Math.floor((total % 3600) / 60);
  const secs = total % 60;
  if (hours > 0) {
    return `${hours}:${String(minutes).padStart(2, "0")}:${String(secs).padStart(2, "0")}`;
  }
  return `${minutes}:${String(secs).padStart(2, "0")}`;
}

export function MiniPlayer({ onExpand }: { onExpand: () => void }) {
  const { allSongs, currentSongId, isPlaying, togglePlay, next, previous, toggleFavorite, position, duration } = useLALusic();
  const song = allSongs.find((item) => item.id === currentSongId);
  if (!song) return null;

  return (
    <div className="mx-2 mb-2 overflow-hidden rounded-2xl border border-white/10 bg-[#191923]/95 shadow-[0_-10px_40px_-20px_rgba(0,0,0,0.9)] backdrop-blur">
      <div className="h-[2px] w-full bg-white/10">
        <div
          className="h-full bg-[var(--accent)]"
          style={{ width: `${duration ? Math.min(100, (position / duration) * 100) : 0}%` }}
        />
      </div>
      <div className="flex items-center gap-3 px-3 py-2">
        <button onClick={onExpand} className="flex min-w-0 flex-1 items-center gap-3 text-left">
          <Artwork url={song.artworkUrl} urls={song.artworkUrls} title={song.title} size={44} radius={12} />
          <span className="min-w-0">
            <span className="block truncate text-[14px] font-semibold text-white">{song.title}</span>
            <span className="block truncate text-[12px] text-[#A1A1AA]">{song.artist}</span>
          </span>
        </button>
        <button
          onClick={() => toggleFavorite(song.id)}
          className="rounded-full p-2 text-[#A1A1AA] hover:bg-white/10"
          aria-label="Favourite"
        >
          <svg viewBox="0 0 24 24" width="18" height="18" fill={song.isFavorite ? "var(--accent)" : "none"} stroke={song.isFavorite ? "var(--accent)" : "currentColor"} strokeWidth="1.8">
            <path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" />
          </svg>
        </button>
        <button onClick={previous} className="rounded-full p-2 text-white/80 hover:bg-white/10" aria-label="Previous">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M6 6h2v12H6zm12 0-9 6 9 6z" /></svg>
        </button>
        <button
          onClick={togglePlay}
          className="flex h-10 w-10 items-center justify-center rounded-full bg-[var(--accent)] text-white shadow-[0_8px_24px_-8px_var(--accent)]"
          aria-label={isPlaying ? "Pause" : "Play"}
        >
          {isPlaying ? (
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M7 5h4v14H7zm6 0h4v14h-4z" /></svg>
          ) : (
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M8 5v14l11-7z" /></svg>
          )}
        </button>
        <button onClick={next} className="rounded-full p-2 text-white/80 hover:bg-white/10" aria-label="Next">
          <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M16 6h2v12h-2zM6 6l9 6-9 6z" /></svg>
        </button>
      </div>
    </div>
  );
}

export function NowPlaying({ onClose }: { onClose: () => void }) {
  const {
    allSongs,
    currentSongId,
    isPlaying,
    togglePlay,
    next,
    previous,
    seek,
    position,
    duration,
    settings,
    setSpeed,
    setVolume,
    setShuffle,
    setRepeat,
    setEqPreset,
    setBassBoost,
    setVirtualizer,
    toggleFavorite,
    queue,
    queueIndex,
    removeFromQueue,
    moveInQueue,
    clearQueue,
    saveQueueAsPlaylist,
    sleepTimer,
    setSleepTimer,
    addToQueue,
    playNext,
  } = useLALusic();

  const song = allSongs.find((item) => item.id === currentSongId);
  const [expanded, setExpanded] = useState(false);
  const [showQueue, setShowQueue] = useState(false);
  const [showEq, setShowEq] = useState(false);
  const [showSpeed, setShowSpeed] = useState(false);
  const [showSleep, setShowSleep] = useState(false);
  const [dragging, setDragging] = useState<number | null>(null);
  const draggingRef = useRef<number | null>(null);
  const barRef = useRef<HTMLDivElement>(null);

  const effectiveDuration = duration || song?.duration || 0;
  const progress = effectiveDuration ? Math.min(1, (dragging ?? position) / effectiveDuration) : 0;

  const seekFromEvent = (clientX: number) => {
    if (!barRef.current) return;
    const rect = barRef.current.getBoundingClientRect();
    const ratio = Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
    const target = ratio * effectiveDuration;
    draggingRef.current = target;
    setDragging(target);
  };

  const queueSongs = useMemo(
    () => queue.map((id) => allSongs.find((item) => item.id === id)).filter(Boolean) as typeof allSongs,
    [queue, allSongs]
  );

  if (!song) {
    return (
      <div className="fixed inset-0 z-40 flex items-center justify-center bg-[#09090D]">
        <p className="text-sm text-[#A1A1AA]">Nothing is playing yet.</p>
        <button onClick={onClose} className="absolute right-5 top-5 rounded-full p-2 text-[#A1A1AA]">
          Close
        </button>
      </div>
    );
  }

  return (
    <div className="fixed inset-0 z-40 overflow-y-auto bg-gradient-to-b from-[var(--accent)]/25 via-[#09090D] to-[#09090D]">
      <div className="mx-auto flex min-h-full w-full max-w-2xl flex-col px-5 pb-10">
        <div className="flex items-center justify-between py-4">
          <button onClick={onClose} className="rounded-full p-2 text-white/80 hover:bg-white/10" aria-label="Minimise">
            <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M12 15.4 5.6 9 7 7.6l5 5 5-5L18.4 9z" /></svg>
          </button>
          <div className="text-center">
            <p className="text-[10px] font-semibold uppercase tracking-[0.2em] text-[var(--accent)]">Now playing</p>
            <p className="max-w-[220px] truncate text-[13px] text-[#A1A1AA]">{song.album}</p>
          </div>
          <button onClick={() => setShowQueue(true)} className="rounded-full p-2 text-white/80 hover:bg-white/10" aria-label="Queue">
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M3 6h12v2H3zm0 5h12v2H3zm0 5h8v2H3zm15-9v10.2a3 3 0 1 0 2 2.8V7h3V5z" /></svg>
          </button>
        </div>

        <button
          onClick={() => setExpanded((value) => !value)}
          className={`mx-auto my-4 block transition-all ${expanded ? "w-full" : "w-[min(78vw,320px)]"}`}
        >
          <Artwork url={song.artworkUrl} urls={song.artworkUrls} title={song.title} size={320} radius={28} glow className="aspect-square w-full" />
        </button>

        <div className="mt-4">
          <h1 className="truncate text-[26px] font-bold tracking-tight text-white">{song.title}</h1>
          <p className="truncate text-[15px] text-[#A1A1AA]">{song.artist}</p>
          <p className="truncate text-[13px] text-[#A1A1AA]/80">{song.album}</p>
        </div>

        <div
          ref={barRef}
          onClick={(event) => {
            seekFromEvent(event.clientX);
            const target = draggingRef.current;
            if (target !== null) {
              seek(target);
              draggingRef.current = null;
              setDragging(null);
            }
          }}
          onMouseDown={(event) => {
            seekFromEvent(event.clientX);
            const move = (moveEvent: MouseEvent) => seekFromEvent(moveEvent.clientX);
            const up = () => {
              window.removeEventListener("mousemove", move);
              window.removeEventListener("mouseup", up);
              const target = draggingRef.current;
              if (target !== null) seek(target);
              draggingRef.current = null;
              setDragging(null);
            };
            window.addEventListener("mousemove", move);
            window.addEventListener("mouseup", up);
          }}
          className="relative mt-6 h-6 cursor-pointer"
        >
          <div className="absolute top-1/2 h-1 w-full -translate-y-1/2 rounded-full bg-white/12" />
          <div
            className="absolute top-1/2 h-1 -translate-y-1/2 rounded-full bg-[var(--accent)]"
            style={{ width: `${progress * 100}%` }}
          />
          <div
            className="absolute top-1/2 h-3 w-3 -translate-x-1/2 -translate-y-1/2 rounded-full bg-white shadow"
            style={{ left: `${progress * 100}%` }}
          />
        </div>
        <div className="flex justify-between text-[11px] text-[#A1A1AA]">
          <span>{formatTime(dragging ?? position)}</span>
          <span>{formatTime(effectiveDuration)}</span>
        </div>

        <div className="mt-6 flex items-center justify-between">
          <button
            onClick={() => setShuffle(!settings.shuffle)}
            className={`rounded-full p-2 ${settings.shuffle ? "text-[var(--accent)]" : "text-[#A1A1AA]"}`}
            aria-label="Shuffle"
          >
            <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M17 3l4 4-4 4V8h-2.2l-2.3 3.1-1.2-1.6L13.9 6H17zM3 6h4.2l2.1 2.8-1.3 1.7L5.6 8H3zm14 10v3h-3.1l-2.3-3.1 1.2-1.6L15.4 16H17zM3 16h2.6l6.6-8.7 1.2 1.7L8 16H3zm13.4-1.4L17.5 16H21v2h-4.6z" /></svg>
          </button>
          <button onClick={previous} className="rounded-full p-2 text-white hover:bg-white/10" aria-label="Previous">
            <svg viewBox="0 0 24 24" width="30" height="30" fill="currentColor"><path d="M6 6h2.5v12H6zm12.5 0-9 6 9 6z" /></svg>
          </button>
          <button
            onClick={togglePlay}
            className="flex h-[68px] w-[68px] items-center justify-center rounded-full bg-gradient-to-br from-[var(--accent)] to-[#7C3AED] text-white shadow-[0_18px_40px_-14px_var(--accent)]"
            aria-label={isPlaying ? "Pause" : "Play"}
          >
            {isPlaying ? (
              <svg viewBox="0 0 24 24" width="30" height="30" fill="currentColor"><path d="M7 5h4v14H7zm6 0h4v14h-4z" /></svg>
            ) : (
              <svg viewBox="0 0 24 24" width="30" height="30" fill="currentColor"><path d="M8 5v14l11-7z" /></svg>
            )}
          </button>
          <button onClick={next} className="rounded-full p-2 text-white hover:bg-white/10" aria-label="Next">
            <svg viewBox="0 0 24 24" width="30" height="30" fill="currentColor"><path d="M15.5 6H18v12h-2.5zm-9 0 9 6-9 6z" /></svg>
          </button>
          <button
            onClick={() => setRepeat(settings.repeat === "off" ? "all" : settings.repeat === "all" ? "one" : "off")}
            className={`relative rounded-full p-2 ${settings.repeat === "off" ? "text-[#A1A1AA]" : "text-[var(--accent)]"}`}
            aria-label="Repeat"
          >
            <svg viewBox="0 0 24 24" width="22" height="22" fill="currentColor"><path d="M7 7h10v3l4-4-4-4v3H5v6h2zm10 10H7v-3l-4 4 4 4v-3h12v-6h-2z" /></svg>
            {settings.repeat === "one" ? (
              <span className="absolute inset-0 flex items-center justify-center text-[11px] font-bold text-[var(--accent)]">1</span>
            ) : null}
          </button>
        </div>

        <div className="mt-8 grid grid-cols-6 gap-2">
          <IconAction label="Fav" onClick={() => toggleFavorite(song.id)} active={song.isFavorite}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill={song.isFavorite ? "var(--accent)" : "none"} stroke={song.isFavorite ? "var(--accent)" : "currentColor"} strokeWidth="1.8"><path d="M12 20s-7-4.35-9.33-8.2C.9 9.2 2.4 5.5 6 5.5c2 0 3.2 1.1 4 2.4.8-1.3 2-2.4 4-2.4 3.6 0 5.1 3.7 3.33 6.3C19 15.65 12 20 12 20Z" /></svg>
          </IconAction>
          <IconAction label="Queue" onClick={() => setShowQueue(true)}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M3 6h12v2H3zm0 5h12v2H3zm0 5h8v2H3z" /></svg>
          </IconAction>
          <IconAction label="Speed" onClick={() => setShowSpeed(true)}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M12 4a8 8 0 1 0 8 8h-2a6 6 0 1 1-6-6z" /><path d="M11 8h2v5l4 2-1 1.7-5-2.7z" /></svg>
          </IconAction>
          <IconAction label="Timer" onClick={() => setShowSleep(true)} active={sleepTimer > 0}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M15 1H9v2h6zM11 14h2V8h-2zm8.4-3.6-1.4 1.4A7 7 0 1 1 12.6 6.6L11.2 5.2A9 9 0 1 0 19.4 10.4Z" /></svg>
          </IconAction>
          <IconAction label="EQ" onClick={() => setShowEq(true)}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M10 3h2v18h-2zm4 6h2v12h-2zM6 11h2v8H6z" /></svg>
          </IconAction>
          <IconAction label="Volume" onClick={() => setShowSpeed(true)}>
            <svg viewBox="0 0 24 24" width="20" height="20" fill="currentColor"><path d="M4 9v6h4l5 5V4L8 9zm12.5 3a4.5 4.5 0 0 0-2.5-4v8a4.5 4.5 0 0 0 2.5-4z" /></svg>
          </IconAction>
        </div>

        <div className="mt-6">
          <div className="flex items-center gap-3">
            <svg viewBox="0 0 24 24" width="16" height="16" fill="#A1A1AA"><path d="M4 9v6h4l5 5V4L8 9z" /></svg>
            <input
              type="range"
              min={0}
              max={1}
              step={0.01}
              value={settings.volume}
              onChange={(event) => setVolume(Number(event.target.value))}
              className="w-full accent-[var(--accent)]"
            />
          </div>
        </div>
      </div>

      <Modal open={showQueue} onClose={() => setShowQueue(false)} title={`Queue · ${queueSongs.length} tracks`}>
        <div className="mb-3 flex gap-2">
          <button
            onClick={() => saveQueueAsPlaylist(`Queue ${new Date().toLocaleDateString()}`)}
            className="rounded-xl border border-white/10 px-3 py-2 text-xs font-semibold text-white/80 hover:bg-white/5"
          >
            Save as playlist
          </button>
          <button
            onClick={clearQueue}
            className="rounded-xl border border-white/10 px-3 py-2 text-xs font-semibold text-white/80 hover:bg-white/5"
          >
            Clear queue
          </button>
        </div>
        <div className="space-y-1">
          {queueSongs.map((item, index) => (
            <div key={item.id} className="flex items-center gap-3 rounded-xl px-2 py-2 hover:bg-white/5">
              <span className="w-5 text-center text-xs text-[#A1A1AA]">{index + 1}</span>
              <Artwork url={item.artworkUrl} urls={item.artworkUrls} title={item.title} size={38} radius={10} />
              <span className="min-w-0 flex-1">
                <span className={`block truncate text-[13px] ${index === queueIndex ? "text-[var(--accent)]" : "text-white"}`}>
                  {item.title}
                </span>
                <span className="block truncate text-[11px] text-[#A1A1AA]">{item.artist}</span>
              </span>
              <button
                onClick={() => moveInQueue(index, Math.max(0, index - 1))}
                className="rounded-full p-1.5 text-[#A1A1AA] hover:bg-white/10"
                aria-label="Move up"
              >
                <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor"><path d="M12 8l-6 6h12z" /></svg>
              </button>
              <button
                onClick={() => removeFromQueue(index)}
                className="rounded-full p-1.5 text-[#A1A1AA] hover:bg-white/10"
                aria-label="Remove"
              >
                <svg viewBox="0 0 24 24" width="14" height="14" fill="currentColor"><path d="M18.3 5.7 12 12l6.3 6.3-1.4 1.4L10.6 13.4 5.7 18.3 4.3 16.9 10.6 10.6 4.3 4.3 5.7 2.9 12 9.2l4.9-4.9z" /></svg>
              </button>
            </div>
          ))}
          {queueSongs.length === 0 ? <p className="py-6 text-center text-sm text-[#A1A1AA]">Queue is empty.</p> : null}
        </div>
      </Modal>

      <Modal open={showSpeed} onClose={() => setShowSpeed(false)} title="Playback speed & volume">
        <div className="space-y-2">
          {[0.5, 0.75, 1, 1.25, 1.5, 1.75, 2].map((speed) => (
            <button
              key={speed}
              onClick={() => setSpeed(speed)}
              className={`w-full rounded-xl px-4 py-2 text-left text-sm ${
                settings.speed === speed ? "bg-[var(--accent)]/15 text-[var(--accent)]" : "text-white/80 hover:bg-white/5"
              }`}
            >
              {speed}x
            </button>
          ))}
        </div>
        <div className="mt-5 flex items-center gap-3">
          <span className="text-xs text-[#A1A1AA]">Volume</span>
          <input
            type="range"
            min={0}
            max={1}
            step={0.01}
            value={settings.volume}
            onChange={(event) => setVolume(Number(event.target.value))}
            className="w-full accent-[var(--accent)]"
          />
          <span className="w-10 text-right text-xs text-[#A1A1AA]">{Math.round(settings.volume * 100)}%</span>
        </div>
      </Modal>

      <Modal open={showSleep} onClose={() => setShowSleep(false)} title="Sleep timer">
        <div className="space-y-2">
          {[15, 30, 45, 60].map((minutes) => (
            <button
              key={minutes}
              onClick={() => setSleepTimer(minutes)}
              className={`w-full rounded-xl px-4 py-2 text-left text-sm ${
                sleepTimer === minutes ? "bg-[var(--accent)]/15 text-[var(--accent)]" : "text-white/80 hover:bg-white/5"
              }`}
            >
              {minutes} minutes
            </button>
          ))}
          <button
            onClick={() => setSleepTimer(0)}
            className="w-full rounded-xl px-4 py-2 text-left text-sm text-white/80 hover:bg-white/5"
          >
            Turn off timer
          </button>
        </div>
      </Modal>

      <Modal open={showEq} onClose={() => setShowEq(false)} title="Equalizer & audio effects">
        <div className="grid grid-cols-3 gap-2">
          {Object.keys(EQ_PRESETS).map((preset) => (
            <button
              key={preset}
              onClick={() => setEqPreset(preset)}
              className={`rounded-xl px-3 py-2 text-xs font-semibold ${
                settings.eqPreset === preset ? "bg-[var(--accent)]/15 text-[var(--accent)]" : "bg-white/5 text-white/80 hover:bg-white/10"
              }`}
            >
              {preset}
            </button>
          ))}
        </div>
        <label className="mt-5 block text-xs text-[#A1A1AA]">
          Bass boost — {Math.round(settings.bassBoost * 100)}%
          <input
            type="range"
            min={0}
            max={1}
            step={0.05}
            value={settings.bassBoost}
            onChange={(event) => setBassBoost(Number(event.target.value))}
            className="mt-2 w-full accent-[var(--accent)]"
          />
        </label>
        <label className="mt-3 block text-xs text-[#A1A1AA]">
          Virtualizer — {Math.round(settings.virtualizer * 100)}%
          <input
            type="range"
            min={0}
            max={1}
            step={0.05}
            value={settings.virtualizer}
            onChange={(event) => setVirtualizer(Number(event.target.value))}
            className="w-full accent-[var(--accent)]"
          />
        </label>
      </Modal>
    </div>
  );
}

function IconAction({
  children,
  label,
  onClick,
  active,
}: {
  children: React.ReactNode;
  label: string;
  onClick: () => void;
  active?: boolean;
}) {
  return (
    <button onClick={onClick} className="flex flex-col items-center gap-1 rounded-xl py-2 text-[#A1A1AA] hover:bg-white/5">
      {children}
      <span className={`text-[10px] ${active ? "text-[var(--accent)]" : ""}`}>{label}</span>
    </button>
  );
}
