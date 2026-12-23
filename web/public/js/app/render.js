/* Rendering. Part of Trackademic web. */

function render() {
  if (!state.user) return renderAuth();
  if (state.prefsReady && !state.prefs.rulesAsked && !Policy.isCustom(state.prefs) && !state.polDraft) return renderRulesPrompt();
  applyTheme();
  const tab = state.tab;
  const navBtn = n => `<button class="nav ${tab === n.id ? "on" : ""}" data-action="goto" data-tab="${n.id}" ${tab === n.id ? 'aria-current="page"' : ""}>${ICONS[n.icon]}<span>${n.label}</span></button>`;
  app.innerHTML = `
  <div class="shell">
    <aside class="side">
      <div class="brand"><div class="logo">${ICONS.cap}</div><div class="brandname" style="font-size:22px">Trackademic</div></div>
      ${NAV.map(navBtn).join("")}
      <div style="flex:1"></div>
      <button class="nav ${tab === "settings" ? "on" : ""}" data-action="goto" data-tab="settings" style="gap:12px">${avatarHtml(state.user, state.prefs).replace('class="avatar"', 'class="avatar" style="width:28px;height:28px;font-size:15px"')}<span>${esc(state.user.name.split(" ")[0] || "Settings")}</span></button>
    </aside>
    <main id="view">${Views[tab](state)}</main>
  </div>
  <nav class="bottom">${NAV.map(navBtn).join("")}</nav>`;
  if (tab === "project") updateProject();
}
function rerender() {
  const active = document.activeElement, id = active && active.id, field = active && active.dataset && active.dataset.field, row = active && active.dataset && active.dataset.row;
  const scroll = window.scrollY;
  render();
  window.scrollTo(0, scroll);
  if (id && $("#" + id)) { const el = $("#" + id); el.focus(); try { el.setSelectionRange(el.value.length, el.value.length); } catch { /* not a text field */ } }
  else if (field != null && row != null) { const el = $(`[data-row="${row}"][data-field="${field}"]`); if (el) el.focus(); }
}

function updateProject() {
  const p = state.prefs, formula = makeFormula(p.formulaType, p.base, p.mult), raw = Project.rawPercent(state.project);
  let res = null;
  if (raw != null) res = GradeScale.evaluate(formula.apply(raw));
  const g = $("#pGrade"); if (!g) return;
  g.textContent = res ? res.text : "—";
  g.style.fontSize = res && res.remedial ? "30px" : "54px";
  $("#pLabel").textContent = res ? res.label : "No score yet";
  $("#pRaw").textContent = raw != null ? f2(raw) + "%" : "—";
  $("#pTrans").textContent = raw != null ? f2(formula.apply(raw)) + "%" : "—";
  const tbl = $("#pTable");
  if (tbl && state.tableOpen) {
    const hit = b => res && !res.remedial && res.grade === b.grade;
    tbl.innerHTML = `<div class="tablerow head"><span>RATING</span><span>GRADE</span><span>PERCENT</span></div>` +
      BANDS.map(b => `<div class="tablerow ${hit(b) ? "hit" : ""}"><span>${b.label}</span><span>${f2(b.grade)}</span><span>${b.range}</span></div>`).join("") +
      `<div class="tablerow ${res && res.remedial ? "hit" : ""}"><span>Remedial</span><span>3.00 / 5.00</span><span>70 – 74</span></div>` +
      `<div class="tablerow ${res && !res.remedial && res.grade === 5 ? "hit" : ""}"><span>Failure</span><span>5.00</span><span>Below 70</span></div>` +
      `<div class="tablerow"><span>Incomplete</span><span>INC</span><span>—</span></div>` +
      `<div class="body" style="font-size:12px;padding:10px 12px 0">A computed grade of 70 to 74 gets a remedial activity: the final grade is either passing (3.00) or failure (5.00).</div>`;
  }
}