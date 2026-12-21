package com.trackademic.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;
import com.trackademic.app.data.AuthException;
import com.trackademic.app.data.DemoSeeder;
import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.model.User;

/** Sign in, sign up, demo account and guest mode. */
public class AuthActivity extends AppCompatActivity {
    public static final String EXTRA_CARRY = "carry_guest_data";

    private TrackademicApp app;
    private boolean signUp;
    private boolean carry;

    private LinearLayout llName, llConfirm;
    private EditText etName, etEmail, etPassword, etConfirm;
    private TextView tvTitle, tvError, tvCarry;
    private MaterialButton btnSubmit;
    private MaterialButtonToggleGroup toggle;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        app = (TrackademicApp) getApplication();
        carry = getIntent().getBooleanExtra(EXTRA_CARRY, false);
        if (!carry && app.getSession().isSignedIn()) {
            openMain();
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

        toggle.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) setMode(checkedId == R.id.btnModeUp);
        });
        toggle.check(carry ? R.id.btnModeUp : R.id.btnModeIn);

        btnSubmit.setOnClickListener(v -> submit());
        findViewById(R.id.btnDemo).setOnClickListener(v -> {
            toggle.check(R.id.btnModeIn);
            etEmail.setText(DemoSeeder.EMAIL);
            etPassword.setText(DemoSeeder.PASSWORD);
        });
        findViewById(R.id.btnGuest).setOnClickListener(v -> startGuest());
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
            tvError.setText(e.getMessage());
            tvError.setVisibility(View.VISIBLE);
        }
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