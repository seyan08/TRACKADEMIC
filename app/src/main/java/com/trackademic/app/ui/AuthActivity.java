package com.trackademic.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;

import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;
import com.trackademic.app.data.AuthException;
import com.trackademic.app.data.DemoSeeder;
import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.data.PolicyStore;
import com.trackademic.app.data.PrefsSync;
import com.trackademic.app.model.User;

/**
 * Sign in with Google, email sign in/up (the email must be verified), demo account and guest mode.
 * New email accounts are made in Firebase, which sends a verification link to the address.
 */
public class AuthActivity extends AppCompatActivity {
    public static final String EXTRA_CARRY = "carry_guest_data";
    private static final String GOOGLE_TEXT = "Continue with Google";

    private TrackademicApp app;
    private boolean signUp;
    private boolean carry;

    private LinearLayout llName, llConfirm, llVerify;
    private EditText etName, etEmail, etPassword, etConfirm;
    private TextView tvForgot;
    private TextView tvTitle, tvError, tvCarry, tvVerifyMsg;
    private MaterialButton btnSubmit, btnGoogle, btnGuest, btnVerified, btnResend, btnVerifyBack;
    private MaterialButtonToggleGroup toggle;
    private ActivityResultLauncher<Intent> googleLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = (TrackademicApp) getApplication();
        carry = getIntent().getBooleanExtra(EXTRA_CARRY, false);

        googleLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                result -> onGoogleResult(result.getData()));

        boolean signedIn = !carry && app.getSession().isSignedIn();
        if (signedIn && !app.getCourses().cloud().isCloudUser(app.getSession().getCurrentUser().getId())) {
            openMain(); // guest or demo account: nothing to sync
            return;
        }

        setContentView(R.layout.activity_auth);
        Fonts.applyHeadings(findViewById(android.R.id.content));

        toggle = findViewById(R.id.toggleMode);
        llName = findViewById(R.id.llName);
        llConfirm = findViewById(R.id.llConfirm);
        llVerify = findViewById(R.id.llVerify);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        tvTitle = findViewById(R.id.tvAuthTitle);
        tvError = findViewById(R.id.tvAuthError);
        tvCarry = findViewById(R.id.tvCarry);
        tvVerifyMsg = findViewById(R.id.tvVerifyMsg);
        if (android.os.Build.VERSION.SDK_INT >= 26) tvVerifyMsg.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        PasswordEye.attach(etPassword); // the eye is only on the first password box, not on Confirm
        tvForgot = findViewById(R.id.tvForgot);
        PrivacyLink.attach(findViewById(R.id.tvPrivacy));
        tvForgot.setOnClickListener(v -> forgotPassword());
        btnSubmit = findViewById(R.id.btnSubmit);
        btnGoogle = findViewById(R.id.btnGoogle);
        btnGuest = findViewById(R.id.btnGuest);
        btnVerified = findViewById(R.id.btnVerified);
        btnResend = findViewById(R.id.btnResend);
        btnVerifyBack = findViewById(R.id.btnVerifyBack);

        if (signedIn) {
            // Already signed in with a cloud account: refresh the grades, then open the app.
            setBusy(true, "Syncing your grades…");
            syncThenOpen(app.getSession().getCurrentUser().getId());
            return;
        }

        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) setMode(checkedId == R.id.btnModeUp);
        });
        toggle.check(carry ? R.id.btnModeUp : R.id.btnModeIn);

        btnSubmit.setOnClickListener(v -> submit());
        btnGoogle.setOnClickListener(v -> startGoogle());
        btnGuest.setOnClickListener(v -> startGuest());
        btnVerified.setOnClickListener(v -> checkVerified());
        btnResend.setOnClickListener(v -> resendVerification());
        btnVerifyBack.setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            showVerify(false, null);
        });
    }

    private void setMode(boolean up) {
        signUp = up;
        llName.setVisibility(up ? View.VISIBLE : View.GONE);
        llConfirm.setVisibility(up ? View.VISIBLE : View.GONE);
        tvCarry.setVisibility(up && carry ? View.VISIBLE : View.GONE);
        tvForgot.setVisibility(up ? View.GONE : View.VISIBLE);
        tvTitle.setText(up ? "Create your account" : "Welcome back");
        btnSubmit.setText(up ? "Create account" : "Sign in");
        etPassword.setText("");
        etConfirm.setText("");
        tvError.setVisibility(View.GONE);
        showVerify(false, null);
    }

    // ---------------------------------------------------------------- email sign in / sign up

    private void submit() {
        tvError.setVisibility(View.GONE);
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        String password = etPassword.getText().toString();
        if (signUp) signUpWithEmail(email, password);
        else signInWithEmail(email, password);
    }

    private void signUpWithEmail(String email, String password) {
        String name = etName.getText().toString().trim();
        if (name.isEmpty()) { showError("Enter your name."); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showError("Enter a valid email address."); return; }
        if (password.length() < 6) { showError("Password must be at least 6 characters."); return; }
        if (!password.equals(etConfirm.getText().toString())) { showError("Passwords do not match."); return; }
        if (email.equals(DemoSeeder.EMAIL)) { showError("Use a different email address."); return; }

        setBusy(true, null);
        FirebaseAuth auth = FirebaseAuth.getInstance();
        auth.createUserWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            FirebaseUser fu = task.isSuccessful() && task.getResult() != null ? task.getResult().getUser() : null;
            if (fu == null) {
                if (task.getException() instanceof FirebaseAuthUserCollisionException) {
                    resumeUnverified(email, password); // maybe an earlier sign-up that was never verified
                    return;
                }
                setBusy(false, null);
                showError(signUpError(task.getException()));
                return;
            }
            fu.updateProfile(new UserProfileChangeRequest.Builder().setDisplayName(name).build());
            fu.sendEmailVerification().addOnCompleteListener(this, sent -> {
                setBusy(false, null);
                showVerify(true, sent.isSuccessful()
                        ? "We sent a link to " + email + ". Open it, then tap the button below."
                        : "Account created, but the email was not sent. Tap Resend below.");
            });
        });
    }

    /** The email is already registered: if it was never verified and the password matches, send a new link. */
    private void resumeUnverified(String email, String password) {
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            FirebaseUser fu = task.isSuccessful() && task.getResult() != null ? task.getResult().getUser() : null;
            if (fu != null && !fu.isEmailVerified()) {
                fu.sendEmailVerification().addOnCompleteListener(this, sent -> {
                    setBusy(false, null);
                    showVerify(true, "We sent a new link to " + email + ". Open it, then tap the button below.");
                });
                return;
            }
            setBusy(false, null);
            if (fu != null) FirebaseAuth.getInstance().signOut();
            showError("An account with this email already exists. Try signing in.");
        });
    }

    private void signInWithEmail(String email, String password) {
        if (email.equals(DemoSeeder.EMAIL)) { localSignIn(email, password); return; } // the built-in demo account
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showError("Enter a valid email address."); return; }
        if (password.isEmpty()) { showError("Enter your password."); return; }

        setBusy(true, null);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(email, password).addOnCompleteListener(this, task -> {
            FirebaseUser fu = task.isSuccessful() && task.getResult() != null ? task.getResult().getUser() : null;
            if (fu != null) {
                if (fu.isEmailVerified()) {
                    finishCloudSignIn(fu);
                } else {
                    setBusy(false, null);
                    showVerify(true, "Not verified yet. Open the link we sent to " + email + ", then tap the button below.");
                }
                return;
            }
            setBusy(false, null);
            if (task.getException() instanceof FirebaseNetworkException) {
                showError("No internet connection. Please try again.");
                return;
            }
            // Accounts made on this phone before email verification existed still sign in here.
            localSignIn(email, password);
        });
    }

    /** Signs in with an account stored only on this phone (the demo account and older accounts). */
    private void localSignIn(String email, String password) {
        try {
            User user = app.getUsers().login(email, password);
            app.getSession().signIn(user);
            openMain();
        } catch (AuthException e) {
            showError(e.getMessage());
        }
    }

    private void forgotPassword() {
        String email = etEmail.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) { showError("Type your email above first, then tap Forgot password."); return; }
        tvError.setVisibility(View.GONE);
        FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(this, task -> Toast.makeText(this,
                task.getException() instanceof FirebaseNetworkException ? "No internet connection."
                        : "If that email has an account, a reset link was sent. Check Spam too.", Toast.LENGTH_LONG).show());
    }

    private void checkVerified() {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (fu == null) {
            showVerify(false, null);
            showError("Please sign in again.");
            return;
        }
        setBusy(true, null);
        fu.reload().addOnCompleteListener(this, task -> {
            FirebaseUser now = FirebaseAuth.getInstance().getCurrentUser();
            if (task.isSuccessful() && now != null && now.isEmailVerified()) {
                // get a fresh sign-in token, so the server also sees the email as verified
                now.getIdToken(true).addOnCompleteListener(this, t -> finishCloudSignIn(now));
            } else {
                setBusy(false, null);
                Toast.makeText(this, "Not verified yet. Open the link in your email first.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private void resendVerification() {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (fu == null) return;
        fu.sendEmailVerification().addOnCompleteListener(this, task -> Toast.makeText(this,
                task.isSuccessful() ? "Verification email sent. Check your inbox and Spam."
                        : "Please wait a moment before asking for another email.", Toast.LENGTH_LONG).show());
    }

    private String signUpError(Exception e) {
        if (e instanceof FirebaseAuthUserCollisionException) return "An account with this email already exists. Try signing in.";
        if (e instanceof FirebaseAuthWeakPasswordException) return "Choose a stronger password of at least 6 characters.";
        if (e instanceof FirebaseAuthInvalidCredentialsException) return "Enter a valid email address.";
        if (e instanceof FirebaseNetworkException) return "No internet connection. Please try again.";
        return "Could not create the account. Please try again.";
    }

    /** Shows or hides the "check your email" panel. */
    private void showVerify(boolean show, String message) {
        llVerify.setVisibility(show ? View.VISIBLE : View.GONE);
        if (message != null) tvVerifyMsg.setText(message);
        int others = show ? View.GONE : View.VISIBLE;
        btnSubmit.setVisibility(others);
        btnGoogle.setVisibility(others);
        btnGuest.setVisibility(others);
        tvForgot.setVisibility(show || signUp ? View.GONE : View.VISIBLE);
    }

    // ---------------------------------------------------------------- Google sign-in

    private void startGoogle() {
        tvError.setVisibility(View.GONE);
        setBusy(true, "Opening Google…");
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(this, gso);
        // Sign out first so Google always lets the student choose an account.
        client.signOut().addOnCompleteListener(t -> googleLauncher.launch(client.getSignInIntent()));
    }

    private void onGoogleResult(Intent data) {
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data)
                    .getResult(ApiException.class);
            signInToFirebase(account.getIdToken());
        } catch (ApiException e) {
            setBusy(false, null);
            if (e.getStatusCode() != 12501) { // 12501 = the student closed the window
                showError("Google sign-in failed (code " + e.getStatusCode() + "). Please try again.");
            }
        }
    }

    private void signInToFirebase(String idToken) {
        setBusy(true, "Signing in…");
        AuthCredential credential = GoogleAuthProvider.getCredential(idToken, null);
        FirebaseAuth.getInstance().signInWithCredential(credential).addOnCompleteListener(this, task -> {
            FirebaseUser fu = task.isSuccessful() && task.getResult() != null ? task.getResult().getUser() : null;
            if (fu == null || fu.getEmail() == null) {
                setBusy(false, null);
                showError("Could not sign in with Google. Check your internet and try again.");
                return;
            }
            finishCloudSignIn(fu);
        });
    }

    // ---------------------------------------------------------------- shared

    /** A verified cloud account (Google or email): link it to a local student, then sync and open. */
    private void finishCloudSignIn(FirebaseUser fu) {
        long localId = app.getCourses().cloud().ensureLocalUser(fu);
        if (carry) app.getCourses().moveUser(User.GUEST_ID, localId);
        User user = app.getUsers().findById(localId);
        app.getSession().signIn(user);
        setBusy(true, "Syncing your grades…");
        syncThenOpen(localId);
    }

    /** Downloads the cloud grades and rules, then opens the app. Opens anyway after 8 seconds. */
    private void syncThenOpen(long userId) {
        final boolean[] finished = {false};
        final Handler handler = new Handler(Looper.getMainLooper());
        final Runnable timeout = () -> {
            if (!finished[0]) {
                finished[0] = true;
                openMain();
            }
        };
        handler.postDelayed(timeout, 8000);
        app.getCourses().cloud().pull(userId, (ok, message) ->
                // then the school's honors rules, so the phone and the website agree
                new PolicyStore(this, app.getCourses().cloud()).pull(userId, () ->
                        // and the settings and profile picture
                        new PrefsSync(app).pull(app.getUsers().findById(userId), () -> {
                            if (finished[0]) return;
                            finished[0] = true;
                            handler.removeCallbacks(timeout);
                            if (!ok && message != null) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                            openMain();
                        })));
    }

    private void setBusy(boolean busy, String googleText) {
        btnSubmit.setEnabled(!busy);
        btnGoogle.setEnabled(!busy);
        btnGuest.setEnabled(!busy);
        btnVerified.setEnabled(!busy);
        btnResend.setEnabled(!busy);
        btnGoogle.setText(busy && googleText != null ? googleText : GOOGLE_TEXT);
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void startGuest() {
        if (!carry) {
            app.getCourses().clearUser(User.GUEST_ID);
            PhotoStore.delete(this, User.GUEST_ID);
            app.getSettings().setGuestAvatar("");
        }
        app.getSession().signInAsGuest();
        openMain();
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}