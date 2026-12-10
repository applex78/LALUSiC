export type SongSource = "local" | "audius";

export type Song = {
  id: string;
  title: string;
  artist: string;
  album: string;
  duration: number;
  fileName: string;
  mimeType: string;
  sizeBytes: number;
  artwork?: Blob;
  artworkUrl?: string;
  artworkUrls?: string[];
  dateAdded: number;
  playCount: number;
  lastPlayedAt?: number;
  isFavorite: boolean;
  source?: SongSource;
  audiusId?: string;
  streamUrl?: string;
  permalink?: string;
  artistHandle?: string;
  genre?: string;
  mood?: string;
  onlinePlayCount?: number;
};

export type Playlist = {
  id: string;
  name: string;
  artworkSongId?: string;
  createdAt: number;
  updatedAt: number;
  isFavorite: boolean;
  songIds: string[];
};

export type HistoryEntry = {
  id: string;
  songId: string;
  playedAt: number;
};

export type RepeatMode = "off" | "all" | "one";

export type Settings = {
  accent: string;
  speed: number;
  volume: number;
  eqPreset: string;
  bassBoost: number;
  virtualizer: number;
  shuffle: boolean;
  repeat: RepeatMode;
  sleepTimerMinutes: number;
  excludedFolders: string[];
};

export const DEFAULT_SETTINGS: Settings = {
  accent: "#A855F7",
  speed: 1,
  volume: 1,
  eqPreset: "Normal",
  bassBoost: 0,
  virtualizer: 0,
  shuffle: false,
  repeat: "off",
  sleepTimerMinutes: 0,
  excludedFolders: [],
};
