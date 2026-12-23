/* Loading and saving courses. Part of Trackademic web. */

/* data wiring */
function startStore(store, user) {
  state.store = store; state.user = user; state.courses = []; state.prefs = { ...DEFAULT_PREFS }; state.prefsReady = false;
  state.tab = "home"; resetForm(); state.project = [{ name: "", score: "", total: "", weight: "" }];
  let first = true;
  store.subscribe(list => {
    state.courses = list;
    if (first) { first = false; purgeExpired(); }
    if (state.form.term < 0) state.form.term = Terms.latest(state.active);
    if (document.activeElement && document.activeElement.dataset && document.activeElement.dataset.pref) return; /* do not redraw while typing in a setting */
    render();
  }, (p, pending) => {
    if (!pending) state.prefsReady = true;
    const typing = document.activeElement && document.activeElement.dataset && document.activeElement.dataset.pref;
    const mine = typing ? state.prefs[document.activeElement.dataset.pref] : null;
    state.prefs = { ...DEFAULT_PREFS, ...p };
    if (typing) { state.prefs[typing] = mine; return; } /* do not redraw while the person is typing in a setting */
    render();
  },
  err => { toast("Could not load your data: " + (err && err.code === "permission-denied" ? "check the Firestore rules." : (err && err.message) || "unknown error")); });
  render();
}
function purgeExpired() {
  for (const c of state.courses) if (c.deletedAt > 0 && Date.now() - c.deletedAt > RESTORE_MS) state.store.deleteCourse(c.id).catch(() => {});
}
function resetForm(ok = "") {
  state.form = { editId: null, name: "", units: 3, term: Terms.latest(state.active), status: "GRADED", grade: "", error: "", ok };
}

async function saveCourse() {
  const f = state.form, name = normalizeName(f.name);
  const fail = m => { f.error = m; f.ok = ""; $("#formMsg").innerHTML = formMsg(state); };
  if (!name) return fail("Enter a course name.");
  const skipped = excludedMatch(name, state.prefs);
  if (skipped) return fail(`${skipped} courses are not included in your GWA. You can change this list in Settings.`);
  if (state.active.some(c => c.name === name && c.id !== f.editId)) return fail(`${name} is already in your list. Tap it below to edit its grade instead.`);
  let grade = null;
  if (f.status === "GRADED") {
    grade = parseFloat(String(f.grade).trim());
    if (isNaN(grade) || !GradeScale.isValid(grade)) return fail("Use a grade from the grading system: 1.00, 1.25, 1.50, 1.75, 2.00, 2.25, 2.50, 2.75, 3.00 or 5.00.");
  }
  const data = { name, units: f.units, grade, status: f.status, term: f.term < 0 ? Term.DEFAULT : f.term, deletedAt: 0 };
  const updating = !!f.editId;
  try {
    if (updating) await state.store.updateCourse(f.editId, data); else await state.store.addCourse(data);
    resetForm((updating ? "Updated " : "Saved ") + name);
    rerender();
  } catch (e) { fail("Could not save: " + (e.message || e)); }
}