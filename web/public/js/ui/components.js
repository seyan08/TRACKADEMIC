/* School rules editor, course card and trend chart. Part of Trackademic web. */

/** The "School rules" editor on the Honors tab. Inputs update the draft directly, so typing is never lost. */
function polEditor(s) {
  const d = s.polDraft;
  const rule = (key, label, note) => `<div class="req"><div class="row"><div class="grow"><div style="font-weight:700">${label}</div><div class="body" style="font-size:13px">${note}</div></div>
    <button class="switch ${d[key] ? "on" : ""}" data-action="polrule" data-key="${key}" role="switch" aria-checked="${!!d[key]}" aria-label="${label}"></button></div></div>`;
  return `
  <h1 class="title">School rules</h1>
  <div class="body mt8">Latin honors rules differ by school. Enter the ones from your student handbook and the app will use them to check your standing.</div>
  <div class="grid2 mt16">
    <div>
      <div class="card"><h2 class="section">Honors levels</h2>
        <div class="body mt8" style="font-size:13px">A student reaches a level when the GWA is at or below its limit and no grade is worse than the lowest allowed. 1.00 is the best grade.</div>
        ${d.tiers.map((t, i) => `<div class="req">
          <div class="label">Level name</div><input class="input mt8" data-pol="t.${i}.title" value="${esc(t.title)}" placeholder="Cum laude">
          <div class="row mt12" style="gap:10px;align-items:flex-end">
            <div class="grow"><div class="label">GWA up to</div><input class="input mt8" data-pol="t.${i}.maxGwa" inputmode="decimal" value="${esc(t.maxGwa)}" placeholder="1.75"></div>
            <div class="grow"><div class="label">Lowest grade allowed</div><input class="input mt8" data-pol="t.${i}.maxLow" inputmode="decimal" value="${esc(t.maxLow)}" placeholder="2.50"></div></div>
          ${d.tiers.length > 1 ? `<button class="btn text auto" style="padding:0" data-action="poldeltier" data-i="${i}">Remove this level</button>` : ""}</div>`).join("")}
        <button class="btn mint mt8" data-action="poladdtier">Add a level</button>
      </div>
    </div>
    <div>
      <div class="card" style="padding:6px 18px"><h2 class="section" style="padding-top:12px">Grade rules</h2>
        ${rule("noFailing", "No failing grade", "A failing grade makes a student ineligible.")}
        <div class="req"><div class="label">A grade counts as failing at</div><input class="input mt8" data-pol="failAt" inputmode="decimal" value="${esc(d.failAt)}" placeholder="5.00"><div class="body mt8" style="font-size:13px">This grade or any worse grade is failing. Most schools use 5.00.</div></div>
        ${rule("noInc", "No incomplete grade", "A course marked INC makes a student ineligible.")}
        ${rule("noDropped", "No dropped subject", "A dropped course makes a student ineligible.")}
      </div>
      <div class="card mt16"><h2 class="section">Courses not counted in GWA</h2>
        <div class="body mt8" style="font-size:13px">Any course whose name has one of these words is left out of your GWA. Separate words with commas.</div>
        <input class="input mt12" data-pol="excl" placeholder="NSTP, PATHFIT" autocomplete="off" value="${esc(d.excl)}">
      </div>
      <div class="card mt16"><h2 class="section">Other requirements</h2>
        <div class="body mt8" style="font-size:13px">Things the app cannot check by itself, such as residency or load. The student confirms each one on the Honors page.</div>
        ${d.extras.map((x, i) => `<div class="req">
          <div class="label">Requirement</div><input class="input mt8" data-pol="e.${i}.label" value="${esc(x.label)}" placeholder="Residency">
          <div class="label mt12">Description (optional)</div><input class="input mt8" data-pol="e.${i}.detail" value="${esc(x.detail)}" placeholder="What the student must have done">
          <button class="btn text auto" style="padding:0" data-action="poldelextra" data-i="${i}">Remove this requirement</button></div>`).join("")}
        <button class="btn mint mt8" data-action="poladdextra">Add a requirement</button>
      </div>
    </div>
  </div>
  ${s.polError ? `<div class="alert pink mt16" role="alert">${esc(s.polError)}</div>` : ""}
  <div class="row mt16" style="gap:10px;flex-wrap:wrap">
    <button class="btn" style="flex:1;min-width:160px" data-action="polsave">Save school rules</button>
    <button class="btn soft" style="flex:1;min-width:160px" data-action="polreset">Reset to default</button>
    <button class="btn text auto" data-action="polcancel">Cancel</button>
  </div>`;
}

function courseCard(c, deletable, editId, mode) {
  return `<div class="course ${editId === c.id ? "editing" : ""}" data-action="${mode === "term" ? "pickterm" : deletable ? "edit" : "noop"}" data-id="${esc(c.id)}" ${deletable || mode ? 'style="cursor:pointer"' : 'style="cursor:default"'}>
    <div class="grow"><div class="name">${esc(c.name)}</div><div class="meta">${c.units} units · ${esc(describeCourse(c))}</div></div>
    <span class="gtag ${gradeClass(c)}">${gradeText(c)}</span>
    ${deletable ? `<button class="iconbtn" data-action="delete" data-id="${esc(c.id)}" aria-label="Delete course">${ICONS.trash}</button>` : `<span style="width:8px"></span>`}</div>`;
}

