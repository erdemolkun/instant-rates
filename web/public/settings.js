import { DEFAULT_INTERVAL, INTERVALS } from './rates.js';

/** The reader's choices, saved in this browser. `storage` may be unavailable or hold anything. */
export class Settings {
  #storage;

  constructor(storage) {
    this.#storage = storage;
    const interval = Number(this.#read('interval'));
    this.interval = INTERVALS.includes(interval) ? interval : DEFAULT_INTERVAL;
    const theme = this.#read('theme');
    this.theme = theme === 'light' || theme === 'dark' ? theme : 'system';
    /** The ids of the chosen sources; empty until the reader chooses. */
    this.sources = (this.#read('sources') ?? '').split(',').filter(Boolean);
  }

  setInterval(seconds) {
    this.interval = seconds;
    this.#write('interval', seconds);
  }

  setTheme(theme) {
    this.theme = theme;
    this.#write('theme', theme);
  }

  /** Ignores an empty selection: the page needs at least one source. */
  setSources(ids) {
    if (ids.length === 0) return;
    this.sources = ids;
    this.#write('sources', ids.join(','));
  }

  /** The server's last source list, so the page can show it at once; null if there is none. */
  get sourceList() {
    try {
      return JSON.parse(this.#read('sourceList'));
    } catch {
      return null;
    }
  }

  setSourceList(response) {
    this.#write('sourceList', JSON.stringify(response));
  }

  /** The server's last rates, so the page can show them until new ones arrive; null if there are none. */
  get lastRates() {
    try {
      return JSON.parse(this.#read('lastRates'));
    } catch {
      return null;
    }
  }

  /** A source that is missing this time, because its site is slow, keeps its last rates. */
  setLastRates(response) {
    const names = new Set(response.sources.map((s) => s.source));
    const missing = (this.lastRates?.sources ?? []).filter((s) => !names.has(s.source));
    this.#write('lastRates', JSON.stringify({ sources: [...response.sources, ...missing] }));
  }

  #read(key) {
    try {
      return this.#storage.getItem(key);
    } catch {
      return null;
    }
  }

  #write(key, value) {
    try {
      this.#storage.setItem(key, String(value));
    } catch {
      // Private mode or full storage: the choice lasts until the page closes.
    }
  }
}
