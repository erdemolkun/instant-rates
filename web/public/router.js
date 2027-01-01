// How choosing a rate changes the browser's history. The address names the shown chart (`#EUR`), so that it can be
// shared and reloaded, but the reader's Back button must not go through every rate they looked at.

/**
 * Shows the chart of `type`, or the list if it is null, then calls `show()`.
 *
 * On a `wide` window the list and the chart are one page, so nothing is added to the history: Back leaves the site. On a
 * phone the chart covers the list, so it gets one step, which Back and the page's own back button undo.
 */
export function navigate(type, { wide, history, location, show }) {
  const address = location.pathname + location.search + (type ? `#${type}` : '');
  const isChartShown = location.hash.length > 1;
  if (!wide && type && !isChartShown) {
    history.pushState({ overList: true }, '', address);
  } else if (!wide && !type && history.state?.overList) {
    // The list is the step before. Going there shows it, through the hashchange event.
    history.back();
    return;
  } else {
    history.replaceState(history.state, '', address);
  }
  show();
}
