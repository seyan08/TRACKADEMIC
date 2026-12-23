/* Avatars and default settings. Part of Trackademic web. */

const AVATARS = [
  { id: "kitty", label: "Kitty", emoji: "🐱", bg: "#FFD1E0" }, { id: "bunny", label: "Bunny", emoji: "🐰", bg: "#D9F5E5" },
  { id: "froggy", label: "Froggy", emoji: "🐸", bg: "#BFF3D5" }, { id: "bear", label: "Bear", emoji: "🐻", bg: "#FFE3EC" },
  { id: "berry", label: "Strawberry", emoji: "🍓", bg: "#D9F5E5" }, { id: "avocado", label: "Avocado", emoji: "🥑", bg: "#FFE3EC" },
  { id: "blossom", label: "Blossom", emoji: "🌸", bg: "#D9F5E5" }, { id: "chick", label: "Chick", emoji: "🐥", bg: "#FFD1E0" }
];
const DEFAULT_PREFS = { dark: false, formulaType: "DEFAULT", base: "37.5", mult: "0.625", avatar: "", residency: false, load: false };
const RESTORE_MS = 30 * 24 * 60 * 60 * 1000;