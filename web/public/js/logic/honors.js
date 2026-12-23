/* Latin honors rules, the school policy and the honors check. Part of Trackademic web. */

/** Latin honors rules. Schools differ, so students can edit all of these. */
const DEFAULT_POLICY = {
  failAt: 5,
  noFailing: true, noInc: true, noDropped: true,
  tiers: [
    { id: "SUMMA", title: "Summa cum laude", maxGwa: 1.25, maxLow: 1.75 },
    { id: "MAGNA", title: "Magna cum laude", maxGwa: 1.5, maxLow: 2 },
    { id: "CUM", title: "Cum laude", maxGwa: 1.75, maxLow: 2.5 }
  ],
  extras: [
    { id: "residency", label: "Residency", detail: "Finished the required years or units in your school. Rules differ by school, so confirm yours." },
    { id: "load", label: "Regular load", detail: "Carried the regular load each term, as your school defines it." }
  ]
};

const Policy = {
  clone: p => JSON.parse(JSON.stringify(p)),
  /** The rules in use: the student's own, or the defaults. Missing or damaged data falls back safely. */
  get(prefs) {
    let p = null;
    try { p = prefs && prefs.policy ? JSON.parse(prefs.policy) : null; } catch { p = null; }
    if (!p || !Array.isArray(p.tiers) || !p.tiers.length) return Policy.clone(DEFAULT_POLICY);
    const num = (v, f) => (typeof v === "number" && isFinite(v) ? v : f);
    return {
      failAt: num(p.failAt, 5),
      noFailing: p.noFailing !== false, noInc: p.noInc !== false, noDropped: p.noDropped !== false,
      tiers: p.tiers.map((t, i) => ({ id: String(t.id || "t" + i), title: String(t.title || "Honors"), maxGwa: num(t.maxGwa, 1.75), maxLow: num(t.maxLow, 5) })),
      extras: Array.isArray(p.extras) ? p.extras.map((x, i) => ({ id: String(x.id || "x" + i), label: String(x.label || "Requirement"), detail: String(x.detail || "") })) : []
    };
  },
  sorted: p => [...p.tiers].sort((a, b) => a.maxGwa - b.maxGwa),
  isCustom: prefs => !!(prefs && prefs.policy) && JSON.stringify(Policy.get(prefs)) !== JSON.stringify(DEFAULT_POLICY),
  isOk(prefs, id) {
    if (prefs && prefs.ok && id in prefs.ok) return !!prefs.ok[id];
    return (id === "residency" || id === "load") ? !!(prefs && prefs[id]) : false;
  },
  /** Checks a draft the student is editing. Returns { error } or { policy } with real numbers. */
  validate(d) {
    const num = v => { const n = parseFloat(String(v).trim().replace(",", ".")); return isNaN(n) ? null : Math.round(n * 1000) / 1000; };
    const failAt = num(d.failAt);
    if (failAt === null || failAt < 1.25 || failAt > 5) return { error: "A failing grade must be a number from 1.25 to 5.00." };
    if (!d.tiers.length) return { error: "Add at least one honors level." };
    const tiers = [];
    for (let i = 0; i < d.tiers.length; i++) {
      const t = d.tiers[i], title = String(t.title).trim(), n = i + 1;
      if (!title) return { error: `Level ${n} needs a name.` };
      const g = num(t.maxGwa), l = num(t.maxLow);
      if (g === null || g < 1 || g > 5) return { error: `${title}: the GWA limit must be a number from 1.00 to 5.00.` };
      if (l === null || l < 1 || l > 5) return { error: `${title}: the lowest grade allowed must be a number from 1.00 to 5.00.` };
      tiers.push({ id: t.id, title, maxGwa: g, maxLow: l });
    }
    const gs = tiers.map(t => t.maxGwa);
    if (new Set(gs).size !== gs.length) return { error: "Two levels have the same GWA limit. Give each level its own limit." };
    const extras = [];
    for (let i = 0; i < d.extras.length; i++) {
      const x = d.extras[i], label = String(x.label).trim();
      if (!label) return { error: `Requirement ${i + 1} needs a name, or remove it.` };
      extras.push({ id: x.id, label, detail: String(x.detail || "").trim() });
    }
    return { policy: { failAt, noFailing: !!d.noFailing, noInc: !!d.noInc, noDropped: !!d.noDropped, tiers: tiers.sort((a, b) => a.maxGwa - b.maxGwa), extras } };
  }
};