function formMsg(s) {
  const f = s.form;
  let msg = f.error;
  if (!msg) {
    const n = normalizeName(f.name);
    if (n && s.active.some(c => c.name === n && c.id !== f.editId)) msg = `${n} is already in your list. Tap it below to edit its grade instead.`;
  }
  return (msg ? `<div class="alert pink mt16">${esc(msg)}</div>` : "") + (f.ok ? `<div class="alert mint mt16">${esc(f.ok)}</div>` : "");
}

/** SVG line chart. Lower GWA is better, so the axis is flipped: the line goes up when you improve. */
function trendChart(graded) {
  const W = 600, H = 240, L = 46, R = 22, T = 30, B = 36, pw = W - L - R, ph = H - T - B;
  const vals = graded.map(t => t.gwa);
  const min = Math.min(...vals), max = Math.max(...vals);
  let top = Math.max(1, Math.floor((min - 0.1) * 4) / 4), bottom = Math.min(5, Math.ceil((max + 0.1) * 4) / 4);
  if (bottom - top < 0.5) bottom = Math.min(5, top + 0.5);
  if (bottom - top < 0.5) top = bottom - 0.5;
  const n = graded.length, inset = 18;
  const xs = graded.map((_, i) => n === 1 ? L + pw / 2 : L + inset + (pw - 2 * inset) * i / (n - 1));
  const ys = vals.map(v => T + ph * (v - top) / (bottom - top));
  let out = `<svg viewBox="0 0 ${W} ${H}" width="100%" role="img" aria-label="GWA by term: ${graded.map(t => Term.short(t.term) + " " + f2(t.gwa)).join(", ")}">`;
  const step = (bottom - top) / 0.25 > 6 ? 0.5 : 0.25;
  for (let v = top; v <= bottom + 0.001; v += step) {
    const y = T + ph * (v - top) / (bottom - top);
    out += `<line x1="${L}" y1="${y}" x2="${W - R}" y2="${y}" stroke="var(--mint)" stroke-width="1.5"/><text x="2" y="${y + 4}" font-size="11" fill="var(--muted)">${f2(v)}</text>`;
  }
  if (n > 1) {
    const pts = xs.map((x, i) => `${x},${ys[i]}`).join(" ");
    out += `<polygon points="${xs[0]},${T + ph} ${pts} ${xs[n - 1]},${T + ph}" fill="var(--pinkText)" opacity=".12"/>`;
    out += `<polyline points="${pts}" fill="none" stroke="var(--pinkText)" stroke-width="3" stroke-linecap="round" stroke-linejoin="round"/>`;
  }
  graded.forEach((t, i) => {
    const last = i === n - 1;
    out += `<circle cx="${xs[i]}" cy="${ys[i]}" r="${last ? 8 : 7}" fill="${last ? "var(--green)" : "var(--pinkText)"}"/><circle cx="${xs[i]}" cy="${ys[i]}" r="${last ? 4.5 : 3.5}" fill="${last ? "var(--green)" : "var(--card)"}"/>`;
    if (n <= 7 || last) out += `<text x="${xs[i]}" y="${ys[i] - 13}" font-size="11" font-weight="700" text-anchor="middle" fill="var(--ink)">${f2(t.gwa)}</text>`;
    out += `<text x="${xs[i]}" y="${H - 10}" font-size="11" text-anchor="middle" fill="var(--muted)">${Term.short(t.term)}</text>`;
  });
  return out + "</svg>";
}

/** Shrinks a picked photo to a small square JPEG and saves it with the other settings (it also shows on the phone). */
function importPhoto(file) {
  if (!file) return;
  const img = new Image(), url = URL.createObjectURL(file);
  img.onload = () => {
    const size = 192, canvas = document.createElement("canvas");
    canvas.width = canvas.height = size;
    const side = Math.min(img.width, img.height);
    canvas.getContext("2d").drawImage(img, (img.width - side) / 2, (img.height - side) / 2, side, side, 0, 0, size, size);
    URL.revokeObjectURL(url);
    state.store.savePrefs({ photo: canvas.toDataURL("image/jpeg", 0.8), avatar: "" });
  };
  img.onerror = () => { URL.revokeObjectURL(url); toast("Could not use that photo. Try another one."); };
  img.src = url;
}

/** Shown once after an account is made: use the default school rules or enter your own. */
function renderRulesPrompt() {
  applyTheme();
  app.innerHTML = `
  <div class="auth"><div class="authcard">
    <div class="authhead"><div class="logo">${ICONS.cap}</div><h1>Set up your school rules</h1><p>Takes a minute, and you can change it anytime.</p></div>
    <div class="authbody">
      <div class="body" style="text-align:justify">Latin honors, grade requirements and which courses count in your GWA are different in every school. Use the common defaults, or enter the rules from your student handbook.</div>
      <button class="btn mt16" data-action="rulesdefault">Use default rules</button>
      <button class="btn mint mt12" data-action="rulescustom">Enter my school's rules</button>
      <div class="body mt12" style="font-size:12px">You can find this later under Honors, in Edit school rules.</div>
    </div></div></div>`;
}