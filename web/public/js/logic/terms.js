/* Terms (semesters). Part of Trackademic web. */

const Terms = {
  group(courses) {
    const map = new Map();
    for (const c of courses) {
      if (!Term.isValid(c.term)) continue;
      if (!map.has(c.term)) map.set(c.term, []);
      map.get(c.term).push(c);
    }
    return [...map.keys()].sort((a, b) => a - b).map(t => {
      const list = map.get(t);
      return { term: t, label: Term.label(t), courses: list, gwa: Gwa.gwa(list), gradedUnits: Gwa.gradedUnits(list), units: list.reduce((a, c) => a + c.units, 0), hasGwa: Gwa.gradedUnits(list) > 0 };
    });
  },
  unassigned: courses => courses.filter(c => !Term.isValid(c.term)),
  latest(courses) { let l = 0; for (const c of courses) if (Term.isValid(c.term) && c.term > l) l = c.term; return l || Term.DEFAULT; },
  STEADY: 0.02,
  trendOf: change => change > 0.02 ? "IMPROVING" : change < -0.02 ? "DECLINING" : "STEADY"
};