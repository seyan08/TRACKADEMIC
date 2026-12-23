/* Grade scale, terms and GWA. Part of Trackademic web. */

/* 2. Logic ------------------------------------------------------------- */
const BANDS = [
  { label: "Excellent", grade: 1.00, min: 98, range: "98 – 100" },
  { label: "Superior", grade: 1.25, min: 94, range: "94 – 97" },
  { label: "Very Good", grade: 1.50, min: 90, range: "90 – 93" },
  { label: "Good", grade: 1.75, min: 88, range: "88 – 89" },
  { label: "Meritorious", grade: 2.00, min: 85, range: "85 – 87" },
  { label: "Very Satisfactory", grade: 2.25, min: 83, range: "83 – 84" },
  { label: "Satisfactory", grade: 2.50, min: 80, range: "80 – 82" },
  { label: "Fairly Satisfactory", grade: 2.75, min: 78, range: "78 – 79" },
  { label: "Passing", grade: 3.00, min: 75, range: "75 – 77" }
];
const VALID_GRADES = [1.00, 1.25, 1.50, 1.75, 2.00, 2.25, 2.50, 2.75, 3.00, 5.00];
const f2 = n => Number(n).toFixed(2);
const f3 = n => Number(n).toFixed(3);

const GradeScale = {
  isValid: g => VALID_GRADES.some(v => Math.abs(v - g) < 0.0001),
  describe(g) {
    const b = BANDS.find(b => Math.abs(b.grade - g) < 0.0001);
    return b ? b.label : (g >= 5 ? "Failure" : "");
  },
  /** Reads a percentage. 70 to 74 is remedial, below 70 is failure. */
  evaluate(pct) {
    for (const b of BANDS) if (pct >= b.min) return { grade: b.grade, label: b.label, remedial: false, text: f2(b.grade) };
    if (pct >= 70) return { grade: null, label: "Remedial", remedial: true, text: "3.00 or 5.00" };
    return { grade: 5, label: "Failure", remedial: false, text: "5.00" };
  }
};

/** A term is stored as year x 10 + semester: 11 = 1st Year, 1st Sem. 0 = no term. */
const Term = {
  YEARS: ["", "1st Year", "2nd Year", "3rd Year", "4th Year", "5th Year", "6th Year"],
  SEMS: ["", "1st Sem", "2nd Sem", "Midyear"],
  SHORT: ["", "S1", "S2", "Mid"],
  DEFAULT: 11,
  isValid: c => { const y = Math.floor(c / 10), s = c % 10; return y >= 1 && y <= 6 && s >= 1 && s <= 3; },
  label(c) { return this.isValid(c) ? `${this.YEARS[Math.floor(c / 10)]} · ${this.SEMS[c % 10]}` : "No term"; },
  short(c) { return this.isValid(c) ? `Y${Math.floor(c / 10)} ${this.SHORT[c % 10]}` : "—"; },
  all() { const l = []; for (let y = 1; y <= 6; y++) for (let s = 1; s <= 3; s++) l.push(y * 10 + s); return l; }
};

const isGraded = c => c.status === "GRADED" && c.grade != null;
const normalizeName = s => (s || "").trim().toUpperCase().replace(/\s+/g, " ");

const Gwa = {
  gwa(courses) {
    let units = 0, w = 0;
    for (const c of courses) if (isGraded(c)) { units += c.units; w += c.units * c.grade; }
    return units === 0 ? 0 : Math.round(w / units * 1000) / 1000;
  },
  gradedUnits: courses => courses.reduce((a, c) => a + (isGraded(c) ? c.units : 0), 0),
  lowest: courses => courses.reduce((a, c) => (isGraded(c) && c.grade > a ? c.grade : a), 0)
};