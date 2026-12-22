// The rate sources and types, and what the rates list shows. The Android app's equivalents are in
// DefaultSourcesRepository, LandingViewModel and RateFormatter; keep them in step.

/**
 * A rate source, in display order. `average` sources have one value per rate, the others a buying
 * and a selling price. `color` names the CSS variable `--source-<color>`.
 */
export const SOURCES = [
  { id: 'ALTININ', name: 'Altın.in', color: 'altinin', average: true, enabled: true, rates: ['USD', 'EUR', 'EUR_USD', 'ONS'] },
  { id: 'BIGPARA', name: 'Bigpara', color: 'bigpara', average: false, enabled: false, rates: ['USD'] },
  { id: 'YAPIKREDI', name: 'Yapı Kredi', color: 'yapikredi', average: false, enabled: false, rates: ['USD', 'EUR', 'ONS_TRY'] },
  { id: 'BLOOMBERGHT', name: 'Bloomberg HT', color: 'bloomberg', average: true, enabled: true, rates: ['USD', 'EUR', 'EUR_USD', 'ONS'] },
  { id: 'TCMB', name: 'TCMB', color: 'tcmb', average: false, enabled: false, rates: ['USD', 'EUR', 'EUR_USD'] },
];

/** The rate types in display order. */
export const RATE_TYPES = ['USD', 'EUR', 'ONS_TRY', 'EUR_USD', 'ONS'];

/** Polling intervals in seconds. */
export const INTERVALS = [3, 5, 10, 15, 20, 30, 60];
export const DEFAULT_INTERVAL = 10;

/** The lines a source has in the list and the chart: `field` is the value's name in the API. */
export function linesOf(source) {
  return source.average
    ? [{ key: `${source.id}.value`, source, field: 'value', label: null, dashed: false }]
    : [
        { key: `${source.id}.buy`, source, field: 'buy', label: 'buy', dashed: false },
        { key: `${source.id}.sell`, source, field: 'sell', label: 'sell', dashed: true },
      ];
}

/** The lines of `rateType` from the enabled sources that provide it. */
export function linesFor(rateType, enabledIds) {
  return SOURCES.filter((s) => enabledIds.has(s.id) && s.rates.includes(rateType)).flatMap(linesOf);
}

/**
 * Reads the server's `/v1/rates` answer into a map from `<source>.<field>` and rate type to the
 * value, such as `values.get('ALTININ.value|USD')`. Skips anything malformed.
 */
export function readRates(response) {
  const values = new Map();
  for (const { source, rates } of response?.sources ?? []) {
    for (const rate of rates ?? []) {
      for (const field of ['value', 'buy', 'sell']) {
        if (Number.isFinite(rate[field])) values.set(`${source}.${field}|${rate.type}`, rate[field]);
      }
    }
  }
  return values;
}

/** Formats rates in `locale`: gold to at most two decimals, currencies to two to five, then the unit. */
export function rateFormatter(locale) {
  const gold = new Intl.NumberFormat(locale, { maximumFractionDigits: 2 });
  const currency = new Intl.NumberFormat(locale, { minimumFractionDigits: 2, maximumFractionDigits: 5 });
  const units = { USD: ' TL', EUR: ' TL', ONS_TRY: ' TL', ONS: ' $', EUR_USD: '' };
  return (value, rateType) => {
    const format = rateType === 'ONS' || rateType === 'ONS_TRY' ? gold : currency;
    return format.format(value) + units[rateType];
  };
}
