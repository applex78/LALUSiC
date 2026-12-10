import type { Song } from "./types";

export type AudiusTrack = {
  id: string;
  title: string;
  artist: string;
  artistHandle?: string;
  artistProfileUrl?: string;
  artworkUrl?: string;
  artworkUrls?: string[];
  duration: number;
  genre?: string;
  mood?: string;
  playCount: number;
  streamUrl: string;
  permalink?: string;
  trackUrl?: string;
};

export type RawAudiusTrack = {
  id?: string;
  title?: string;
  duration?: number;
  play_count?: number;
  genre?: string;
  mood?: string;
  is_streamable?: boolean;
  is_available?: boolean;
  permalink?: string;
  artwork?: Record<string, unknown> | null;
  user?: {
    name?: string;
    handle?: string;
    profile_picture?: Record<string, unknown> | null;
  } | null;
};

export const AUDIUS_APP_NAME = "lalusic";
export const AUDIUS_API = "https://api.audius.co";

export function audiusStreamPath(trackId: string) {
  return `/api/audius/stream/${encodeURIComponent(trackId)}`;
}

function pickArtwork(artwork: Record<string, unknown> | null | undefined) {
  if (!artwork) return undefined;
  const candidates = [artwork["480x480"], artwork["1000x1000"], artwork["150x150"]];
  return candidates.find((value): value is string => typeof value === "string" && value.length > 0);
}

function artworkCandidates(artwork: Record<string, unknown> | null | undefined) {
  const primary = pickArtwork(artwork);
  if (!primary) return undefined;
  const urls = [primary];
  try {
    const parsed = new URL(primary);
    const mirrors = Array.isArray(artwork?.mirrors) ? artwork?.mirrors : [];
    mirrors.forEach((mirror) => {
      if (typeof mirror !== "string" || !mirror) return;
      try {
        const mirrorUrl = new URL(parsed.pathname + parsed.search, mirror);
        if (!urls.includes(mirrorUrl.toString())) urls.push(mirrorUrl.toString());
      } catch {
        return;
      }
    });
  } catch {
    return [primary];
  }
  return urls;
}

export function normalizeAudiusTrack(raw: RawAudiusTrack): AudiusTrack | null {
  if (!raw?.id || raw.is_streamable === false || raw.is_available === false) return null;
  const title = raw.title?.trim() || "Untitled track";
  const artist = raw.user?.name?.trim() || "Unknown artist";
  const handle = raw.user?.handle?.trim();
  return {
    id: raw.id,
    title,
    artist,
    artistHandle: handle,
    artistProfileUrl: handle ? `https://audius.co/${handle}` : undefined,
    artworkUrl: artworkCandidates(raw.artwork)?.[0],
    artworkUrls: artworkCandidates(raw.artwork),
    duration: Number.isFinite(raw.duration) ? Number(raw.duration) : 0,
    genre: raw.genre?.trim() || undefined,
    mood: raw.mood?.trim() || undefined,
    playCount: Number.isFinite(raw.play_count) ? Number(raw.play_count) : 0,
    streamUrl: audiusStreamPath(raw.id),
    permalink: raw.permalink,
    trackUrl: raw.permalink ? `https://audius.co${raw.permalink}` : undefined,
  };
}

export function audiusSongId(trackId: string) {
  return `audius:${trackId}`;
}

export function trackToSong(track: AudiusTrack, isFavorite = false): Song {
  return {
    id: audiusSongId(track.id),
    title: track.title,
    artist: track.artist,
    album: track.genre ? `Audius • ${track.genre}` : "Audius",
    duration: track.duration,
    fileName: `${track.title}.mp3`,
    mimeType: "audio/mpeg",
    sizeBytes: 0,
    artworkUrl: track.artworkUrl,
    artworkUrls: track.artworkUrls,
    dateAdded: Date.now(),
    playCount: 0,
    isFavorite,
    source: "audius",
    audiusId: track.id,
    streamUrl: track.streamUrl,
    permalink: track.trackUrl,
    artistHandle: track.artistHandle,
    genre: track.genre,
    mood: track.mood,
    onlinePlayCount: track.playCount,
  };
}

export type AudiusSearchResponse = {
  tracks: AudiusTrack[];
  query: string;
};

async function readError(response: Response, fallback: string) {
  const body = await response.json().catch(() => null);
  return typeof body?.error === "string" ? body.error : fallback;
}

export async function searchAudius(query: string, limit = 20): Promise<AudiusSearchResponse> {
  let response: Response;
  try {
    response = await fetch(`/api/audius/search?query=${encodeURIComponent(query)}&limit=${limit}`, {
      headers: { accept: "application/json" },
    });
  } catch {
    throw new Error("You appear to be offline. Reconnect to search the Audius catalogue.");
  }
  if (!response.ok) {
    throw new Error(await readError(response, "Online search is unavailable right now."));
  }
  return (await response.json()) as AudiusSearchResponse;
}

export async function fetchTrendingAudius(limit = 20): Promise<AudiusSearchResponse> {
  let response: Response;
  try {
    response = await fetch(`/api/audius/trending?limit=${limit}`, {
      headers: { accept: "application/json" },
    });
  } catch {
    throw new Error("You appear to be offline. Reconnect to browse the Audius catalogue.");
  }
  if (!response.ok) {
    throw new Error(await readError(response, "The online catalogue is unavailable right now."));
  }
  return (await response.json()) as AudiusSearchResponse;
}
