import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { mock, test } from 'node:test';
import { nearest, niceTicks } from '../public/chart.js';
import { History } from '../public/history.js';
import { Poller } from '../public/poller.js';
import { linesFor, rateFormatter, readRates } from '../public/rates.js';
import { navigate } from '../public/router.js';
import { Settings } from '../public/settings.js';
import { enabledSources, readSources } from '../public/sources.js';
import { pickLanguage, stringsFor } from '../public/strings.js';

const answer = {
  sources: [
    { source: 'ALTININ', fetchedAt: 1, rates: [{ type: 'USD', value: 50.2553 }] },
    { source: 'YAPIKREDI', fetchedAt: 1, rates: [{ type: 'USD', buy: 50.1, sell: 51.2 }, { type: 'EUR' }] },
  ],
};

const color = { light: '#112233', dark: '#AABBCC' };
const list = {
  sources: [
    { id: 1, source: 'ALTININ', name: 'Altın.in', average: true, enabledByDefault: true, rates: ['USD', 'ONS'], color },
    { id: 5, source: 'YAPIKREDI', name: 'Yapı Kredi', average: false, enabledByDefault: false, rates: ['USD', 'ONS_TRY'], color },
  ],
};
const sources = readSources(list);

const storage = (items = {}) => ({ getItem: (key) => items[key] ?? null, setItem: (key, value) => (items[key] = value), items });

test('reads average and buy/sell rates, skipping malformed ones', () => {
  assert.deepEqual([...readRates(answer)], [
    ['ALTININ.value|USD', 50.2553],
    ['YAPIKREDI.buy|USD', 50.1],
    ['YAPIKREDI.sell|USD', 51.2],
  ]);
  assert.equal(readRates({}).size, 0);
});

test('lines come from the sources that have the rate; only sell lines are dashed', () => {
  assert.deepEqual(linesFor('USD', sources).map((l) => [l.key, l.dashed]), [['ALTININ.value', false], ['YAPIKREDI.buy', false], ['YAPIKREDI.sell', true]]);
  assert.deepEqual(linesFor('ONS_TRY', sources.slice(0, 1)), []);
});

test('reads the source list, skipping malformed sources; an empty list is an error', () => {
  assert.deepEqual(sources[0], { id: 'ALTININ', name: 'Altın.in', average: true, enabled: true, rates: ['USD', 'ONS'], color });
  const odd = { source: 'NEW', name: 'New', rates: ['USD'], color: { light: 'url(x)' }, future: 1 };
  const read = readSources({ sources: [odd, { source: 'NO_NAME', rates: [] }, null] });
  assert.deepEqual(read.map((s) => [s.id, s.color]), [['NEW', { light: '#808080', dark: '#808080' }]]);
  for (const bad of [null, {}, { sources: [] }]) assert.throws(() => readSources(bad));
});

test('shows the chosen sources, or the default ones when none of them is listed', () => {
  const ids = (chosen) => enabledSources(sources, chosen).map((s) => s.id);
  assert.deepEqual(ids([]), ['ALTININ']);
  assert.deepEqual(ids(['YAPIKREDI', 'GONE']), ['YAPIKREDI']);
  assert.deepEqual(ids(['GONE']), ['ALTININ']);
});

test('formats rates as the app does', () => {
  const tr = rateFormatter('tr-TR');
  assert.equal(tr(50.2553, 'USD'), '50,2553 TL');
  assert.equal(tr(51, 'EUR'), '51,00 TL');
  assert.equal(tr(3947.891, 'ONS'), '3.947,89 $');
  assert.equal(rateFormatter('en-US')(1.1093, 'EUR_USD'), '1.1093');
});

test('history keeps the points in its time and skips parse errors', () => {
  const history = new History(1000);
  for (const time of [0, 600, 1200]) history.add(new Map([['A.value|USD', 50], ['B.value|USD', 0.1]]), time);
  assert.deepEqual(history.points('A.value', 'USD', 0).map((p) => p.time), [600, 1200]);
  assert.deepEqual(history.points('A.value', 'USD', 700).map((p) => p.time), [1200]);
  assert.deepEqual(history.points('B.value', 'USD', 0), []);
});

test('axis values are round, increase and cover the rates, also for a single value', () => {
  for (const [min, max] of [[50.9, 51.24], [50, 50], [1.1093, 1.1094], [3900, 4100]]) {
    const ticks = niceTicks(min, max);
    assert.ok(ticks[0] < min && ticks.at(-1) > max, `${min}..${max}: ${ticks}`);
    assert.ok(ticks.length >= 4 && ticks.length <= 8, `${ticks}`);
    assert.ok(ticks.every((t, i) => i === 0 || t > ticks[i - 1]) && ticks.every((t) => String(t).length <= 8), `${ticks}`);
  }
  assert.equal(nearest([10, 20, 30], 24), 20);
  assert.equal(nearest([], 24), null);
});

test('settings fall back to the defaults for missing, unknown or unreadable values', () => {
  const blocked = { getItem: () => { throw new Error('blocked'); }, setItem: () => { throw new Error('blocked'); } };
  for (const s of [storage(), storage({ sourceList: '{', interval: '7', theme: 'pink' }), blocked, null]) {
    const settings = new Settings(s);
    assert.deepEqual([settings.sources, settings.sourceList, settings.lastRates, settings.interval, settings.theme], [[], null, null, 10, 'system']);
    assert.equal(readRates(settings.lastRates).size, 0);
    settings.setInterval(5);
    assert.equal(settings.interval, 5);
  }
});

