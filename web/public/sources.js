// The rate sources, which the server lists at `/v1/sources`. The page has no list of its own.

const COLOR = /^#[0-9a-f]{6}$/i;
const UNKNOWN_COLOR = '#808080';

/**
 * Reads the server's answer into `[{ id, name, average, enabled, rates, color: { light, dark } }]`,
 * in display order. `average` sources have one value per rate, the others a buying and a selling
 * price. Skips malformed sources; throws if none is left.
 */
export function readSources(response) {
  const color = (value) => (COLOR.test(value) ? value : UNKNOWN_COLOR);
  const sources = (response?.sources ?? [])
    .filter((s) => s?.source && s.name && Array.isArray(s.rates))
    .map((s) => ({
      id: s.source,
      name: s.name,
      average: s.average === true,
      enabled: s.enabledByDefault === true,
      rates: s.rates,
      color: { light: color(s.color?.light), dark: color(s.color?.dark) },
    }));
  if (sources.length === 0) throw new Error('The rates server listed no sources');
  return sources;
}

/** The chosen sources, or the default ones if none of the `chosenIds` is listed (any more). */
export function enabledSources(sources, chosenIds) {
  const chosen = sources.filter((s) => chosenIds.includes(s.id));
  if (chosen.length > 0) return chosen;
  const defaults = sources.filter((s) => s.enabled);
  return defaults.length > 0 ? defaults : sources.slice(0, 1);
}
