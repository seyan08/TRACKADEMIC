/* Data stores: browser (guest) and Firebase (signed in). Part of Trackademic web. */

/* 3. Stores: the same interface for Firebase (signed in) and the browser (guest) */
class LocalStore {
  constructor(key) {
    this.key = key; this.kind = "local";
    const raw = (() => { try { return JSON.parse(localStorage.getItem(key) || "null"); } catch { return null; } })();
    this.data = raw || { courses: [], prefs: {}, next: 1 };
  }
  _save() { try { localStorage.setItem(this.key, JSON.stringify(this.data)); } catch { /* storage may be blocked */ } }
  _emit() { this.onCourses && this.onCourses(this.data.courses.map(c => ({ ...c }))); this.onPrefs && this.onPrefs({ ...this.data.prefs }); }
  subscribe(onCourses, onPrefs) { this.onCourses = onCourses; this.onPrefs = onPrefs; this._emit(); }
  async addCourse(c) { this.data.courses.push({ ...c, id: "c" + this.data.next++, createdAt: Date.now() }); this._save(); this._emit(); }
  async updateCourse(id, patch) { const c = this.data.courses.find(x => x.id === id); if (c) Object.assign(c, patch); this._save(); this._emit(); }
  async deleteCourse(id) { this.data.courses = this.data.courses.filter(x => x.id !== id); this._save(); this._emit(); }
  async savePrefs(p) { Object.assign(this.data.prefs, p); this._save(); this._emit(); }
  close() { this.onCourses = this.onPrefs = null; }
}

class FirebaseStore {
  constructor(fb, db, uid) { this.fb = fb; this.db = db; this.uid = uid; this.kind = "firebase"; this.unsubs = []; }
  _col() { return this.fb.collection(this.db, "users", this.uid, "courses"); }
  _prefs() { return this.fb.doc(this.db, "users", this.uid, "settings", "prefs"); }
  subscribe(onCourses, onPrefs, onError) {
    this.unsubs.push(this.fb.onSnapshot(this._col(), snap => {
      onCourses(snap.docs.map(d => ({ id: d.id, ...d.data() })));
    }, onError));
    this.unsubs.push(this.fb.onSnapshot(this._prefs(), snap => onPrefs(snap.exists() ? snap.data() : {}, !snap.exists() && snap.metadata.fromCache), onError));
  }
  async addCourse(c) { await this.fb.addDoc(this._col(), { ...c, createdAt: Date.now() }); }
  async updateCourse(id, patch) { await this.fb.updateDoc(this.fb.doc(this.db, "users", this.uid, "courses", id), patch); }
  async deleteCourse(id) { await this.fb.deleteDoc(this.fb.doc(this.db, "users", this.uid, "courses", id)); }
  async savePrefs(p) { await this.fb.setDoc(this._prefs(), p, { merge: true }); }
  close() { this.unsubs.forEach(u => u()); this.unsubs = []; }
}