test('settings are saved, but never without a source', () => {
  const saved = storage();
  const settings = new Settings(saved);
  settings.setSources(['TCMB']);
  settings.setSources([]);
  settings.setSourceList(list);
  settings.setLastRates(answer);
  assert.deepEqual(new Settings(saved).sources, ['TCMB']);
  assert.deepEqual(new Settings(saved).sourceList, list);
  assert.deepEqual(readRates(new Settings(saved).lastRates), readRates(answer));
  settings.setLastRates({ sources: [] });
  assert.deepEqual(readRates(new Settings(saved).lastRates), readRates(answer));
});

test('both languages have the same texts', () => {
  const keys = (o) => Object.entries(o).flatMap(([k, v]) => (typeof v === 'object' ? keys(v).map((n) => `${k}.${n}`) : [k]));
  assert.deepEqual(keys(stringsFor('tr')), keys(stringsFor('en')));
  assert.equal(pickLanguage(['de-DE', 'tr-TR', 'en']), 'tr');
  assert.equal(pickLanguage(['de']), 'en');
});

test('every id the script looks up is in the page, and every rate type has an icon', () => {
  const html = readFileSync(new URL('../public/index.html', import.meta.url), 'utf8');
  const script = readFileSync(new URL('../public/app.js', import.meta.url), 'utf8');
  for (const [, id] of script.matchAll(/\$\('([\w-]+)'\)/g)) assert.ok(html.includes(`id="${id}"`), id);
  for (const type of ['USD', 'EUR', 'ONS_TRY', 'EUR_USD', 'ONS']) assert.ok(html.includes(`id="icon-${type}"`), type);
});

test('polls at the interval, backs off after failures, honours Retry-After and stops', async () => {
  mock.timers.enable({ apis: ['setTimeout', 'Date'] });
  const flush = () => new Promise((resolve) => setImmediate(resolve));
  const ok = { ok: true, json: async () => answer };
  let next = ok;
  let requests = 0;
  let listed = { ok: false, status: 503, headers: new Headers() };
  const seen = [];
  const poller = new Poller({
    intervalMs: () => 10_000,
    onSources: () => seen.push('sources'),
    onRates: () => seen.push('rates'),
    onError: () => seen.push('error'),
    fetch: async (path) => (path === 'v1/sources' ? listed : (requests++, next)),
  });
  const after = async (ms) => {
    mock.timers.tick(ms);
    await flush();
    return requests;
  };
  poller.start();
  // No rates without the source list; it tries again as for the rates.
  assert.equal(await after(0), 0);
  listed = { ok: true, json: async () => list };
  assert.equal(await after(20_000), 1);
  assert.equal(await after(9_999), 1);
  next = { ok: false, status: 503, headers: new Headers() };
  assert.equal(await after(1), 2);
  next = { ok: false, status: 429, headers: new Headers({ 'Retry-After': '50' }) };
  assert.equal(await after(19_999), 2);
  assert.equal(await after(1), 3);
  next = ok;
  assert.equal(await after(49_999), 3);
  assert.equal(await after(1), 4);
  assert.deepEqual(seen, ['error', 'sources', 'rates', 'error', 'error', 'rates']);
  poller.stop();
  assert.equal(await after(60_000), 4);
  // Coming back after a while asks at once.
  poller.start();
  assert.equal(await after(0), 5);
  poller.stop();
  mock.timers.reset();
});

/** A browser's history and address, as far as `navigate` uses them. */
function browser() {
  const steps = [{ state: null, hash: '' }];
  let at = 0;
  const hashOf = (address) => address.slice(1);
  return {
    steps,
    get hash() { return steps[at].hash; },
    open(type, wide) {
      navigate(type, {
        wide,
        location: { pathname: '/', search: '', hash: steps[at].hash },
        history: {
          state: steps[at].state,
          pushState: (state, _, address) => { steps.splice(++at, Infinity, { state, hash: hashOf(address) }); },
          replaceState: (state, _, address) => { steps[at] = { state, hash: hashOf(address) }; },
          back: () => { at--; },
        },
        show: () => {},
      });
    },
  };
}

test('choosing rates on a wide window leaves nothing for the Back button', () => {
  const page = browser();
  for (const type of ['EUR', 'ONS', 'USD']) page.open(type, true);
  assert.equal(page.hash, '#USD');
  assert.equal(page.steps.length, 1);
});

test('on a phone a chart is one step over the list, however often one is opened', () => {
  const page = browser();
  for (const type of ['EUR', 'ONS', 'USD']) {
    page.open(type, false);
    assert.equal(page.hash, `#${type}`);
    assert.equal(page.steps.length, 2);
    page.open(null, false);
    assert.equal(page.hash, '');
  }
});

test('on a phone, going back from a chart that was opened by its address shows the list', () => {
  const page = browser();
  page.steps[0].hash = '#EUR';
  page.open(null, false);
  assert.equal(page.hash, '');
  assert.equal(page.steps.length, 1);
});
