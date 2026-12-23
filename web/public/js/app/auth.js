/* Email sign in and sign up. Part of Trackademic web. */

function readAuthForm() {
  const v = id => { const e = document.getElementById(id); return e ? e.value : null; };
  if (v("aName") !== null) state.authForm.name = v("aName").trim();
  if (v("aEmail") !== null) state.authForm.email = v("aEmail").trim();
}
function authErrorText(e) {
  return ({
    "auth/email-already-in-use": "An account with this email already exists. Try signing in.",
    "auth/invalid-email": "Enter a valid email address.",
    "auth/weak-password": "Choose a stronger password of at least 6 characters.",
    "auth/invalid-credential": "Wrong email or password.",
    "auth/wrong-password": "Wrong email or password.",
    "auth/user-not-found": "Wrong email or password.",
    "auth/too-many-requests": "Too many tries. Please wait a few minutes.",
    "auth/network-request-failed": "No internet connection. Please try again.",
    "auth/operation-not-allowed": "Email sign-in is not enabled yet. Turn on Email/Password in Firebase > Authentication > Sign-in method."
  })[e.code] || "Something went wrong: " + (e.message || e.code);
}
async function submitEmailForm() {
  if (!state.firebase) { state.authError = "Email sign-in needs an internet connection and could not load."; return render(); }
  const { fb, auth } = state.firebase, up = state.authMode === "up";
  readAuthForm();
  const email = state.authForm.email.toLowerCase(), pass = document.getElementById("aPass").value;
  const fail = m => { state.authError = m; render(); };
  if (up && !state.authForm.name) return fail("Enter your name.");
  if (!/^\S+@\S+\.\S+$/.test(email)) return fail("Enter a valid email address.");
  if (pass.length < 6) return fail(up ? "Password must be at least 6 characters." : "Enter your password.");
  if (up && pass !== document.getElementById("aPass2").value) return fail("Passwords do not match.");
  state.authError = ""; state.signingUp = true;
  try {
    if (up) {
      const cred = await fb.createUserWithEmailAndPassword(auth, email, pass);
      await fb.updateProfile(cred.user, { displayName: state.authForm.name });
      let sent = true; try { await fb.sendEmailVerification(cred.user); } catch (_) { sent = false; }
      state.pendingUser = cred.user; state.authMode = "verify";
      if (!sent) state.authError = "Your account was created, but the email could not be sent. Press Resend verification email.";
    } else {
      const cred = await fb.signInWithEmailAndPassword(auth, email, pass);
      if (!cred.user.emailVerified) { state.pendingUser = cred.user; state.authMode = "verify"; state.authError = "Not verified yet. Open the link we sent, or ask for a new one."; }
    }
  } catch (e) {
    state.authError = authErrorText(e);
    if (up && e.code === "auth/email-already-in-use") {
      // an earlier sign-up that was never verified: let the same password pick it up again
      try {
        const cred = await fb.signInWithEmailAndPassword(auth, email, pass);
        if (!cred.user.emailVerified) {
          try { await fb.sendEmailVerification(cred.user); } catch (_) {}
          state.pendingUser = cred.user; state.authMode = "verify"; state.authError = "";
        }
      } catch (_) { /* wrong password: keep the message above */ }
    }
  }
  state.signingUp = false; render();
}
document.addEventListener("submit", e => { if (e.target.dataset.form === "email") { e.preventDefault(); submitEmailForm(); } });