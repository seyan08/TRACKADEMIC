/* Button actions. Part of Trackademic web. */

/* events */
const actions = {
  noop() {},
  goto(el) { state.tab = el.dataset.tab; state.avatarOpen = false; state.polDraft = null; state.polError = ""; render(); window.scrollTo(0, 0); },
  async google() {
    if (!state.firebase) { state.authError = "Google sign-in needs an internet connection and could not load. You can continue as a guest."; return render(); }
    const { fb, auth } = state.firebase;
    try { await fb.signInWithPopup(auth, new fb.GoogleAuthProvider()); }
    catch (e) {
      state.authError = e.code === "auth/popup-closed-by-user" || e.code === "auth/cancelled-popup-request" ? ""
        : e.code === "auth/unauthorized-domain" ? "This website address is not authorized in Firebase. Add it under Authentication > Settings > Authorized domains."
        : e.code === "auth/popup-blocked" ? "Your browser blocked the sign-in window. Allow pop-ups for this site and try again."
        : "Sign-in failed: " + (e.message || e.code);
      render();
    }
  },
  async forgot() {
    if (!state.firebase) return toast("No internet connection.");
    const { fb, auth } = state.firebase;
    const email = (auth.currentUser && auth.currentUser.email) || (($("#aEmail") || {}).value || "").trim();
    if (!/^\S+@\S+\.\S+$/.test(email)) { state.authError = "Type your email above first, then press Forgot password."; return render(); }
    try { await fb.sendPasswordResetEmail(auth, email); } catch (e) { if (e.code === "auth/network-request-failed") return toast("No internet connection."); }
    toast("If that email has an account, a reset link was sent. Check Spam too.");
  },
  togglepw(el) {
    const input = document.getElementById(el.dataset.target); if (!input) return;
    const show = input.type === "password";
    input.type = show ? "text" : "password";
    el.innerHTML = show ? ICONS.eyeOff : ICONS.eye;
  },
  settab(el) { state.setTab = el.dataset.v; state.avatarOpen = false; render(); },
  lnkopen() { state.lnkOpen = true; state.lnkError = ""; render(); },
  lnkcancel() { state.lnkOpen = false; state.lnkError = ""; render(); },
  async lnkgo() {
    const nw = ($("#lnkNew") || {}).value || "", nw2 = ($("#lnkNew2") || {}).value || "";
    const { fb, auth } = state.firebase, u = auth.currentUser;
    const fail = m => { state.lnkError = m; state.lnkBusy = false; render(); };
    if (!u) return fail("Please sign in again.");
    if (nw.length < 6) return fail("Password must be at least 6 characters.");
    if (nw !== nw2) return fail("Passwords do not match.");
    state.lnkBusy = true; state.lnkError = ""; render();
    try {
      await fb.reauthenticateWithPopup(u, new fb.GoogleAuthProvider()); // Google confirms it is you
      await fb.linkWithCredential(u, fb.EmailAuthProvider.credential(u.email, nw));
      state.lnkBusy = false; state.lnkOpen = false; render(); toast("Password added. You can now sign in with your email too.");
    } catch (e) {
      fail(e.code === "auth/popup-closed-by-user" || e.code === "auth/cancelled-popup-request" ? "Confirmation was cancelled."
        : e.code === "auth/popup-blocked" ? "Your browser blocked the Google window. Allow pop-ups and try again."
        : e.code === "auth/weak-password" ? "Choose a stronger password."
        : e.code === "auth/provider-already-linked" ? "This account already has a password."
        : "Could not add the password: " + (e.message || e.code));
    }
  },
  pwopen() { state.pwOpen = true; state.pwError = ""; state.pwDone = false; render(); },
  pwcancel() { state.pwOpen = false; state.pwError = ""; render(); },
  async pwgo() {
    const old = ($("#pwOld") || {}).value || "", nw = ($("#pwNew") || {}).value || "", nw2 = ($("#pwNew2") || {}).value || "";
    const { fb, auth } = state.firebase, u = auth.currentUser;
    const fail = m => { state.pwError = m; state.pwBusy = false; render(); };
    if (!u) return fail("Please sign in again.");
    if (!old) return fail("Enter your current password.");
    if (nw.length < 6) return fail("New password must be at least 6 characters.");
    if (nw !== nw2) return fail("Passwords do not match.");
    if (nw === old) return fail("Choose a password different from the current one.");
    state.pwBusy = true; state.pwError = ""; render();
    try {
      await fb.reauthenticateWithCredential(u, fb.EmailAuthProvider.credential(u.email, old));
      await fb.updatePassword(u, nw);
      state.pwBusy = false; state.pwOpen = false; state.pwDone = true; render(); toast("Password updated.");
    } catch (e) {
      fail(e.code === "auth/wrong-password" || e.code === "auth/invalid-credential" ? "Current password is incorrect."
        : e.code === "auth/weak-password" ? "Choose a stronger password."
        : e.code === "auth/too-many-requests" ? "Too many tries. Please wait a few minutes."
        : e.code === "auth/network-request-failed" ? "No internet connection. Please try again."
        : "Could not update: " + (e.message || e.code));
    }
  },
  delopen() { state.delOpen = true; state.delError = ""; render(); },
  delcancel() { state.delOpen = false; state.delError = ""; render(); },
  async delgo() {
    const word = ($("#delWord") || {}).value || "", pass = ($("#delPass") || {}).value;
    const { fb, auth, db } = state.firebase, u = auth.currentUser;
    const fail = m => { state.delError = m; state.delBusy = false; render(); };
    if (word.trim().toUpperCase() !== "DELETE") return fail("Type DELETE in the box to confirm.");
    if (!u) return fail("Please sign in again.");
    const usesPassword = u.providerData.some(p => p.providerId === "password");
    if (usesPassword && !pass) return fail("Enter your password.");
    state.delBusy = true; state.delError = ""; render();
    try {
      if (usesPassword) await fb.reauthenticateWithCredential(u, fb.EmailAuthProvider.credential(u.email, pass));
      else await fb.reauthenticateWithPopup(u, new fb.GoogleAuthProvider());
      if (state.store) state.store.close();
      const col = fb.collection(db, "users", u.uid, "courses");
      const snap = await fb.getDocs(col);
      await Promise.all(snap.docs.map(d => fb.deleteDoc(d.ref)));
      await fb.deleteDoc(fb.doc(db, "users", u.uid, "settings", "prefs"));
      await fb.deleteUser(u);
      state.delOpen = false; state.delBusy = false; state.user = null; state.store = null; state.courses = [];
      state.authMode = "in"; state.authError = ""; render(); toast("Your account was deleted.");
    } catch (e) {
      state.delBusy = false;
      if (auth.currentUser) startUser(auth.currentUser); // the data listeners were closed, so reconnect them
      state.delError = e.code === "auth/wrong-password" || e.code === "auth/invalid-credential" ? "Wrong password."
        : e.code === "auth/popup-closed-by-user" || e.code === "auth/cancelled-popup-request" ? "Confirmation was cancelled."
        : "Could not delete: " + (e.message || e.code);
      render();
    }
  },
  authmode(el) { readAuthForm(); state.authMode = el.dataset.mode; state.authError = ""; render(); },
  async verified() {
    const u = state.pendingUser; if (!u) { state.authMode = "in"; return render(); }
    try {
      await u.reload();
      if (!u.emailVerified) { state.authError = "Not verified yet. Open the link in your email first."; return render(); }
      await u.getIdToken(true);
      state.authError = ""; state.pendingUser = null; state.authMode = "in";
      startUser(u);
    } catch (e) { state.authError = "Could not check: " + (e.message || e.code); render(); }
  },
  async resend() {
    try { await state.firebase.fb.sendEmailVerification(state.pendingUser); toast("Verification email sent. Check your inbox and Spam."); }
    catch (e) { toast("Please wait a moment before asking for another email."); }
  },
  async verifyback() {
    state.pendingUser = null; state.authMode = "up"; state.authError = "";
    if (state.firebase) await state.firebase.fb.signOut(state.firebase.auth);
    render();
  },
  guest() { startStore(new LocalStore("trackademic_guest"), { name: "Guest", email: "", photoURL: "", guest: true }); },
  async signout() {
    state.store && state.store.close();
    if (state.user && !state.user.guest && state.firebase) await state.firebase.fb.signOut(state.firebase.auth);
    state.user = null; state.store = null; state.courses = []; render();
  },
  units(el) { state.form.units = Math.max(1, Math.min(9, state.form.units + Number(el.dataset.d))); $("#fUnits").textContent = state.form.units; },
  status(el) { state.form.status = el.dataset.v; state.form.error = ""; rerender(); },
  pickgrade(el) { state.form.grade = el.dataset.v; state.form.error = ""; $("#fGrade").value = el.dataset.v; $("#formMsg").innerHTML = formMsg(state); },
  save() { saveCourse(); },
  cancel() { resetForm(); rerender(); },
  edit(el) {
    const c = state.courses.find(x => x.id === el.dataset.id); if (!c) return;
    state.form = { editId: c.id, name: c.name, units: c.units, term: c.term || 0, status: c.status, grade: isGraded(c) ? f2(c.grade) : "", error: "", ok: "" };
    render(); window.scrollTo({ top: 0, behavior: "smooth" });
  },
  async delete(el, ev) {
    ev.stopPropagation();
    const c = state.courses.find(x => x.id === el.dataset.id); if (!c) return;
    await state.store.updateCourse(c.id, { deletedAt: Date.now() });
    if (state.form.editId === c.id) resetForm();
    state.form.ok = `Deleted ${c.name}. You can restore it from Recently deleted for 30 days.`;
    rerender();
  },
  bin() { state.binOpen = !state.binOpen; state.binMsg = ""; render(); },
  async restore(el) {
    const c = state.courses.find(x => x.id === el.dataset.id); if (!c) return;
    if (state.active.some(a => a.name === c.name)) { state.binMsg = `A course named ${c.name} is already in your list. Delete or rename it first.`; return render(); }
    await state.store.updateCourse(c.id, { deletedAt: 0 }); state.binMsg = `Restored ${c.name}.`; render();
  },
  async forever(el) {
    const c = state.courses.find(x => x.id === el.dataset.id); if (!c) return;
    await state.store.deleteCourse(c.id); state.binMsg = `Deleted ${c.name} for good.`; render();
  },
  pickterm(el) {
    const c = state.courses.find(x => x.id === el.dataset.id); if (!c) return;
    const sel = document.createElement("div");
    sel.style.cssText = "position:fixed;inset:0;background:rgba(0,0,0,.5);display:grid;place-items:center;z-index:60;padding:20px";
    sel.innerHTML = `<div class="card" style="width:100%;max-width:360px;max-height:80vh;overflow:auto"><h2 class="section">Choose a term</h2><div class="body mt8">${esc(c.name)}</div><div class="mt12">
      ${[0, ...Term.all()].map(t => `<button class="radio ${(c.term || 0) === t ? "on" : ""}" data-t="${t}" style="padding:12px"><span class="dot"></span><span style="font-weight:700">${esc(Term.label(t))}</span></button>`).join("")}
      </div><button class="btn text" data-close>Cancel</button></div>`;
    sel.addEventListener("click", async e => {
      if (e.target === sel || e.target.closest("[data-close]")) return sel.remove();
      const b = e.target.closest("[data-t]"); if (!b) return;
      sel.remove(); await state.store.updateCourse(c.id, { term: Number(b.dataset.t) });
    });
    document.body.appendChild(sel);
  },
  okx(el) { const ok = { ...(state.prefs.ok || {}) }; const id = el.dataset.id; ok[id] = !Policy.isOk(state.prefs, id); state.store.savePrefs({ ok }); },
  poledit() { state.polDraft = { ...Policy.clone(Policy.get(state.prefs)), excl: state.prefs.excluded != null ? state.prefs.excluded : DEFAULT_PREFS.excluded }; state.polError = ""; render(); window.scrollTo(0, 0); },
  rulesdefault() { state.prefs.rulesAsked = true; state.store.savePrefs({ rulesAsked: true }); render(); },
  rulescustom() { state.prefs.rulesAsked = true; state.store.savePrefs({ rulesAsked: true }); state.tab = "honors"; actions.poledit(); },
  polcancel() { state.polDraft = null; state.polError = ""; render(); },
  polrule(el) { state.polDraft[el.dataset.key] = !state.polDraft[el.dataset.key]; render(); },
  poladdtier() { state.polDraft.tiers.push({ id: "t" + Date.now().toString(36), title: "", maxGwa: "", maxLow: "" }); render(); },
  poldeltier(el) { state.polDraft.tiers.splice(Number(el.dataset.i), 1); render(); },
  poladdextra() { state.polDraft.extras.push({ id: "x" + Date.now().toString(36), label: "", detail: "" }); render(); },
  poldelextra(el) { state.polDraft.extras.splice(Number(el.dataset.i), 1); render(); },
  polreset() { state.polDraft = { ...Policy.clone(DEFAULT_POLICY), excl: DEFAULT_PREFS.excluded }; state.polError = ""; render(); toast("Default rules loaded. Tap Save to keep them."); },
  async polsave() {
    const r = Policy.validate(state.polDraft);
    if (r.error) { state.polError = r.error; render(); window.scrollTo(0, document.body.scrollHeight); return; }
    try {
      await state.store.savePrefs({ policy: JSON.stringify(r.policy), excluded: String(state.polDraft.excl || "").trim(), rulesAsked: true });
      state.prefs.rulesAsked = true;
      state.polDraft = null; state.polError = ""; render(); window.scrollTo(0, 0); toast("School rules saved.");
    } catch (e) { state.polError = "Could not save: " + (e.message || e); render(); }
  },
  toggle(el) { state.store.savePrefs({ [el.dataset.key]: !state.prefs[el.dataset.key] }); },
  dark() { const v = !state.prefs.dark; state.store.savePrefs({ dark: v }); try { localStorage.setItem("trackademic_dark", v ? "1" : "0"); } catch { /* ignore */ } },
  avatars() { state.avatarOpen = !state.avatarOpen; render(); },
  avatar(el) { state.store.savePrefs({ avatar: el.dataset.id, photo: "" }); }, // picking an avatar replaces the photo
  photopick() { const input = $("#photoInput"); if (input) { input.value = ""; input.click(); } },
  photoremove() { state.store.savePrefs({ photo: "" }); },
  formula(el) { state.store.savePrefs({ formulaType: el.dataset.v }); },
  addrow() { state.project.push({ name: "", score: "", total: "", weight: "" }); render(); },
  delrow(el) { state.project.splice(Number(el.dataset.i), 1); if (!state.project.length) state.project.push({ name: "", score: "", total: "", weight: "" }); render(); },
  table() { state.tableOpen = !state.tableOpen; render(); }
};