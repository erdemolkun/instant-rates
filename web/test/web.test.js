import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import { mock, test } from 'node:test';
import { nearest, niceTicks } from '../public/chart.js';
import { History } from '../public/history.js';
import { Poller } from '../public/poller.js';
import { SOURCES, linesFor, rateFormatter, readRates } from '../public/rates.js';
import { Settings } from '../public/settings.js';
import { pickLanguage, stringsFor } from '../public/strings.js';

const answer = {
  sources: [
    { source: 'ALTININ', fetchedAt: 1, rates: [{ type: 'USD', value: 50.2553 }] },
    { source: 'YAPIKREDI', fetchedAt: 1, rates: [{ type: 'USD', buy: 50.1, sell: 51.2 }, { type: 'EUR' }] },
  ],
};

const storage = (items = {}) => ({ getItem: (key) => items[key] ?? null, setItem: (key, value) => (items[key] = value), items });

test('reads average and buy/sell rates, skipping malformed ones', () => {
  assert.deepEqual([...readRates(answer)], [
    ['ALTININ.value|USD', 50.2553],
    ['YAPIKREDI.buy|USD', 50.1],
    ['YAPIKREDI.sell|USD', 51.2],
  ]);
  assert.equal(readRates({}).size, 0);
});

test('lines come from enabled sources that have the rate; only sell lines are dashed', () => {
  const lines = linesFor('USD', new Set(['YAPIKREDI', 'ALTININ']));
  assert.deepEqual(lines.map((l) => [l.key, l.dashed]), [['ALTININ.value', false], ['YAPIKREDI.buy', false], ['YAPIKREDI.sell', true]]);
  assert.deepEqual(linesFor('ONS_TRY', new Set(['ALTININ'])), []);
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
  const defaults = SOURCES.filter((s) => s.enabled).map((s) => s.id);
  const blocked = { getItem: () => { throw new Error('blocked'); }, setItem: () => { throw new Error('blocked'); } };
  for (const s of [storage(), storage({ sources: 'GONE', interval: '7', theme: 'pink' }), blocked, null]) {
    const settings = new Settings(s);
    assert.deepEqual([[...settings.sources], settings.interval, settings.theme], [defaults, 10, 'system']);
    settings.setInterval(5);
    assert.equal(settings.interval, 5);
  }
});

test('settings are saved, but never without a source', () => {
  const saved = storage();
  const settings = new Settings(saved);
  settings.setSources(['TCMB']);
  settings.setSources([]);
  assert.deepEqual([...new Settings(saved).sources], ['TCMB']);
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
  const seen = [];
  const poller = new Poller({
    intervalMs: () => 10_000,
    onRates: () => seen.push('rates'),
    onError: () => seen.push('error'),
    fetch: async () => (requests++, next),
  });
  const after = async (ms) => {
    mock.timers.tick(ms);
    await flush();
    return requests;
  };
  poller.start();
  assert.equal(await after(0), 1);
  assert.equal(await after(9_999), 1);
  next = { ok: false, status: 503, headers: new Headers() };
  assert.equal(await after(1), 2);
  next = { ok: false, status: 429, headers: new Headers({ 'Retry-After': '50' }) };
  assert.equal(await after(19_999), 2);
  assert.equal(await after(1), 3);
  next = ok;
  assert.equal(await after(49_999), 3);
  assert.equal(await after(1), 4);
  assert.deepEqual(seen, ['rates', 'error', 'error', 'rates']);
  poller.stop();
  assert.equal(await after(60_000), 4);
  // Coming back after a while asks at once.
  poller.start();
  assert.equal(await after(0), 5);
  poller.stop();
  mock.timers.reset();
});
