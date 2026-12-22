package com.trackademic.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;
import com.trackademic.app.data.AuthException;
import com.trackademic.app.data.DemoSeeder;
import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.data.PolicyStore;
import com.trackademic.app.model.User;

/** Sign in with Google, email sign in/up, demo account and guest mode. */
public class AuthActivity extends AppCompatActivity {
    public static final String EXTRA_CARRY = "carry_guest_data";
    private static final String GOOGLE_TEXT = "Continue with Google";

    private TrackademicApp app;
    private boolean signUp;
    private boolean carry;

    private LinearLayout llName, llConfirm;
    private EditText etName, etEmail, etPassword, etConfirm;
    private TextView tvTitle, tvError, tvCarry;
    private MaterialButton btnSubmit, btnGoogle, btnDemo, btnGuest;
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
            openMain(); // guest or email account: nothing to sync
            return;
        }

        setContentView(R.layout.activity_auth);
        Fonts.applyHeadings(findViewById(android.R.id.content));

        toggle = findViewById(R.id.toggleMode);
        llName = findViewById(R.id.llName);
        llConfirm = findViewById(R.id.llConfirm);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirm = findViewById(R.id.etConfirm);
        tvTitle = findViewById(R.id.tvAuthTitle);
        tvError = findViewById(R.id.tvAuthError);
        tvCarry = findViewById(R.id.tvCarry);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnGoogle = findViewById(R.id.btnGoogle);
        btnDemo = findViewById(R.id.btnDemo);
        btnGuest = findViewById(R.id.btnGuest);

        if (signedIn) {
            // Already signed in with Google: refresh the grades from the cloud, then open the app.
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
        btnDemo.setOnClickListener(v -> {
            toggle.check(R.id.btnModeIn);
            etEmail.setText(DemoSeeder.EMAIL);
            etPassword.setText(DemoSeeder.PASSWORD);
        });
        btnGuest.setOnClickListener(v -> startGuest());
    }

    private void setMode(boolean up) {
        signUp = up;
        llName.setVisibility(up ? View.VISIBLE : View.GONE);
        llConfirm.setVisibility(up ? View.VISIBLE : View.GONE);
        tvCarry.setVisibility(up && carry ? View.VISIBLE : View.GONE);
        tvTitle.setText(up ? "Create your account" : "Welcome back");
        btnSubmit.setText(up ? "Create account" : "Sign in");
        etPassword.setText("");
        etConfirm.setText("");
        tvError.setVisibility(View.GONE);
    }

    private void submit() {
        try {
            String email = etEmail.getText().toString();
            String password = etPassword.getText().toString();
            User user;
            if (signUp) {
                user = app.getUsers().register(etName.getText().toString(), email, password,
                        etConfirm.getText().toString());
                if (carry) app.getCourses().moveUser(User.GUEST_ID, user.getId());
            } else {
                user = app.getUsers().login(email, password);
            }
            app.getSession().signIn(user);
            openMain();
        } catch (AuthException e) {
            showError(e.getMessage());
        }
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
            long localId = app.getCourses().cloud().ensureLocalUser(fu);
            if (carry) app.getCourses().moveUser(User.GUEST_ID, localId);
            User user = app.getUsers().findById(localId);
            app.getSession().signIn(user);
            setBusy(true, "Syncing your grades…");
            syncThenOpen(localId);
        });
    }

    /** Downloads the cloud grades, then opens the app. Opens anyway after 8 seconds. */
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
                new PolicyStore(this, app.getCourses().cloud()).pull(userId, () -> {
                    if (finished[0]) return;
                    finished[0] = true;
                    handler.removeCallbacks(timeout);
                    if (!ok && message != null) Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                    openMain();
                }));
    }

    // ---------------------------------------------------------------- helpers

    private void setBusy(boolean busy, String googleText) {
        btnSubmit.setEnabled(!busy);
        btnGoogle.setEnabled(!busy);
        btnDemo.setEnabled(!busy);
        btnGuest.setEnabled(!busy);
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