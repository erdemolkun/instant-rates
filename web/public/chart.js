// The live line chart, drawn as SVG.

const SVG = 'http://www.w3.org/2000/svg';
const HEIGHT = 300;
const MARGIN = { top: 12, right: 92, bottom: 28, left: 10 };

/** Round axis values covering `min`..`max` with some room around them, about `count` of them. */
export function niceTicks(min, max, count = 5) {
  // The room keeps a flat line off the axis, and a chart of tiny changes from looking dramatic.
  const room = Math.max((max - min) * 0.1, max * 0.0005, 0.0001);
  const low = min - room;
  const high = max + room;
  const rough = (high - low) / (count - 1);
  const power = 10 ** Math.floor(Math.log10(rough));
  const step = [1, 2, 2.5, 5, 10].map((m) => m * power).find((s) => s >= rough * 0.999);
  const first = Math.floor(low / step + 1e-9);
  const last = Math.ceil(high / step - 1e-9);
  // Multiplying whole steps, then rounding, avoids values such as 51.300000000000004.
  return Array.from({ length: last - first + 1 }, (_, i) => Number(((first + i) * step).toPrecision(12)));
}

/** The time in `times` closest to `time`, or null when there are none. */
export function nearest(times, time) {
  return times.reduce((best, t) => (best === null || Math.abs(t - time) < Math.abs(best - time) ? t : best), null);
}

function svg(name, attributes = {}, text) {
  const node = document.createElementNS(SVG, name);
  for (const [key, value] of Object.entries(attributes)) node.setAttribute(key, value);
  if (text !== undefined) node.textContent = text;
  return node;
}

/** Gives `node` a source's `{ light, dark }` colour, which style.css picks from by theme. */
export function colored(node, color) {
  node.classList.add('source');
  node.style.setProperty('--light', color.light);
  node.style.setProperty('--dark', color.dark);
  return node;
}

/**
 * A chart in `container` (position: relative). `draw` shows a state; the chart redraws itself when
 * its size changes. Pointing at it, or moving with the arrow keys, shows the values at that time.
 */
export class Chart {
  #container;
  #root = svg('svg', { role: 'img', tabindex: '0', height: HEIGHT });
  #tooltip = document.createElement('div');
  #cursor = svg('g');
  #state = null;
  #scale = null;
  #pointed = null;

  constructor(container) {
    this.#container = container;
    this.#tooltip.className = 'tooltip';
    this.#tooltip.hidden = true;
    container.append(this.#root, this.#tooltip);
    new ResizeObserver(() => this.#render()).observe(container);
    const point = (event) => {
      if (!this.#scale) return;
      const x = event.clientX - this.#root.getBoundingClientRect().left;
      this.#point(nearest(this.#times(), this.#scale.timeAt(x)));
    };
    this.#root.addEventListener('pointermove', point);
    this.#root.addEventListener('pointerdown', point);
    this.#root.addEventListener('pointerleave', () => this.#point(null));
    this.#root.addEventListener('blur', () => this.#point(null));
    this.#root.addEventListener('keydown', (event) => {
      const step = { ArrowLeft: -1, ArrowRight: 1 }[event.key];
      if (event.key === 'Escape') this.#point(null);
      if (!step) return;
      event.preventDefault();
      const times = this.#times();
      const at = this.#pointed === null ? times.length - 1 : times.indexOf(this.#pointed) + step;
      this.#point(times[Math.min(Math.max(at, 0), times.length - 1)] ?? null);
    });
  }

  /**
   * `state`: `{ label, from, to, lines: [{ name, color, dashed, points }], format, formatTime }`,
   * times in epoch milliseconds.
   */
  draw(state) {
    this.#state = state;
    if (!this.#times().includes(this.#pointed)) this.#pointed = null;
    this.#render();
  }

  #times() {
    const times = this.#state?.lines.flatMap((line) => line.points.map((p) => p.time)) ?? [];
    return [...new Set(times)].sort((a, b) => a - b);
  }

  #render() {
    const width = this.#container.clientWidth;
    if (!this.#state || width === 0) return;
    const { label, from, to, lines, format, formatTime } = this.#state;
    this.#root.setAttribute('width', width);
    this.#root.setAttribute('aria-label', label);
    this.#root.replaceChildren();
    const values = lines.flatMap((line) => line.points.map((p) => p.value));
    if (values.length === 0) {
      this.#scale = null;
      this.#point(null);
      return;
    }

    const right = width - MARGIN.right;
    const bottom = HEIGHT - MARGIN.bottom;
    const ticks = niceTicks(Math.min(...values), Math.max(...values));
    const [low, high] = [ticks[0], ticks.at(-1)];
    const x = (time) => MARGIN.left + ((time - from) / (to - from)) * (right - MARGIN.left);
    const y = (value) => bottom - ((value - low) / (high - low)) * (bottom - MARGIN.top);
    this.#scale = { x, y, timeAt: (px) => from + ((px - MARGIN.left) / (right - MARGIN.left)) * (to - from) };

    for (const tick of ticks) {
      this.#root.append(
        svg('line', { class: 'grid', x1: MARGIN.left, x2: right, y1: y(tick), y2: y(tick) }),
        svg('text', { class: 'axis', x: right + 8, y: y(tick), dy: '0.35em' }, format(tick)),
      );
    }
    const timeLabels = width < 480 ? 3 : 5;
    for (let i = 0; i < timeLabels; i++) {
      const time = from + ((to - from) * i) / (timeLabels - 1);
      const anchor = i === 0 ? 'start' : 'middle';
      this.#root.append(svg('text', { class: 'axis', x: x(time), y: HEIGHT - 8, 'text-anchor': anchor }, formatTime(time)));
    }
    for (const line of lines) {
      const group = colored(svg('g', { class: `line${line.dashed ? ' dashed' : ''}` }), line.color);
      const at = line.points.map((p) => `${x(p.time).toFixed(1)},${y(p.value).toFixed(1)}`);
      group.append(svg('polyline', { points: at.join(' ') }));
      for (const p of line.points) group.append(svg('circle', { cx: x(p.time), cy: y(p.value), r: 2.5 }));
      this.#root.append(group);
    }
    this.#root.append(this.#cursor);
    this.#point(this.#pointed);
  }

  /** Shows the values at `time`, or hides them for null. */
  #point(time) {
    this.#pointed = time;
    this.#cursor.replaceChildren();
    this.#tooltip.hidden = time === null || !this.#scale;
    if (this.#tooltip.hidden) return;
    const { lines, format, formatTime } = this.#state;
    const { x, y } = this.#scale;
    const px = x(time);
    this.#cursor.append(svg('line', { class: 'cursor', x1: px, x2: px, y1: MARGIN.top, y2: HEIGHT - MARGIN.bottom }));

    const heading = document.createElement('strong');
    heading.textContent = formatTime(time);
    this.#tooltip.replaceChildren(heading);
    for (const line of lines) {
      const point = line.points.find((p) => p.time === time);
      if (!point) continue;
      this.#cursor.append(colored(svg('circle', { class: 'pointed', cx: px, cy: y(point.value), r: 5 }), line.color));
      const row = document.createElement('div');
      row.textContent = `${line.name}: ${format(point.value)}`;
      this.#tooltip.append(row);
    }
    // Beside the cursor, on the side with more room.
    const left = px < this.#container.clientWidth / 2;
    this.#tooltip.style.left = left ? `${px + 12}px` : 'auto';
    this.#tooltip.style.right = left ? 'auto' : `${this.#container.clientWidth - px + 12}px`;
  }
}
