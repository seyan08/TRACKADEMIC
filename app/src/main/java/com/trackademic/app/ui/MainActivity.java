package com.trackademic.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;

/** Hosts the four tabs; Settings opens from the avatar on Home. */
public class MainActivity extends AppCompatActivity {
    private static final String KEY_TAB = "tab";

    private final int[] tabs = {R.id.nav_home, R.id.nav_grades, R.id.nav_honors, R.id.nav_project};
    private int current = R.id.nav_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TrackademicApp app = (TrackademicApp) getApplication();
        if (!app.getSession().isSignedIn()) {
            startActivity(new Intent(this, AuthActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);
        for (int id : tabs) {
            findViewById(id).setOnClickListener(v -> select(id));
        }
        if (savedInstanceState == null) {
            select(R.id.nav_home);
            askSchoolRules(app);
        } else {
            highlight(savedInstanceState.getInt(KEY_TAB, R.id.nav_home));
        }
    }

    /** The first time after an account is made: use the default school rules, or enter the school's own. */
    private void askSchoolRules(TrackademicApp app) {
        com.trackademic.app.model.User u = app.getSession().getCurrentUser();
        if (u == null || app.getSettings().isRulesAsked(u.getId())) return;
        boolean custom = !new com.trackademic.app.data.PolicyStore(this, app.getCourses().cloud()).get(u.getId()).isDefault();
        if (custom) { app.getSettings().setRulesAsked(u.getId()); return; }
        new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Set up your school rules")
                .setMessage("Latin honors, grade requirements and which courses count in your GWA differ by school. Use the common defaults, or enter your school's rules now. You can change them anytime under Honors.")
                .setCancelable(false)
                .setPositiveButton("Use default rules", (d, w) -> {
                    app.getSettings().setRulesAsked(u.getId());
                    new com.trackademic.app.data.PrefsSync(app).push();
                })
                .setNegativeButton("Enter my school's rules", (d, w) -> {
                    app.getSettings().setRulesAsked(u.getId());
                    new com.trackademic.app.data.PrefsSync(app).push();
                    highlight(R.id.nav_honors);
                    getSupportFragmentManager().beginTransaction().replace(R.id.container, new PolicyEditorFragment()).commit();
                })
                .show();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_TAB, current);
    }

    /** Lets a fragment jump to another tab (or to Settings). */
    public void navigateTo(int menuId) {
        if (menuId == R.id.nav_settings) {
            highlight(0); // Settings has no tab, so none is highlighted
            show(menuId);
        } else {
            select(menuId);
        }
    }

    private void select(int id) {
        highlight(id);
        show(id);
    }

    private void highlight(int id) {
        current = id;
        for (int tab : tabs) {
            findViewById(tab).setSelected(tab == id);
        }
    }

    private void show(int id) {
        Fragment f;
        if (id == R.id.nav_grades) f = new GradesFragment();
        else if (id == R.id.nav_honors) f = new HonorsFragment();
        else if (id == R.id.nav_project) f = new ProjectFragment();
        else if (id == R.id.nav_settings) f = new SettingsFragment();
        else f = new HomeFragment();
        getSupportFragmentManager().beginTransaction().replace(R.id.container, f).commit();
    }
}