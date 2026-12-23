package com.trackademic.app.ui;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;
import com.trackademic.app.data.AuthException;
import com.trackademic.app.data.DemoSeeder;
import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.model.User;

/** Change password and delete account, for email accounts, Google accounts and phone-only accounts. */
public class AccountActions {
    private final Fragment fragment;
    private final ActivityResultLauncher<Intent> googleLauncher;
    private boolean googleBusy;
    private Runnable onChanged;
    /** What to do once Google has confirmed it is the same person. */
    private enum Pending { NONE, DELETE, LINK }
    private Pending pending = Pending.NONE;
    private String pendingPassword;

    /** Called after the account changes (for example a password was added), so the screen can refresh. */
    public void setOnChanged(Runnable r) { onChanged = r; }

    public AccountActions(Fragment fragment) {
        this.fragment = fragment;
        this.googleLauncher = fragment.registerForActivityResult(new ActivityResultContracts.StartActivityForResult(),
                result -> onGoogleResult(result.getData()));
    }

    // ------------------------------------------------------------------ who can do what

    private TrackademicApp app() { return (TrackademicApp) fragment.requireActivity().getApplication(); }
    private Context ctx() { return fragment.requireContext(); }

    private User user() { return app().getSession().getCurrentUser(); }

    private boolean isDemo(User u) { return u != null && DemoSeeder.EMAIL.equalsIgnoreCase(u.getEmail()); }

    private boolean isCloud(User u) { return u != null && !u.isGuest() && app().getCourses().cloud().isCloudUser(u.getId()); }

    private boolean hasProvider(String id) {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (fu == null) return false;
        for (com.google.firebase.auth.UserInfo info : fu.getProviderData()) {
            if (id.equals(info.getProviderId())) return true;
        }
        return false;
    }

    /** Google-only accounts have no password here, and guests have no account. */
    public boolean canChangePassword() {
        User u = user();
        if (u == null || u.isGuest() || isDemo(u)) return false;
        return !isCloud(u) || hasProvider("password");
    }

    /** A Google-only account can add a password to be more secure. */
    public boolean canAddPassword() {
        User u = user();
        return u != null && !u.isGuest() && !isDemo(u) && isCloud(u) && !hasProvider("password");
    }

    /** "Signed in with Google", "Signed in with email" and so on, for the Account tab. */
    public String signInMethod() {
        User u = user();
        if (u == null || u.isGuest()) return "Guest mode. Your grades are saved only on this phone.";
        String email = u.getEmail();
        if (!isCloud(u)) return email + " · account stored on this phone";
        boolean google = hasProvider("google.com"), pw = hasProvider("password");
        String how = google && pw ? "Google and password" : google ? "Google" : "email and password";
        return email + " · signed in with " + how;
    }

    public boolean canDelete() {
        User u = user();
        return u != null && !u.isGuest() && !isDemo(u);
    }

    // ------------------------------------------------------------------ change password

    public void changePassword() {
        User u = user();
        if (u == null) return;
        LinearLayout box = box();
        EditText cur = field("Current password");
        EditText pw = field("New password (at least 6 characters)");
        PasswordEye.attach(pw);
        EditText pw2 = field("Confirm new password");
        TextView err = error();
        box.addView(cur); box.addView(pw); box.addView(pw2); box.addView(err);
        if (isCloud(u)) box.addView(forgotLink());

        AlertDialog d = new MaterialAlertDialogBuilder(ctx())
                .setTitle("Change password")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String oldPw = cur.getText().toString(), newPw = pw.getText().toString();
            if (oldPw.isEmpty()) { show(err, "Enter your current password."); return; }
            if (newPw.length() < 6) { show(err, "New password must be at least 6 characters."); return; }
            if (!newPw.equals(pw2.getText().toString())) { show(err, "Passwords do not match."); return; }
            if (newPw.equals(oldPw)) { show(err, "Choose a password different from the current one."); return; }
            d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);

