/* Transmutation formulas. Part of Trackademic web. */

/** Formulas: base + (raw % x multiplier). RAW shows the raw grade only. */
function makeFormula(type, base, mult) {
  const trim = v => { const r = Math.round(v * 10000) / 10000; return String(r); };
  const linear = (b, m) => ({ transmutes: true, apply: raw => Math.max(0, Math.min(100, b + raw * m)), describe: `${trim(b)} + (raw % × ${trim(m)})` });
  if (type === "RAW") return { transmutes: false, apply: r => r, describe: "Raw grade only (no transmutation)" };
  if (type === "CUSTOM") {
    const b = parseFloat(base), m = parseFloat(mult);
    if (!isNaN(b) && !isNaN(m)) return linear(b, m);
  }
  return linear(37.5, 0.625);
}