/* Sign-in screen, password and delete-account cards. Part of Trackademic web. */

/** A password box with a show/hide eye. Used for "new password" boxes, not for the confirm box. */
function pwField(id, placeholder, autocomplete, extra = "mt8") {
  return `<div class="pwwrap ${extra}"><input class="input" id="${id}" type="password" autocomplete="${autocomplete}" placeholder="${placeholder}">
    <button type="button" class="eye" data-action="togglepw" data-target="${id}" aria-label="Show or hide password">${ICONS.eye}</button></div>`;
}
function authVerify() {
  const em = state.pendingUser ? state.pendingUser.email : "";
  return `<div class="alert mint" style="text-align:justify">We sent a link to <b>${esc(em)}</b>. Open it, then press the button below.</div>
    <button class="btn mt12" data-action="verified">I verified my email</button>
    <button class="btn mint mt12" data-action="resend">Resend verification email</button>
    <button class="btn soft mt12" data-action="verifyback">Use a different email</button>`;
}
function authForm() {
  const up = state.authMode === "up", f = state.authForm;
  return `<div style="display:flex;gap:6px;margin-bottom:14px">
      <button class="btn ${up ? "soft" : ""}" style="flex:1" data-action="authmode" data-mode="in">Sign in</button>
      <button class="btn ${up ? "" : "soft"}" style="flex:1" data-action="authmode" data-mode="up">Sign up</button></div>
    <form data-form="email" novalidate autocomplete="on" style="text-align:left">
      ${up ? `<label class="label mt8" style="display:block">Name</label><input class="input mt8" id="aName" type="text" autocomplete="name" value="${esc(f.name)}" placeholder="Your name">` : ""}
      <label class="label mt8" style="display:block">Email</label><input class="input mt8" id="aEmail" type="email" autocomplete="email" value="${esc(f.email)}" placeholder="name@email.com">
      <label class="label mt8" style="display:block">Password</label>${pwField("aPass", "At least 6 characters", up ? "new-password" : "current-password")}
      ${up ? `<label class="label mt8" style="display:block">Confirm password</label><input class="input mt8" id="aPass2" type="password" autocomplete="new-password" placeholder="Re-enter password">` : ""}
      <button class="btn mt12" type="submit" style="width:100%">${up ? "Create account" : "Sign in"}</button>
      ${up ? "" : `<button type="button" class="btn soft mt8" style="width:100%" data-action="forgot">Forgot password?</button>`}
    </form>
    <div class="or">or</div>
    <button class="gbtn" data-action="google">${ICONS.google} Continue with Google</button>
    <div class="or">or</div>
    <button class="btn mint" data-action="guest">Continue as guest</button>`;
}
function hasProvider(u, id) { return !!(u && u.providerData.some(p => p.providerId === id)); }

/** The Account tab in Settings: sign-in method, password, sign out, delete account, privacy. */
function accountPanel(s) {
  const u = state.firebase && state.firebase.auth.currentUser;
  const guest = !s.user.email;
  const google = hasProvider(u, "google.com"), pw = hasProvider(u, "password");
  const how = guest ? "Guest mode. Your grades are saved only in this browser."
    : `${esc(s.user.email)} · signed in with ${google && pw ? "Google and password" : google ? "Google" : "email and password"}`;
  return `<div class="grid2 mt16"><div>
      <div class="card"><div class="body">${how}</div>
        <div class="body mt8" style="font-size:13px">${guest ? "Sign in to save your grades online." : "Your grades are saved to your account, so they also appear on your phone."}</div>
        <button class="btn soft mt12" data-action="signout">${guest ? "Leave guest mode" : "Sign out"}</button></div>
      ${guest ? "" : passwordCard(s)}
    </div><div>
      ${guest ? "" : deleteCard(s)}
      <div class="body mt16" style="font-size:13px;text-align:center"><a href="privacy.html" target="_blank" rel="noopener">Privacy Policy</a></div>
    </div></div>`;
}

