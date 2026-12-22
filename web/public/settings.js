import { DEFAULT_INTERVAL, INTERVALS, SOURCES } from './rates.js';

/** The reader's choices, saved in this browser. `storage` may be unavailable or hold anything. */
export class Settings {
  #storage;

  constructor(storage) {
    this.#storage = storage;
    const interval = Number(this.#read('interval'));
    this.interval = INTERVALS.includes(interval) ? interval : DEFAULT_INTERVAL;
    const theme = this.#read('theme');
    this.theme = theme === 'light' || theme === 'dark' ? theme : 'system';
    // Sources removed since they were saved are dropped; with none left, use the defaults.
    const saved = (this.#read('sources') ?? '').split(',').filter((id) => SOURCES.some((s) => s.id === id));
    this.sources = new Set(saved.length ? saved : SOURCES.filter((s) => s.enabled).map((s) => s.id));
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
    this.sources = new Set(ids);
    this.#write('sources', ids.join(','));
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
