// The rates seen since the page opened, for the chart. The server keeps no history.

/** How many polling intervals the chart shows. */
export const WINDOW_POLLS = 20;

/** Values this small are parse errors, not rates. */
const MIN_VALUE = 0.2;

export class History {
  #keepMs;
  #points = new Map();

  /** Keeps `keepMs` of points, so a longer interval chosen later still has some to show. */
  constructor(keepMs) {
    this.#keepMs = keepMs;
  }

  /** Adds one poll's values, as `readRates` returns them, at `time` (epoch milliseconds). */
  add(values, time) {
    for (const [key, value] of values) {
      if (value < MIN_VALUE) continue;
      let points = this.#points.get(key);
      if (!points) this.#points.set(key, (points = []));
      points.push({ time, value });
      while (points[0].time < time - this.#keepMs) points.shift();
    }
  }

  /** The points of one line and rate type from `from` on. */
  points(lineKey, rateType, from) {
    return (this.#points.get(`${lineKey}|${rateType}`) ?? []).filter((p) => p.time >= from);
  }
}