            if (isCloud(u)) {
                FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
                if (fu == null || fu.getEmail() == null) { show(err, "Please sign in again."); return; }
                AuthCredential cred = EmailAuthProvider.getCredential(fu.getEmail(), oldPw);
                fu.reauthenticate(cred).addOnCompleteListener(t1 -> {
                    if (!t1.isSuccessful()) {
                        d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        show(err, reauthError(t1.getException()));
                        return;
                    }
                    fu.updatePassword(newPw).addOnCompleteListener(t2 -> {
                        if (t2.isSuccessful()) {
                            app().getUsers().setPassword(u.getId(), newPw); // keep the phone copy in step
                            d.dismiss();
                            Toast.makeText(ctx(), "Password updated.", Toast.LENGTH_LONG).show();
                        } else {
                            d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            show(err, t2.getException() instanceof FirebaseAuthWeakPasswordException
                                    ? "Choose a stronger password." : reauthError(t2.getException()));
                        }
                    });
                });
            } else {
                try {
                    app().getUsers().verifyPassword(u.getId(), oldPw);
                    app().getUsers().setPassword(u.getId(), newPw);
                    d.dismiss();
                    Toast.makeText(ctx(), "Password updated.", Toast.LENGTH_LONG).show();
                } catch (AuthException e) {
                    d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    show(err, "Current password is incorrect.");
                }
            }
        }));
        d.show();
    }

    // ------------------------------------------------------------------ add a password (Google accounts)

    public void addPassword() {
        if (!canAddPassword()) return;
        LinearLayout box = box();
        EditText pw = field("New password (at least 6 characters)");
        PasswordEye.attach(pw);
        EditText pw2 = field("Re-enter password");
        TextView err = error();
        box.addView(pw); box.addView(pw2); box.addView(err);
        AlertDialog d = new MaterialAlertDialogBuilder(ctx())
                .setTitle("Add a password")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Continue with Google", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String p1 = pw.getText().toString();
            if (p1.length() < 6) { show(err, "Password must be at least 6 characters."); return; }
            if (!p1.equals(pw2.getText().toString())) { show(err, "Passwords do not match."); return; }
            d.dismiss();
            pendingPassword = p1;
            pending = Pending.LINK;
            startGoogleReauth(); // Google confirms it is you, then the password is added
        }));
        d.show();
    }

    // ------------------------------------------------------------------ delete account

    public void deleteAccount() {
        User u = user();
        if (u == null) return;
        boolean google = isCloud(u) && !hasProvider("password");
        LinearLayout box = box();
        TextView msg = new TextView(ctx());
        msg.setText("This permanently deletes your account, all your grades and your saved school rules"
                + (isCloud(u) ? ", on this phone and in the cloud (the website too)" : " from this phone")
                + ". This cannot be undone.");
        msg.setTextSize(15);
        box.addView(msg);
        EditText pw = null;
        if (!google) {
            pw = field("Enter your password to confirm");
            box.addView(pw);
            if (isCloud(u)) box.addView(forgotLink());
        } else {
            TextView note = new TextView(ctx());
            note.setText("You sign in with Google, so there is no password. Tap the button to confirm with your Google account.");
            note.setTextSize(13);
            note.setPadding(0, UiUtils.dp(ctx(), 10), 0, 0);
            box.addView(note);
        }
        TextView err = error();
        box.addView(err);
        final EditText pwField = pw;

        AlertDialog d = new MaterialAlertDialogBuilder(ctx())
                .setTitle("Delete account?")
                .setView(box)
                .setNegativeButton("Cancel", null)
                .setPositiveButton(google ? "Continue with Google" : "Delete forever", null)
                .create();
        d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            if (google) {
                d.dismiss();
                pending = Pending.DELETE;
                startGoogleReauth();
                return;
            }
            String password = pwField.getText().toString();
            if (password.isEmpty()) { show(err, "Enter your password."); return; }
            d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(false);
            if (isCloud(u)) {
                FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
                if (fu == null || fu.getEmail() == null) { show(err, "Please sign in again."); return; }
                fu.reauthenticate(EmailAuthProvider.getCredential(fu.getEmail(), password)).addOnCompleteListener(t -> {
                    if (!t.isSuccessful()) {
                        d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                        show(err, reauthError(t.getException()));
                        return;
                    }
                    d.dismiss();
                    wipeCloudThenLocal(u, fu);
                });
            } else {
                try {
                    app().getUsers().verifyPassword(u.getId(), password);
                } catch (AuthException e) {
                    d.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                    show(err, "Password is incorrect.");
                    return;
                }
                d.dismiss();
                wipeLocal(u);
            }
        }));
        d.show();
    }

    private void startGoogleReauth() {
        if (googleBusy) return;
        googleBusy = true;
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(ctx().getString(R.string.default_web_client_id))
                .requestEmail()
                .build();
        GoogleSignInClient client = GoogleSignIn.getClient(ctx(), gso);
        client.signOut().addOnCompleteListener(t -> googleLauncher.launch(client.getSignInIntent()));
    }

    private void onGoogleResult(Intent data) {
        if (!googleBusy) return;
        googleBusy = false;
        User u = user();
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (u == null || fu == null) { pending = Pending.NONE; return; }
        try {
            GoogleSignInAccount account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException.class);
            AuthCredential cred = GoogleAuthProvider.getCredential(account.getIdToken(), null);
            fu.reauthenticate(cred).addOnCompleteListener(t -> {
                if (!t.isSuccessful()) {
                    pending = Pending.NONE;
                    toast("Could not confirm it is you. Use the same Google account you signed in with.");
                    return;
                }
                if (pending == Pending.LINK && pendingPassword != null && fu.getEmail() != null) {
                    String pw = pendingPassword;
                    pendingPassword = null;
                    pending = Pending.NONE;
                    fu.linkWithCredential(EmailAuthProvider.getCredential(fu.getEmail(), pw)).addOnCompleteListener(t2 -> {
                        if (t2.isSuccessful()) {
                            app().getUsers().setPassword(u.getId(), pw);
                            toast("Password added. You can now sign in with your email too.");
                            if (onChanged != null) onChanged.run();
                        } else {
                            toast(t2.getException() instanceof FirebaseNetworkException
                                    ? "No internet connection. Please try again." : "Could not add the password. Please try again.");
                        }
                    });
                } else if (pending == Pending.DELETE) {
                    pending = Pending.NONE;
                    wipeCloudThenLocal(u, fu);
                }
            });
        } catch (ApiException e) {
            pending = Pending.NONE;
            pendingPassword = null;
            if (e.getStatusCode() != 12501) toast("Google sign-in failed (code " + e.getStatusCode() + ").");
        }
    }

    /** Deletes the cloud grades and rules, then the sign-in itself, then the phone copy. */
    private void wipeCloudThenLocal(User u, FirebaseUser fu) {
        Toast.makeText(ctx(), "Deleting your account…", Toast.LENGTH_SHORT).show();
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String uid = fu.getUid();
        db.collection("users").document(uid).collection("courses").get().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                toast("Could not reach the cloud. Check your internet and try again.");
                return;
            }
            WriteBatch batch = db.batch();
            for (com.google.firebase.firestore.DocumentSnapshot doc : task.getResult().getDocuments()) batch.delete(doc.getReference());
            batch.delete(db.collection("users").document(uid).collection("settings").document("prefs"));
            batch.commit().addOnCompleteListener(t2 -> {
                if (!t2.isSuccessful()) { toast("Could not delete your cloud data. Please try again."); return; }
                fu.delete().addOnCompleteListener(t3 -> {
                    if (t3.isSuccessful()) {
                        wipeLocal(u);
                    } else {
                        toast(t3.getException() instanceof FirebaseNetworkException
                                ? "No internet connection. Please try again."
                                : "Your grades were deleted, but the sign-in could not be removed. Please try again.");
                    }
                });
            });
        });
    }

    /** Removes everything about this student from the phone and returns to the sign-in screen. */
    private void wipeLocal(User u) {
        Context c = ctx();
        long id = u.getId();
        app().getCourses().clearUser(id);
        PhotoStore.delete(c, id);
        SharedPreferences policy = c.getSharedPreferences("trackademic_policy", Context.MODE_PRIVATE);
        policy.edit().remove("policy_" + id).apply();
        app().getSession().signOut();
        app().getUsers().deleteUser(id);
        Toast.makeText(c, "Your account was deleted.", Toast.LENGTH_LONG).show();
        Intent i = new Intent(c, AuthActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        fragment.startActivity(i);
    }

    // ------------------------------------------------------------------ small helpers

    private String reauthError(Exception e) {
        if (e instanceof FirebaseNetworkException) return "No internet connection. Please try again.";
        if (e instanceof com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
                || e instanceof com.google.firebase.auth.FirebaseAuthInvalidUserException) return "Current password is incorrect.";
        if (e instanceof com.google.firebase.FirebaseTooManyRequestsException) return "Too many tries. Please wait a few minutes.";
        return "Something went wrong. Please try again.";
    }

    private void toast(String m) { if (fragment.isAdded()) Toast.makeText(ctx(), m, Toast.LENGTH_LONG).show(); }

    private LinearLayout box() {
        LinearLayout box = new LinearLayout(ctx());
        box.setOrientation(LinearLayout.VERTICAL);
        int p = UiUtils.dp(ctx(), 22);
        box.setPadding(p, UiUtils.dp(ctx(), 8), p, 0);
        return box;
    }

    private EditText field(String hint) {
        EditText e = new EditText(ctx());
        e.setHint(hint);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        return e;
    }

    private TextView forgotLink() {
        TextView t = new TextView(ctx());
        t.setText("Forgot password?");
        t.setTextColor(UiUtils.color(ctx(), R.color.brandGreen));
        t.setTextSize(14);
        t.setPadding(0, UiUtils.dp(ctx(), 12), 0, UiUtils.dp(ctx(), 4));
        t.setOnClickListener(v -> {
            FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
            if (fu == null || fu.getEmail() == null) return;
            FirebaseAuth.getInstance().sendPasswordResetEmail(fu.getEmail()).addOnCompleteListener(task ->
                    toast("A reset link was sent to " + fu.getEmail() + ". Check Spam too."));
        });
        return t;
    }

    private TextView error() {
        TextView t = new TextView(ctx());
        t.setTextColor(0xFFB3261E);
        t.setTextSize(13);
        t.setPadding(0, UiUtils.dp(ctx(), 8), 0, 0);
        t.setVisibility(android.view.View.GONE);
        return t;
    }

    private void show(TextView err, String m) {
        err.setText(m);
        err.setVisibility(android.view.View.VISIBLE);
    }
}