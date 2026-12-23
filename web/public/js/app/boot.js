/* Start up: load Firebase, then show the right screen. Part of Trackademic web. */

/* start: load Firebase (optional), then show the right screen */
function startUser(u) {
  const { fb, db } = state.firebase;
  if (state.store) state.store.close();
  startStore(new FirebaseStore(fb, db, u.uid), { uid: u.uid, name: u.displayName || (u.email || "").split("@")[0] || "Student", email: u.email || "", photoURL: u.photoURL || "" });
}
async function boot() {
  applyTheme();
  try {
    const base = `https://www.gstatic.com/firebasejs/${FB_VERSION}/`;
    const [appM, authM, fsM] = await Promise.all([import(base + "firebase-app.js"), import(base + "firebase-auth.js"), import(base + "firebase-firestore.js")]);
    const fbApp = appM.initializeApp(firebaseConfig);
    const auth = authM.getAuth(fbApp), db = fsM.getFirestore(fbApp);
    const fb = { ...authM, ...fsM };
    state.firebase = { fb, auth, db };
    authM.onAuthStateChanged(auth, u => {
      if (u) {
        if (!u.emailVerified) { // email/password account that has not clicked the link yet
          if (!state.user) { state.pendingUser = u; state.authMode = "verify"; render(); }
          return;
        }
        startUser(u);
      } else if (state.user && !state.user.guest) { state.user = null; render(); }
      else if (!state.user) render();
    });
  } catch (e) {
    console.warn("Firebase could not load:", e);
    render();
  }
  // the first paint, in case Firebase is slow
  if (!state.firebase) render();
}
boot();
window.__trackademic = { state, actions }; // handy for debugging in the browser console