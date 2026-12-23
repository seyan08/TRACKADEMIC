/* Click, input and change listeners. Part of Trackademic web. */

document.addEventListener("click", e => {
  const el = e.target.closest("[data-action]"); if (!el) return;
  const fn = actions[el.dataset.action]; if (fn) fn(el, e);
});
document.addEventListener("input", e => {
  const t = e.target;
  if (t.dataset.input === "name") { state.form.name = t.value; state.form.error = ""; state.form.ok = ""; $("#formMsg").innerHTML = formMsg(state); }
  else if (t.dataset.input === "grade") { state.form.grade = t.value; state.form.error = ""; $("#formMsg").innerHTML = formMsg(state); }
  else if (t.dataset.row != null) { state.project[Number(t.dataset.row)][t.dataset.field] = t.value; updateProject(); }
  else if (t.dataset.pol) {
    const d = state.polDraft; if (!d) return;
    const parts = t.dataset.pol.split(".");
    if (parts[0] === "t") d.tiers[Number(parts[1])][parts[2]] = t.value;
    else if (parts[0] === "e") d.extras[Number(parts[1])][parts[2]] = t.value;
    else d[parts[0]] = t.value;
  }
  else if (t.dataset.pref) {
    state.store.savePrefs({ [t.dataset.pref]: t.value });
    state.prefs[t.dataset.pref] = t.value;
    const pv = $("#customPreview"); if (pv) pv.textContent = makeFormula("CUSTOM", state.prefs.base, state.prefs.mult).describe;
  }
});
document.addEventListener("change", e => {
  if (e.target.dataset.change === "term") state.form.term = Number(e.target.value);
  else if (e.target.dataset.change === "photo") importPhoto(e.target.files && e.target.files[0]);
});