/** Google-only accounts have no password. This card lets them add one. */
function addPasswordCard(s) {
  if (!s.lnkOpen) return `<div class="card mt16"><h2 class="section">Password</h2>
    <div class="body mt8" style="font-size:14px;text-align:justify">You sign in with Google. Add a password to make your account more secure. You can then also sign in with your email.</div>
    <button class="btn soft mt12" data-action="lnkopen">Add a password</button></div>`;
  return `<div class="card mt16"><h2 class="section">Add a password</h2>
    ${s.lnkError ? `<div class="alert pink mt12">${esc(s.lnkError)}</div>` : ""}
    ${pwField("lnkNew", "New password (at least 6 characters)", "new-password", "mt12")}
    <input class="input mt12" id="lnkNew2" type="password" autocomplete="new-password" placeholder="Re-enter password">
    <div class="body mt12" style="font-size:13px;text-align:justify">Google will ask you to confirm it is you.</div>
    <button class="btn mt12" data-action="lnkgo" ${s.lnkBusy ? "disabled" : ""}>${s.lnkBusy ? "Saving…" : "Add password"}</button>
    <button class="btn soft mt12" data-action="lnkcancel">Cancel</button></div>`;
}

function passwordCard(s) {
  const u = state.firebase && state.firebase.auth.currentUser;
  if (u && !hasProvider(u, "password") && hasProvider(u, "google.com")) return addPasswordCard(s);
  if (!u || !hasProvider(u, "password")) return "";
  if (!s.pwOpen) return `<div class="card mt16"><h2 class="section">Password</h2>
    ${s.pwDone ? `<div class="alert mint mt8">Password updated.</div>` : ""}
    <button class="btn soft mt12" data-action="pwopen">Change password</button></div>`;
  return `<div class="card mt16"><h2 class="section">Change password</h2>
    ${s.pwError ? `<div class="alert pink mt12">${esc(s.pwError)}</div>` : ""}
    <input class="input mt12" id="pwOld" type="password" autocomplete="current-password" placeholder="Current password">
    ${pwField("pwNew", "New password (at least 6 characters)", "new-password", "mt12")}
    <input class="input mt12" id="pwNew2" type="password" autocomplete="new-password" placeholder="Confirm new password">
    <button class="btn mt12" data-action="pwgo" ${s.pwBusy ? "disabled" : ""}>${s.pwBusy ? "Saving…" : "Save new password"}</button>
    <button class="btn soft mt12" data-action="forgot">Forgot password?</button>
    <button class="btn soft mt12" data-action="pwcancel">Cancel</button></div>`;
}
function deleteCard(s) {
  const fbUser = state.firebase && state.firebase.auth.currentUser;
  const usesPassword = !!(fbUser && fbUser.providerData.some(p => p.providerId === "password"));
  if (!s.delOpen) return `<div class="card mt16"><h2 class="section">Delete account</h2>
    <div class="body mt8" style="font-size:13px">Permanently deletes your account and all your grades from the cloud, the phone app and this website.</div>
    <button class="btn mt12" style="background:#B3261E" data-action="delopen">Delete my account</button></div>`;
  return `<div class="card mt16" style="border:2px solid #B3261E"><h2 class="section">Delete account?</h2>
    <div class="body mt8" style="font-size:13px">This cannot be undone. Your grades, honors rules and settings will be erased for good. ${usesPassword ? "Enter your password to confirm." : "You will be asked to confirm with Google."}</div>
    ${s.delError ? `<div class="alert pink mt12">${esc(s.delError)}</div>` : ""}
    ${usesPassword ? `<input class="input mt12" id="delPass" type="password" autocomplete="current-password" placeholder="Your password">` : ""}
    <input class="input mt12" id="delWord" autocomplete="off" placeholder="Type DELETE to confirm">
    ${usesPassword ? `<button class="btn soft mt12" data-action="forgot">Forgot password?</button>` : ""}
    <button class="btn mt12" style="background:#B3261E" data-action="delgo" ${s.delBusy ? "disabled" : ""}>${s.delBusy ? "Deleting…" : "Permanently delete"}</button>
    <button class="btn soft mt12" data-action="delcancel">Cancel</button></div>`;
}
function renderAuth() {
  applyTheme();
  app.innerHTML = `
  <div class="auth"><div class="authcard">
    <div class="authhead"><div class="logo">${ICONS.cap}</div><h1>Trackademic</h1><p>Know your standing. Plan your success.</p></div>
    <div class="authbody">
      ${state.authError ? `<div class="alert pink" style="margin-bottom:16px;text-align:left">${esc(state.authError)}</div>` : ""}
      ${state.authMode === "verify" ? authVerify() : authForm()}
      <div class="body mt12" style="font-size:12px">Guest data is saved only in this browser.</div>
      <div class="body mt8" style="font-size:12px">By continuing you agree to the <a href="privacy.html" target="_blank" rel="noopener">Privacy Policy</a>.</div>
    </div></div></div>`;
}