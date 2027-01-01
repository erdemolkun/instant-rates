import { Chart, colored } from './chart.js';
import { History, WINDOW_POLLS } from './history.js';
import { Poller } from './poller.js';
import { INTERVALS, RATE_TYPES, linesFor, rateFormatter, readRates } from './rates.js';
import { navigate } from './router.js';
import { Settings } from './settings.js';
import { enabledSources, readSources } from './sources.js';
import { pickLanguage, stringsFor } from './strings.js';

const language = pickLanguage(navigator.languages ?? [navigator.language]);
const strings = stringsFor(language);
// The reader's regional number and time format when it is in the shown language.
const locale = navigator.languages?.find((l) => l.toLowerCase().startsWith(language)) ?? language;
const format = rateFormatter(locale);
const timeFormat = new Intl.DateTimeFormat(locale, { hour: '2-digit', minute: '2-digit', second: '2-digit', hourCycle: 'h23' });
const formatTime = (time) => timeFormat.format(time);

let storage = null;
try {
  storage = window.localStorage;
} catch {
  // Blocked by the browser; Settings copes without it.
}
const settings = new Settings(storage);
const history = new History(Math.max(...INTERVALS) * WINDOW_POLLS * 1000);

const $ = (id) => document.getElementById(id);

/** An element with properties and children, e.g. `el('p', { className: 'hint' }, 'Text')`. */
function el(name, properties = {}, ...children) {
  const node = Object.assign(document.createElement(name), properties);
  node.append(...children);
  return node;
}

function icon(id) {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg');
  svg.setAttribute('class', 'icon');
  svg.setAttribute('aria-hidden', 'true');
  const use = document.createElementNS('http://www.w3.org/2000/svg', 'use');
  use.setAttribute('href', `#icon-${id}`);
  svg.append(use);
  return svg;
}

const lineName = (line) => (line.label ? `${line.source.name} ${strings[line.label]}` : line.source.name);

// --- State ---

/** Every source, from the server; empty until the first answer, or the one saved last time. */
let sources = [];
try {
  sources = readSources(settings.sourceList);
} catch {
  // Nothing saved yet.
}

/** The sources to show. */
const shownSources = () => enabledSources(sources, settings.sources);

/** The latest value per line and rate type; kept while the server can't be reached. */
let values = new Map();

/** The values from the last visit, shown greyed until the server sends new ones. They are not for the chart. */
let savedValues = new Map();
try {
  savedValues = readRates(settings.lastRates);
} catch {
  // Not what the server sends; do without.
}
let updatedAt = null;
let failed = false;

/** The rate type in the address (`#EUR`), or null on the list. */
function routeType() {
  const type = decodeURIComponent(location.hash.slice(1));
  return RATE_TYPES.includes(type) ? type : null;
}

// --- The rates list ---

/** Updates each card's value without rebuilding the list, so focus and scrolling stay. */
let cardValues = [];

function buildList() {
  cardValues = [];
  // Without the source list there is nothing to show yet; the status line says why.
  $('sources').disabled = sources.length === 0;
  document.querySelector('main').hidden = sources.length === 0;
  if (sources.length === 0) return;
  $('list').replaceChildren(
    ...RATE_TYPES.map((type) => {
      const lines = linesFor(type, shownSources());
      const cards = lines.map((line) => {
        const value = el('span', { className: 'value' });
        cardValues.push({ node: value, key: `${line.key}|${type}`, type });
        return el('a', { className: 'card', href: `#${type}` }, el('span', { className: 'title' }, lineName(line)), value);
      });
      const empty = () =>
        el('p', { className: 'empty' }, `${strings.noProvider} `, el('button', { className: 'link', onclick: openSources }, strings.chooseSources));
      // The heading opens the chart too, as a card does, unless no source has the rate.
      const title = [icon(type), strings.rateTypes[type]];
      const heading = el('h2', {}, ...(lines.length ? [el('a', { href: `#${type}` }, ...title)] : title));
      const row = el('section', { className: 'row' }, heading, lines.length ? el('div', { className: 'cards' }, ...cards) : empty());
      row.dataset.type = type;
      return row;
    }),
  );
  updateValues();
}

function updateValues() {
  for (const { node, key, type } of cardValues) {
    const saved = !values.has(key) && savedValues.has(key);
    node.classList.toggle('saved', saved);
    const value = saved ? savedValues.get(key) : values.get(key);
    const text = value === undefined ? '–' : format(value, type);
    if (node.textContent === text) continue;
    // Only changes fade, not the first value.
    if (node.textContent && node.textContent !== '–') node.animate([{ opacity: 1 }, { opacity: 0.3 }, { opacity: 1 }], 900);
    node.textContent = text;
  }
}

function updateStatus() {
  const status = $('status');
  status.classList.toggle('error', failed);
  const interval = strings.updateInterval(strings.seconds(settings.interval));
  status.textContent = failed ? strings.offline : updatedAt ? `${interval} · ${strings.updatedAt(formatTime(updatedAt))}` : savedValues.size > 0 ? strings.savedRates : strings.loading;
}

// --- The chart ---

const chart = new Chart($('chart'));

function updateChart() {
  const type = routeType() ?? 'USD';
  $('chart-title').textContent = strings.charts[type];
  const to = updatedAt ?? Date.now();
  const from = to - settings.interval * WINDOW_POLLS * 1000;
  const lines = linesFor(type, shownSources()).map((line) => ({
    name: lineName(line),
    color: line.source.color,
    dashed: line.dashed,
    points: history.points(line.key, type, from),
    latest: values.get(`${line.key}|${type}`),
  }));
  const shown = lines.filter((line) => line.points.length > 0);
  $('chart').hidden = shown.length === 0;
  $('no-data').hidden = shown.length > 0;
  $('no-data').textContent = lines.length === 0 ? strings.noProvider : strings.noData;
  chart.draw({ label: strings.charts[type], from, to, lines: shown, format: (value) => format(value, type), formatTime });
  $('legend').replaceChildren(
    ...lines.map((line) =>
      el(
        'li',
        {},
        colored(el('span', { className: `dot${line.dashed ? ' dashed' : ''}` }), line.color),
        `${line.name} `,
        el('strong', {}, line.latest === undefined ? '–' : format(line.latest, type)),
      ),
    ),
  );
}