const Honors = {
  evaluate(courses, prefs) {
    const pol = Policy.get(prefs), tiers = Policy.sorted(pol);
    const gwa = Gwa.gwa(courses), worst = Gwa.lowest(courses);
    let hasData = false;
    const failing = [], inc = [], dropped = [];
    for (const c of courses) {
      if (isGraded(c)) { hasData = true; if (c.grade >= pol.failAt) failing.push(c); }
      else if (c.status === "INC") inc.push(c);
      else if (c.status === "DROPPED") dropped.push(c);
    }
    const bad = { failing: pol.noFailing ? failing : [], inc: pol.noInc ? inc : [], dropped: pol.noDropped ? dropped : [] };
    const clean = !bad.failing.length && !bad.inc.length && !bad.dropped.length;
    let tier = null;
    if (hasData) tier = tiers.find(t => gwa <= t.maxGwa && worst <= t.maxLow) || null;
    const effective = clean ? tier : null;
    const extras = pol.extras.map(x => ({ ...x, ok: Policy.isOk(prefs, x.id) }));
    const confirmed = extras.every(x => x.ok);
    const gwaText = f3(gwa), worstText = f2(worst);
    const plural = (n, a, b) => n + (n > 1 ? a : b);
    let headline, subline;
    if (!hasData) { headline = "No data yet"; subline = "Add your graded courses to check."; }
    else if (!clean) {
      const reasons = [];
      if (bad.failing.length) reasons.push(plural(bad.failing.length, " failing grades", " failing grade"));
      if (bad.inc.length) reasons.push(bad.inc.length + " incomplete");
      if (bad.dropped.length) reasons.push(bad.dropped.length + " dropped");
      headline = "Not eligible for Latin honors"; subline = "You have " + reasons.join(", ") + ".";
    } else if (!effective) {
      headline = "Not eligible for Latin honors";
      subline = `GWA ${gwaText}, lowest grade ${worstText}. The limits are not met yet.`;
    } else {
      headline = (confirmed ? "Eligible for " : "On track for ") + effective.title;
      subline = confirmed ? `GWA ${gwaText}, lowest grade ${worstText}.` : "Confirm your other requirements below to finalize.";
    }
    const ruleNames = [pol.noFailing && "failing", pol.noInc && "incomplete", pol.noDropped && "dropped"].filter(Boolean);
    const orList = l => l.length > 1 ? l.slice(0, -1).join(", ") + " or " + l[l.length - 1] : l[0];
    let nextLine;
    if (!courses.length) nextLine = "Add a course to start tracking your standing.";
    else if (!hasData) nextLine = "Add a graded course to see where you stand.";
    else if (!clean) nextLine = `A ${orList(ruleNames)} subject makes you ineligible for Latin honors under your school's rules.`;
    else if (effective && effective === tiers[0]) nextLine = `You meet the ${effective.title} GWA and lowest-grade limits.` + (confirmed ? "" : " Confirm your other requirements in Honors.");
    else {
      const target = effective ? tiers[tiers.indexOf(effective) - 1] : tiers[tiers.length - 1];
      const why = gwa > target.maxGwa
        ? `Your GWA is ${f3(gwa - target.maxGwa)} above the ${f2(target.maxGwa)} limit.`
        : `Your lowest grade (${worstText}) is above the ${f2(target.maxLow)} limit.`;
      nextLine = `Next up: ${target.title}. ${why}`;
    }
    const shortName = !hasData ? "NO DATA YET" : !effective ? "NO HONORS YET" : effective.title.toUpperCase();
    const names = l => l.map(c => c.name).join(", ");
    const limits = tiers.map(t => `${f2(t.maxGwa)} ${t.title}`).join(", ");
    const lows = tiers.map(t => `${f2(t.maxLow)} ${t.title}`).join(", ");
    const bestGwaLimit = tiers[tiers.length - 1].maxGwa, bestLowLimit = Math.max(...tiers.map(t => t.maxLow));
    const reqs = [
      { label: "GWA within the limit", detail: hasData ? `Your GWA is ${gwaText}. Limits: ${limits}.` : "Add graded courses to compute your GWA.", status: !hasData ? "CONFIRM" : gwa <= bestGwaLimit ? "MET" : "NOT_MET" },
      { label: "Lowest grade within the limit", detail: hasData ? `Your lowest grade is ${worstText}. Limits: ${lows}.` : "No graded courses yet.", status: !hasData ? "CONFIRM" : worst <= bestLowLimit ? "MET" : "NOT_MET" }
    ];
    if (pol.noFailing) reqs.push({ label: "No failing grade", detail: failing.length ? names(failing) : `None of your courses is ${f2(pol.failAt)} or worse.`, status: !hasData ? "CONFIRM" : failing.length ? "NOT_MET" : "MET" });
    if (pol.noInc) reqs.push({ label: "No incomplete grade", detail: inc.length ? names(inc) : "No course is marked INC.", status: inc.length ? "NOT_MET" : "MET" });
    if (pol.noDropped) reqs.push({ label: "No dropped subject", detail: dropped.length ? names(dropped) : "No course is marked Dropped.", status: dropped.length ? "NOT_MET" : "MET" });
    for (const x of extras) reqs.push({ label: x.label, detail: x.detail, status: x.ok ? "MET" : "CONFIRM", toggle: x.id });
    return { gwa, worst, hasData, clean, tier, tiers, effective, confirmed, reqs, headline, subline, nextLine, shortName };
  }
};