// Runs before the first paint, so a saved theme doesn't flash the other one. No saved choice
// means the device's theme, which style.css follows by itself.
try {
  const theme = localStorage.getItem('theme');
  if (theme === 'light' || theme === 'dark') document.documentElement.dataset.theme = theme;
} catch {
  // Storage is blocked: follow the device.
}