/** On a phone the list and the chart are separate screens; on a wide window both show. */
function route() {
  const type = routeType();
  document.body.classList.toggle('on-chart', type !== null);
  for (const row of $('list').children) row.classList.toggle('selected', row.dataset.type === (type ?? 'USD'));
  document.title = type ? `${strings.charts[type]} – ${strings.appName}` : strings.appName;
  updateChart();
}

// --- Dialogs ---

/** Opens a dialog of radio buttons or checkboxes. `onChange` runs on each change, `onApply` on Apply. */
function openChoices({ title, type, options, onChange, onApply, validate }) {
  const inputs = options.map(({ value, checked }) => el('input', { type, name: 'choice', value, checked }));
  const chosen = () => inputs.filter((input) => input.checked).map((input) => input.value);
  const error = el('p', { className: 'error' });
  error.setAttribute('role', 'alert');
  const apply = el('button', { value: 'apply' }, strings.apply);
  const form = el(
    'form',
    { method: 'dialog' },
    el('h2', { id: 'dialog-title' }, title),
    ...options.map(({ label }, i) => el('label', {}, inputs[i], label)),
    error,
    el('div', { className: 'buttons' }, el('button', { value: '', formNoValidate: true }, strings.dismiss), ...(onApply ? [apply] : [])),
  );
  form.addEventListener('change', () => {
    error.textContent = validate?.(chosen()) ?? '';
    onChange?.(chosen());
  });
  apply.addEventListener('click', (event) => {
    const problem = validate?.(chosen());
    if (problem) {
      event.preventDefault();
      error.textContent = problem;
    }
  });
  const dialog = el('dialog', {}, form);
  dialog.setAttribute('aria-labelledby', 'dialog-title');
  dialog.addEventListener('click', (event) => event.target === dialog && dialog.close(''));
  dialog.addEventListener('close', () => {
    if (dialog.returnValue === 'apply') onApply?.(chosen());
    dialog.remove();
  });
  document.body.append(dialog);
  dialog.showModal();
}

function openSources() {
  openChoices({
    title: strings.selectSources,
    type: 'checkbox',
    options: sources.map((s) => ({ value: s.id, label: s.name, checked: shownSources().includes(s) })),
    validate: (ids) => (ids.length === 0 ? strings.atLeastOneSource : null),
    onApply: (ids) => {
      settings.setSources(ids);
      buildList();
      route();
    },
  });
}

function openInterval() {
  openChoices({
    title: strings.selectInterval,
    type: 'radio',
    options: INTERVALS.map((s) => ({ value: s, label: strings.seconds(s), checked: s === settings.interval })),
    onApply: ([seconds]) => {
      settings.setInterval(Number(seconds));
      poller.reschedule();
      updateStatus();
      updateChart();
    },
  });
}

function openTheme() {
  openChoices({
    title: strings.theme,
    type: 'radio',
    options: ['system', 'light', 'dark'].map((t) => ({ value: t, label: strings.themes[t], checked: t === settings.theme })),
    onChange: ([theme]) => {
      settings.setTheme(theme);
      if (theme === 'system') delete document.documentElement.dataset.theme;
      else document.documentElement.dataset.theme = theme;
    },
  });
}

// --- Start ---

const poller = new Poller({
  intervalMs: () => settings.interval * 1000,
  onSources: (response) => {
    sources = readSources(response);
    settings.setSourceList(response);
    buildList();
    route();
  },
  onRates: (response) => {
    failed = false;
    updatedAt = Date.now();
    // Keep the last value of a rate that is missing this time, as the app does.
    const latest = readRates(response);
    values = new Map([...values, ...latest]);
    history.add(latest, updatedAt);
    settings.setLastRates(response);
    updateValues();
    updateStatus();
    updateChart();
  },
  onError: (error) => {
    console.warn(error);
    failed = true;
    updateStatus();
  },
});

document.documentElement.lang = language;
$('app-name').textContent = strings.appName;
$('back').setAttribute('aria-label', strings.back);
for (const [id, label, open] of [
  ['interval', strings.interval, openInterval],
  ['sources', strings.sources, openSources],
  ['theme', strings.theme, openTheme],
]) {
  $(id).append(el('span', {}, label));
  $(id).setAttribute('aria-label', label);
  $(id).addEventListener('click', open);
}
buildList();
updateStatus();
route();
const isWide = () => matchMedia('(min-width: 900px)').matches;
const show = () => {
  route();
  if (!isWide()) window.scrollTo(0, 0);
};
window.addEventListener('hashchange', show);
// The links work without this too, such as in a new tab, but each would add a step to the history.
document.addEventListener('click', (event) => {
  const link = event.target.closest('a[href^="#"]');
  if (!link || event.button !== 0 || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey) return;
  event.preventDefault();
  // The browser's history; `history` here is the rates seen so far.
  navigate(link.getAttribute('href').slice(1) || null, { wide: isWide(), history: window.history, location, show });
});

// Like the app, which polls only while it is on screen.
const followVisibility = () => (document.hidden ? poller.stop() : poller.start());
document.addEventListener('visibilitychange', followVisibility);
followVisibility();
