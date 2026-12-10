export const EQ_PRESETS: Record<string, number[]> = {
  Normal: [0, 0, 0, 0, 0],
  Rock: [6, 4, -3, -4, 6],
  Pop: [-2, 5, 6, 4, -1],
  Classical: [5, 4, 0, -3, -4],
  Jazz: [4, 3, 0, 3, 5],
  Custom: [0, 0, 0, 0, 0],
};

const BAND_FREQUENCIES = [100, 400, 1000, 3000, 8000];

export type EngineEvents = {
  onTime?: (time: number) => void;
  onEnded?: () => void;
  onError?: (message: string) => void;
  onLoaded?: (duration: number) => void;
};

export class AudioEngine {
  private audio: HTMLAudioElement;
  private ctx: AudioContext | null = null;
  private source: MediaElementAudioSourceNode | null = null;
  private bass: BiquadFilterNode | null = null;
  private bands: BiquadFilterNode[] = [];
  private presence: BiquadFilterNode | null = null;
  private gain: GainNode | null = null;
  private events: EngineEvents = {};
  private raf: number | null = null;
  private destroyed = false;
  private pendingSrc = "";

  constructor(events: EngineEvents = {}) {
    this.events = events;
    this.audio = new Audio();
    this.audio.preload = "metadata";
    this.audio.crossOrigin = "anonymous";

    this.audio.addEventListener("ended", () => this.events.onEnded?.());
    this.audio.addEventListener("error", () => {
      if (this.destroyed) return;
      // A load that was replaced by a newer source also fires `error`; ignore those.
      if (this.pendingSrc && this.audio.currentSrc !== this.pendingSrc) return;
      const code = this.audio.error?.code;
      const message =
        code === MediaError.MEDIA_ERR_NETWORK
          ? "This track could not be streamed. Check your connection and try again."
          : code === MediaError.MEDIA_ERR_DECODE
            ? "This track could not be decoded."
            : "This track could not be played.";
      this.events.onError?.(message);
    });
    this.audio.addEventListener("loadedmetadata", () => {
      if (Number.isFinite(this.audio.duration)) this.events.onLoaded?.(this.audio.duration);
    });
  }

  private ensureGraph() {
    if (this.ctx) return;
    const Ctor =
      window.AudioContext ??
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!Ctor) return;
    this.ctx = new Ctor();
    this.source = this.ctx.createMediaElementSource(this.audio);
    this.bass = this.ctx.createBiquadFilter();
    this.bass.type = "lowshelf";
    this.bass.frequency.value = 120;

    this.bands = BAND_FREQUENCIES.map((frequency, index) => {
      const filter = this.ctx!.createBiquadFilter();
      filter.type = index === 0 ? "lowshelf" : index === BAND_FREQUENCIES.length - 1 ? "highshelf" : "peaking";
      filter.frequency.value = frequency;
      filter.Q.value = 1;
      return filter;
    });

    this.presence = this.ctx.createBiquadFilter();
    this.presence.type = "peaking";
    this.presence.frequency.value = 2500;
    this.presence.Q.value = 0.8;

    this.gain = this.ctx.createGain();
    this.gain.gain.value = this.audio.volume;

    let node: AudioNode = this.source;
    node.connect(this.bass);
    node = this.bass;
    this.bands.forEach((band) => {
      node.connect(band);
      node = band;
    });
    node.connect(this.presence);
    node = this.presence;
    node.connect(this.gain);
    this.gain.connect(this.ctx.destination);
  }

  async resumeContext() {
    this.ensureGraph();
    if (this.ctx && this.ctx.state === "suspended") {
      await this.ctx.resume();
    }
  }

  async load(url: string, startAt = 0) {
    this.ensureGraph();
    const next = new URL(url, window.location.href).toString();
    if (this.audio.src !== next) {
      this.pendingSrc = next;
      this.audio.src = next;
      this.audio.load();
    }
    if (startAt > 0) {
      this.audio.currentTime = startAt;
    }
  }

  async play() {
    await this.resumeContext();
    try {
      await this.audio.play();
      this.startTicker();
    } catch {
      this.events.onError?.("Playback was blocked. Tap play again to continue.");
    }
  }

  pause() {
    this.audio.pause();
    this.stopTicker();
  }

  seek(time: number) {
    if (Number.isFinite(this.audio.duration)) {
      this.audio.currentTime = Math.max(0, Math.min(time, this.audio.duration));
    }
  }

  setSpeed(speed: number) {
    this.audio.playbackRate = speed;
  }

  setVolume(volume: number) {
    this.audio.volume = volume;
    if (this.gain) this.gain.gain.value = 1;
  }

  setEqPreset(preset: string, customBands?: number[]) {
    if (!this.ctx) return;
    const levels =
      preset === "Custom" && customBands ? customBands : EQ_PRESETS[preset] ?? EQ_PRESETS.Normal;
    this.bands.forEach((band, index) => {
      const value = (levels[index] ?? 0) / 10;
      band.gain.setTargetAtTime(value, this.ctx!.currentTime, 0.02);
    });
  }

  setBassBoost(amount: number) {
    if (!this.bass || !this.ctx) return;
    this.bass.gain.setTargetAtTime(amount * 12, this.ctx.currentTime, 0.02);
  }

  setVirtualizer(amount: number) {
    if (!this.presence || !this.ctx) return;
    this.presence.gain.setTargetAtTime(amount * 6, this.ctx.currentTime, 0.02);
  }

  get currentTime() {
    return this.audio.currentTime;
  }

  get duration() {
    return Number.isFinite(this.audio.duration) ? this.audio.duration : 0;
  }

  get paused() {
    return this.audio.paused;
  }

  get element() {
    return this.audio;
  }

  destroy() {
    this.destroyed = true;
    this.stopTicker();
    this.audio.pause();
    this.audio.removeAttribute("src");
    this.audio.load();
    this.ctx?.close();
  }

  private startTicker() {
    this.stopTicker();
    const tick = () => {
      this.events.onTime?.(this.audio.currentTime);
      this.raf = requestAnimationFrame(tick);
    };
    this.raf = requestAnimationFrame(tick);
  }

  private stopTicker() {
    if (this.raf !== null) {
      cancelAnimationFrame(this.raf);
      this.raf = null;
    }
    this.events.onTime?.(this.audio.currentTime);
  }
}
