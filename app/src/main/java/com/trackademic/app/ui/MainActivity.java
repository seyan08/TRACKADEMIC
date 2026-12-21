package com.trackademic.app.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import com.trackademic.app.R;
import com.trackademic.app.TrackademicApp;

/** Hosts the four tabs; Settings opens from the avatar on Home. */
public class MainActivity extends AppCompatActivity {
    private BottomNavigationView nav;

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
        nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            show(item.getItemId());
            return true;
        });
        nav.setOnItemReselectedListener(item -> show(item.getItemId()));
        if (savedInstanceState == null) nav.setSelectedItemId(R.id.nav_home);
    }

    /** Lets a fragment jump to another tab. */
    public void navigateTo(int menuId) {
        if (menuId == R.id.nav_settings) {
            show(menuId); // Settings has no tab; it opens from the avatar on Home
        } else {
            nav.setSelectedItemId(menuId);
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
