/* Avatars and default settings. Part of Trackademic web. */

const AVATARS = [
  { id: "kitty", label: "Kitty", emoji: "🐱", bg: "#FFD1E0" }, { id: "bunny", label: "Bunny", emoji: "🐰", bg: "#D9F5E5" },
  { id: "froggy", label: "Froggy", emoji: "🐸", bg: "#BFF3D5" }, { id: "bear", label: "Bear", emoji: "🐻", bg: "#FFE3EC" },
  { id: "berry", label: "Strawberry", emoji: "🍓", bg: "#D9F5E5" }, { id: "avocado", label: "Avocado", emoji: "🥑", bg: "#FFE3EC" },
  { id: "blossom", label: "Blossom", emoji: "🌸", bg: "#D9F5E5" }, { id: "chick", label: "Chick", emoji: "🐥", bg: "#FFD1E0" }
];
const DEFAULT_PREFS = { dark: false, formulaType: "DEFAULT", base: "37.5", mult: "0.625", excluded: "NSTP, PATHFIT", avatar: "", residency: false, load: false };
const RESTORE_MS = 30 * 24 * 60 * 60 * 1000;

/* Courses whose name has one of the listed words are not counted in the GWA. */
function excludedMatch(name, prefs) {
  const list = String((prefs && prefs.excluded != null) ? prefs.excluded : DEFAULT_PREFS.excluded).split(",");
  const n = String(name || "").toUpperCase();
  for (const w of list) { const k = w.trim().toUpperCase(); if (k && n.includes(k)) return k; }
  return "";
}