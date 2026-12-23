/* Project (grade planner). Part of Trackademic web. */

const Project = {
  usable(r) { const s = parseFloat(r.score), t = parseFloat(r.total), w = parseFloat(r.weight); return !isNaN(s) && !isNaN(t) && !isNaN(w) && t > 0; },
  rawPercent(rows) {
    let pts = 0, w = 0;
    for (const r of rows) if (this.usable(r)) { pts += parseFloat(r.score) / parseFloat(r.total) * parseFloat(r.weight); w += parseFloat(r.weight); }
    return w > 0 ? pts / w * 100 : null;
  }
};