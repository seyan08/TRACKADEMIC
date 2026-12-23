/* Main screens (Home, Grades, Honors, Terms, Project, Settings). Part of Trackademic web. */

/* 5. Views -------------------------------------------------------------- */
const Views = {
  home(s) {
    const active = s.active, h = Honors.evaluate(active, s.prefs);
    const fill = h.gwa === 0 ? 0 : Math.max(0, Math.min(1, (5 - h.gwa) / 4));
    const C = 2 * Math.PI * 52, recent = active.slice(-3).reverse();
    return `
    <div class="row">
      <div class="logo">${ICONS.cap}</div>
      <div class="grow"><div class="brandname">Trackademic</div><div class="tag">Know your standing. Plan your success.</div></div>
      <button class="avatar-btn" data-action="goto" data-tab="settings" aria-label="Open settings" style="background:none;padding:0">${avatarHtml(s.user, s.prefs)}</button>
    </div>
    <div class="grid2 mt20">
      <div>
        <div class="hero">
          <div class="row">
            <div class="grow">
              <div class="label">Current GWA</div>
              <div class="big">${h.hasData ? f3(h.gwa) : "—"}</div>
              <span class="pill mt12" style="background:var(--mintPale);color:var(--onMint);background:#BFF3D5;color:#0F3D2A">${esc(h.shortName)}</span>
            </div>
            <div style="position:relative;width:116px;height:116px;flex-shrink:0">
              <svg viewBox="0 0 120 120" width="116" height="116" style="transform:rotate(-90deg)">
                <circle cx="60" cy="60" r="52" fill="none" stroke="#A81C4E" stroke-width="12"/>
                <circle cx="60" cy="60" r="52" fill="none" stroke="#6FE3A0" stroke-width="12" stroke-linecap="round" stroke-dasharray="${C}" stroke-dashoffset="${C * (1 - fill)}"/>
              </svg>
              <div style="position:absolute;inset:0;display:grid;place-content:center;text-align:center">
                <div class="display" style="font-size:26px;line-height:1">${Gwa.gradedUnits(active)}</div>
                <div style="font-size:12px;color:#FFE3EC">units</div>
              </div>
            </div>
          </div>
        </div>
        <div class="alert mint mt16">${esc(h.nextLine)}</div>
      </div>
      <div>
        <div class="tiles mt16 desk-top0">
          <button class="tile" data-action="goto" data-tab="grades"><span class="ic p">${ICONS.plus}</span>Add grades</button>
          <button class="tile" data-action="goto" data-tab="honors"><span class="ic g">${ICONS.honors}</span>Latin honors</button>
          <button class="tile" data-action="goto" data-tab="project"><span class="ic p">${ICONS.calc}</span>Project grade</button>
        </div>
        <h2 class="section mt20">Recent courses</h2>
        <div class="mt12">
          ${recent.length ? recent.map(c => courseCard(c, false, null)).join("") : `<div class="alert plain">No grades yet. Add your first course.</div>`}
        </div>
      </div>
    </div>`;
  },

  grades(s) {
    const f = s.form, active = s.active, trash = s.trash;
    const now = Date.now();
    return `
    <h1 class="title">${f.editId ? "Update grade" : "Add grades"}</h1>
    <div class="grid2 mt16">
      <div>
        <div class="card">
          <div class="label">Course name</div>
          <input class="input mt8" id="fName" data-input="name" placeholder="e.g. MATH 101" value="${esc(f.name)}" autocomplete="off" autocapitalize="characters">
          <div class="row mt16">
            <div class="label grow">Units</div>
            <button class="round" data-action="units" data-d="-1" aria-label="Fewer units">${ICONS.minus}</button>
            <div class="units" id="fUnits">${f.units}</div>
            <button class="round green" data-action="units" data-d="1" aria-label="More units">${ICONS.plus}</button>
          </div>
          <div class="label mt16">Term</div>
          <select class="input mt8" data-change="term">
            <option value="0" ${f.term === 0 ? "selected" : ""}>No term</option>
            ${Term.all().map(t => `<option value="${t}" ${f.term === t ? "selected" : ""}>${esc(Term.label(t))}</option>`).join("")}
          </select>
          <div class="label mt16">Status</div>
          <div class="seg mt8">
            ${[["GRADED", "Graded"], ["INC", "Incomplete"], ["DROPPED", "Dropped"]].map(([k, l]) => `<button class="${f.status === k ? "on" : ""}" data-action="status" data-v="${k}">${l}</button>`).join("")}
          </div>
          <div class="${f.status === "GRADED" ? "" : "hidden"} mt16" id="gradeBox">
            <div class="label">Grade</div>
            <input class="input mt8" id="fGrade" data-input="grade" inputmode="decimal" placeholder="e.g. 1.25" value="${esc(f.grade)}" autocomplete="off">
            <div class="chips mt8">${VALID_GRADES.map(g => `<button data-action="pickgrade" data-v="${f2(g)}">${f2(g)}</button>`).join("")}</div>
          </div>
          <div id="formMsg">${formMsg(s)}</div>
          <button class="btn mt16" data-action="save">${f.editId ? "Update grade" : "Save grade"}</button>
          ${f.editId ? `<button class="btn text" data-action="cancel">Cancel editing</button>` : ""}
        </div>
        <button class="btn green mt16" data-action="goto" data-tab="terms">${ICONS.terms} Terms and GWA trend</button>
      </div>
      <div>
        <div class="row spread" style="align-items:flex-end"><h2 class="section">Your courses</h2><span class="body">Tap a course to edit</span></div>
        <div class="mt12">
          ${active.length ? active.map(c => courseCard(c, true, f.editId)).join("") : `<div class="alert plain">No grades recorded yet.</div>`}
        </div>
        <button class="btn mint mt8" data-action="bin">${ICONS.trash} Recently deleted (${trash.length})</button>
        <div class="${s.binOpen ? "" : "hidden"} mt16">
          <div class="body">Deleted grades stay here for 30 days. After that they are removed for good.</div>
          ${s.binMsg ? `<div class="alert mint mt8">${esc(s.binMsg)}</div>` : ""}
          ${trash.length ? "" : `<div class="alert plain mt8">Nothing deleted recently.</div>`}
          <div class="mt8">
            ${trash.map(c => {
              const days = Math.floor((now - c.deletedAt) / 86400000), left = Math.max(1, 30 - days);
              return `<div class="course" style="cursor:default">
                <div class="grow"><div class="name">${esc(c.name)}</div>
                <div class="meta">${gradeText(c)} · deleted ${days === 0 ? "today" : days + (days === 1 ? " day ago" : " days ago")}</div>
                <div class="meta" style="color:${left <= 7 ? "var(--pinkText)" : "var(--muted)"};font-weight:700">${left} ${left === 1 ? "day" : "days"} left to restore</div></div>
                <button class="btn mint auto" style="min-height:40px;padding:0 14px;font-size:14px" data-action="restore" data-id="${esc(c.id)}">Restore</button>
                <button class="iconbtn" data-action="forever" data-id="${esc(c.id)}" aria-label="Delete forever">${ICONS.close}</button></div>`;
            }).join("")}
          </div>
        </div>
      </div>
    </div>`;
  },

  terms(s) {
    const terms = Terms.group(s.active), graded = terms.filter(t => t.hasGwa), loose = Terms.unassigned(s.active);
    const n = graded.length;
    const change = n >= 2 ? graded[n - 2].gwa - graded[n - 1].gwa : null;
    const trend = change == null ? "NOT_ENOUGH" : Terms.trendOf(change);
    let head, headColor = "var(--ink)", note;
    if (trend === "IMPROVING") { head = "You're improving"; headColor = "var(--green)"; note = `Your latest term is ${f3(change)} better than the one before.`; }
    else if (trend === "DECLINING") { head = "Your GWA slipped"; headColor = "var(--pinkText)"; note = `Your latest term is ${f3(-change)} worse than the one before. You can bring it back up.`; }
    else if (trend === "STEADY") { head = "Holding steady"; note = "Your last two terms are about the same."; }
    else { head = n ? "One term so far" : "No trend yet"; note = "Grade courses in at least two terms to see if you're improving."; }
    if (n > 2) note += ` Since ${graded[0].label}: ${f3(graded[0].gwa)} to ${f3(graded[n - 1].gwa)}.`;
    let prev = null;
    const sections = terms.map(t => {
      let delta = "";
      if (t.hasGwa && prev) {
        const ch = prev.gwa - t.gwa, tr = Terms.trendOf(ch);
        delta = tr === "IMPROVING" ? `<span style="color:var(--green)">▲ ${f3(ch)} better</span>`
          : tr === "DECLINING" ? `<span style="color:var(--pinkText)">▼ ${f3(-ch)} worse</span>` : `<span style="color:var(--muted)">● same</span>`;
      }
      if (t.hasGwa) prev = t;
      return `<div class="mt24">
        <div class="row"><div class="grow"><h2 class="section">${esc(t.label)}</h2><div class="body" style="font-size:12px">${t.courses.length} ${t.courses.length === 1 ? "course" : "courses"} · ${t.units} units</div></div>
        <div style="text-align:right"><span class="gtag ${t.hasGwa ? (t.gwa <= 1.75 ? "g-top" : "g-mid") : ""}" style="${t.hasGwa ? "" : "background:var(--card);color:var(--muted)"}">${t.hasGwa ? f3(t.gwa) : "No GWA"}</span>
        <div style="font-size:12px;font-weight:700;margin-top:4px">${delta}</div></div></div>
        <div class="mt12">${t.courses.map(c => courseCard(c, false, null, "term")).join("")}</div></div>`;
    }).join("");
    return `
    <h1 class="title">Terms</h1>
    <div class="card mt16">
      <div class="label">GWA trend</div>
      <h2 class="section mt8" style="color:${headColor}">${head}</h2>
      <div class="body mt8">${esc(note)}</div>
      ${n ? `<div class="mt12">${trendChart(graded)}</div><div class="body" style="font-size:12px">Lower GWA is better, so the line goes up when you improve.</div>` : ""}
    </div>
    ${terms.length ? "" : `<div class="alert plain mt16">No terms yet. Pick a term when you add a grade, or tap a course below to give it one.</div>`}
    ${sections}
    ${loose.length ? `<div class="mt24"><h2 class="section">No term yet</h2><div class="body">Tap a course to put it in a term. These are not on the chart yet.</div><div class="mt12">${loose.map(c => courseCard(c, false, null, "term")).join("")}</div></div>` : ""}`;
  },

  honors(s) {
    if (s.polDraft) return polEditor(s);
    const h = Honors.evaluate(s.active, s.prefs), tiers = h.tiers, custom = Policy.isCustom(s.prefs);
    const scaleMax = Math.max(3, tiers[tiers.length - 1].maxGwa + 0.5);
    const pct = v => Math.max(0, Math.min(1, (v - 1) / (scaleMax - 1))) * 100;
    const colors = ["#1E7A4F", "#2A8F5E", "#6FE3A0", "#9CEBBF", "#BFF3D5"];
    let prev = 1, segs = "";
    tiers.forEach((t, i) => { segs += `<div style="width:${Math.max(0, pct(t.maxGwa) - pct(prev))}%;background:${colors[Math.min(i, colors.length - 1)]}"></div>`; prev = Math.max(prev, t.maxGwa); });
    segs += `<div style="width:${Math.max(0, 100 - pct(prev))}%;background:#FFD1E0"></div>`;
    const ticks = [[1, "0"], ...tiers.map(t => [t.maxGwa, "-50%"]), [scaleMax, "-100%"]];
    return `
    <h1 class="title">Latin honors</h1>
    <div class="card mt16"><div class="row" style="gap:12px;flex-wrap:wrap">
      <div class="grow" style="min-width:200px"><div style="font-weight:700">${custom ? "Your school's rules" : "Default rules"}</div>
        <div class="body" style="font-size:13px">${custom ? "The levels and requirements below are the ones you set." : "Common rules for Philippine universities. Schools differ, so edit them to match your student handbook."}</div></div>
      <button class="btn soft auto" style="min-height:40px;padding:0 16px;font-size:14px" data-action="poledit">Edit school rules</button></div></div>
    <div class="card mt16">
      <h2 class="section">${esc(h.headline)}</h2>
      <div class="body mt8">${esc(h.subline)}</div>
      ${h.hasData ? `<div style="position:relative;margin-top:44px">
        <span class="marker" style="left:${pct(h.gwa)}%">${f3(h.gwa)}</span>
        <div class="scale" style="margin-top:0">${segs}</div>
        <div style="position:relative;height:18px;margin-top:6px;color:var(--muted);font-size:11px">
          ${ticks.map(([v, tx]) => `<span style="position:absolute;left:${pct(v)}%;transform:translateX(${tx})">${f2(v)}</span>`).join("")}
        </div></div>` : ""}
    </div>
    <div class="grid2 mt20">
      <div><h2 class="section">Honors levels</h2><div class="mt12">
        ${tiers.map((t, i) => {
          const here = h.clean && h.tier === t;
          const lower = h.tier && h.clean && tiers.indexOf(h.tier) < i;
          const lo = i === 0 ? 1 : tiers[i - 1].maxGwa + 0.01;
          const tagCls = here ? "background:var(--green);color:#fff" : "background:var(--pinkSoft);color:var(--onPink)";
          return `<div class="tier ${here ? "here" : ""}"><div class="grow"><div style="font-weight:700">${esc(t.title)}</div><div class="body" style="font-size:13px">GWA ${f2(lo)} – ${f2(t.maxGwa)} · lowest grade ${f2(t.maxLow)}</div></div><span class="pill" style="${tagCls}">${here ? "You are here" : lower ? "Lower tier" : "Aim higher"}</span></div>`;
        }).join("")}
      </div></div>
      <div><h2 class="section">Requirements</h2><div class="card mt12" style="padding:6px 18px">
        ${h.reqs.map(r => {
          const tag = r.status === "MET" ? ["Met", "background:var(--green);color:#fff"] : r.status === "NOT_MET" ? ["Not met", "background:var(--pink);color:#fff"] : ["Confirm", "background:var(--pinkSoft);color:var(--onPink)"];
          return `<div class="req"><div class="row"><div class="grow" style="font-weight:700">${esc(r.label)}</div><span class="pill" style="${tag[1]}">${tag[0]}</span></div>
            ${r.detail ? `<div class="body mt8" style="font-size:13px">${esc(r.detail)}</div>` : ""}
            ${r.toggle ? `<div class="row mt12"><div class="grow" style="font-size:14px;font-weight:500">I meet this requirement</div><button class="switch ${r.status === "MET" ? "on" : ""}" data-action="okx" data-id="${esc(r.toggle)}" role="switch" aria-checked="${r.status === "MET"}" aria-label="I meet the ${esc(r.label)} requirement"></button></div>` : ""}</div>`;
        }).join("")}
      </div></div>
    </div>`;
  },

  project(s) {
    const p = s.prefs, formula = makeFormula(p.formulaType, p.base, p.mult);
    const rows = s.project;
    return `
    <h1 class="title">Project grade</h1>
    <div class="grid2 mt16">
      <div>
        <div class="card" style="padding:22px">
          <div class="label">Predicted grade</div>
          <div class="display mt8" id="pGrade" style="font-size:54px;line-height:1;color:var(--pinkText)">—</div>
          <span class="pill mt12" id="pLabel" style="background:var(--mintPale);color:#0B3A20;background:#BFF3D5">No score yet</span>
          <div class="row mt16" style="gap:10px">
            <div class="grow card" style="background:var(--mint);box-shadow:none;padding:12px"><div class="label">Raw</div><div class="display mt8" id="pRaw" style="font-size:22px;color:var(--onMint)">—</div></div>
            <div class="grow card ${formula.transmutes ? "" : "hidden"}" id="pTransBox" style="background:var(--pinkSoft);box-shadow:none;padding:12px"><div class="label">Transmuted</div><div class="display mt8" id="pTrans" style="font-size:22px;color:var(--onPink)">—</div></div>
          </div>
          <div class="body mt12 ${formula.transmutes ? "" : "hidden"}" id="pNote">${esc(formula.describe)}</div>
          <button class="btn text auto" style="padding:0;min-height:36px" data-action="goto" data-tab="settings">Change formula</button>
        </div>
        <button class="btn mint mt16" data-action="table">${s.tableOpen ? "Hide grading table" : "Show grading table"}</button>
        <div class="${s.tableOpen ? "" : "hidden"} mt12 card" id="pTable" style="padding:12px"></div>
      </div>
      <div>
        <div class="row spread"><h2 class="section">Scores</h2><button class="btn soft auto" style="min-height:40px;padding:0 14px;font-size:14px" data-action="addrow">${ICONS.plus} Add row</button></div>
        <div class="card mt12">
          <div class="comp-head"><span class="label">Name</span><span class="label" style="text-align:center">Score</span><span class="label" style="text-align:center">Total</span><span class="label" style="text-align:center">Weight</span><span></span></div>
          ${rows.map((r, i) => `<div class="comp">
            <input class="input" data-row="${i}" data-field="name" placeholder="Quiz" value="${esc(r.name)}">
            <input class="input" data-row="${i}" data-field="score" inputmode="decimal" placeholder="0" value="${esc(r.score)}">
            <input class="input" data-row="${i}" data-field="total" inputmode="decimal" placeholder="100" value="${esc(r.total)}">
            <input class="input" data-row="${i}" data-field="weight" inputmode="decimal" placeholder="%" value="${esc(r.weight)}">
            <button class="iconbtn" data-action="delrow" data-i="${i}" aria-label="Remove row">${ICONS.close}</button></div>`).join("")}
          <div class="body" style="font-size:12px">Weights can add up to any number. The grade uses the weights you entered.</div>
        </div>
      </div>
    </div>`;
  },

  settings(s) {
    const p = s.prefs;
    const tab = s.setTab === "account" ? "account" : "general";
    return `
    <h1 class="title">Settings</h1>
    <div style="display:flex;gap:6px;margin-top:16px;max-width:420px">
      <button class="btn ${tab === "general" ? "" : "soft"}" style="flex:1" data-action="settab" data-v="general">General</button>
      <button class="btn ${tab === "account" ? "" : "soft"}" style="flex:1" data-action="settab" data-v="account">Account</button>
    </div>
    ${tab === "account" ? accountPanel(s) : `<div class="grid2 mt16">
      <div>
        <div class="card"><div class="row" style="gap:16px">${avatarHtml(s.user, p, true)}
          <div class="grow"><div style="font-weight:700;font-size:18px">${esc(s.user.name)}</div><div class="body">${esc(s.user.email || "Guest · saved only in this browser")}</div></div></div>
          <button class="btn mint mt16" data-action="avatars">${s.avatarOpen ? "Hide avatars" : "Choose a new avatar"}</button>
          <div class="mt12" style="display:flex;flex-direction:column;gap:12px"><button class="btn soft" data-action="photopick">Upload a photo</button>${p.photo ? `<button class="btn soft" data-action="photoremove">Remove photo</button>` : ""}</div>
          <input type="file" id="photoInput" accept="image/*" class="hidden" data-change="photo">
          <div class="${s.avatarOpen ? "" : "hidden"} mt16"><div class="avgrid">
            ${AVATARS.map(a => `<button class="${p.avatar === a.id ? "on" : ""}" style="background:${a.bg}" data-action="avatar" data-id="${a.id}" aria-label="${a.label}">${a.emoji}</button>`).join("")}
            <button class="none ${p.avatar ? "" : "on"}" data-action="avatar" data-id="">${s.user.photoURL ? "Google photo" : "Initial"}</button>
          </div></div>
        </div>
        <div class="card mt16"><div class="row"><div class="grow"><div style="font-weight:700">Dark mode</div><div class="body">Easier on the eyes at night.</div></div>
          <button class="switch ${p.dark ? "on" : ""}" data-action="dark" role="switch" aria-checked="${!!p.dark}" aria-label="Dark mode"></button></div></div>
      </div>
      <div>
        <h2 class="section">Transmuted grade formula</h2>
        <div class="body mt8">Schools use different formulas. Pick yours, or show only the raw grade.</div>
        <div class="mt12">
          ${[["DEFAULT", "Default", "37.5 + (raw % × 0.625)"], ["CUSTOM", "My school's formula", "base + (raw % × multiplier)"], ["RAW", "Raw grade only", "No transmutation"]].map(([k, l, d]) =>
            `<button class="radio ${p.formulaType === k ? "on" : ""}" data-action="formula" data-v="${k}"><span class="dot"></span><span><div style="font-weight:700">${l}</div><div class="body" style="font-size:13px">${d}</div></span></button>`).join("")}
        </div>
        <div class="${p.formulaType === "CUSTOM" ? "" : "hidden"} card mt8">
          <div class="row" style="gap:10px"><div class="grow"><div class="label">Base</div><input class="input mt8" data-pref="base" inputmode="decimal" value="${esc(p.base)}"></div>
          <div class="grow"><div class="label">Multiplier</div><input class="input mt8" data-pref="mult" inputmode="decimal" value="${esc(p.mult)}"></div></div>
          <div class="body mt12" id="customPreview">${esc(makeFormula("CUSTOM", p.base, p.mult).describe)}</div>
        </div>
      </div>
    </div>`}`;
  }
};