/* App state, toast and theme. Part of Trackademic web. */

/* 6. App ---------------------------------------------------------------- */
const state = {
  user: null, store: null, courses: [], prefs: { ...DEFAULT_PREFS }, tab: "home",
  form: { editId: null, name: "", units: 3, term: -1, status: "GRADED", grade: "", error: "", ok: "" },
  project: [{ name: "", score: "", total: "", weight: "" }],
  binOpen: false, binMsg: "", tableOpen: false, avatarOpen: false, authError: "", authMode: "in", authForm: { name: "", email: "" }, pendingUser: null, firebase: null, polDraft: null, polError: "", delOpen: false, delError: "", delBusy: false, pwOpen: false, pwError: "", pwBusy: false, pwDone: false, setTab: "general", lnkOpen: false, lnkError: "", lnkBusy: false
};
Object.defineProperty(state, "active", { get() { return this.courses.filter(c => !c.deletedAt).sort((a, b) => (a.createdAt || 0) - (b.createdAt || 0)); } });
Object.defineProperty(state, "trash", { get() { return this.courses.filter(c => c.deletedAt > 0 && Date.now() - c.deletedAt <= RESTORE_MS).sort((a, b) => b.deletedAt - a.deletedAt); } });

const app = $("#app");
let toastTimer;
function toast(msg) {
  document.querySelectorAll(".toast").forEach(t => t.remove());
  const t = document.createElement("div"); t.className = "toast"; t.textContent = msg; document.body.appendChild(t);
  clearTimeout(toastTimer); toastTimer = setTimeout(() => t.remove(), 3500);
}
function applyTheme() {
  const dark = state.user ? !!state.prefs.dark : (localStorage.getItem("trackademic_dark") === "1" || window.matchMedia("(prefers-color-scheme: dark)").matches);
  document.documentElement.dataset.theme = dark ? "dark" : "light";
}