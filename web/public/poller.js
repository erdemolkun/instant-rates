/** The longest wait between tries while the server can't be reached. */
const MAX_RETRY_MS = 60_000;

/** How long to wait for an answer. A sleeping server takes a few seconds to start and fetch. */
const TIMEOUT_MS = 15_000;

/**
 * Asks the server for the source list, then for the rates every `intervalMs()`, one request at a
 * time. It asks for the rates only once it has the list, which it gets once per page. After a failure it waits longer each time, or as long as the server's Retry-After says.
 */
export class Poller {
  #options;
  #timer = null;
  #busy = false;
  #hasSources = false;
  #running = false;
  #failures = 0;
  #lastTry = -Infinity;
  #retryAfterMs = 0;

  /** `options`: `{ intervalMs, onSources(response), onRates(response), onError(error), fetch, now }`. */
  constructor(options) {
    this.#options = { fetch: (...args) => fetch(...args), now: () => Date.now(), ...options };
  }

  start() {
    this.#running = true;
    this.#schedule();
  }

  stop() {
    this.#running = false;
    clearTimeout(this.#timer);
  }

  /** Applies a new interval, counted from the last request. */
  reschedule() {
    if (this.#running) this.#schedule();
  }

  #delay() {
    const interval = this.#options.intervalMs();
    if (this.#failures === 0) return interval;
    const backoff = Math.max(interval, Math.min(interval * 2 ** Math.min(this.#failures, 10), MAX_RETRY_MS));
    return Math.max(backoff, this.#retryAfterMs);
  }

  #schedule() {
    clearTimeout(this.#timer);
    if (this.#busy) return;
    const wait = this.#lastTry + this.#delay() - this.#options.now();
    this.#timer = setTimeout(() => this.#poll(), Math.max(wait, 0));
  }

  async #get(path) {
    // no-cache: always ask, but with the last answer's ETag, so an unchanged answer costs a 304.
    const response = await this.#options.fetch(path, { cache: 'no-cache', signal: AbortSignal.timeout(TIMEOUT_MS) });
    if (!response.ok) {
      this.#retryAfterMs = (Number(response.headers.get('Retry-After')) || 0) * 1000;
      throw new Error(`The rates server answered ${response.status}`);
    }
    return response.json();
  }

  async #poll() {
    this.#busy = true;
    this.#lastTry = this.#options.now();
    this.#retryAfterMs = 0;
    try {
      if (!this.#hasSources) {
        this.#options.onSources(await this.#get('v1/sources'));
        this.#hasSources = true;
      }
      const rates = await this.#get('v1/rates');
      this.#failures = 0;
      this.#options.onRates(rates);
    } catch (error) {
      this.#failures++;
      this.#options.onError(error);
    } finally {
      this.#busy = false;
      if (this.#running) this.#schedule();
    }
  }
}
