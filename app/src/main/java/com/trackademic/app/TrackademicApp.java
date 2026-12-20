package com.trackademic.app;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import java.util.ArrayList;
import java.util.List;

import com.trackademic.app.data.CourseRepository;
import com.trackademic.app.data.DbHelper;
import com.trackademic.app.data.DemoSeeder;
import com.trackademic.app.data.SessionManager;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.data.UserRepository;
import com.trackademic.app.model.ScoreComponent;

/** Creates the shared objects once, so every screen uses the same database and settings. */
public class TrackademicApp extends Application {
    private SettingsStore settings;
    private UserRepository users;
    private CourseRepository courses;
    private SessionManager session;
    private final List<ScoreComponent> projectRows = new ArrayList<>();

    @Override
    public void onCreate() {
        super.onCreate();
        DbHelper helper = new DbHelper(this);
        settings = new SettingsStore(this);
        users = new UserRepository(helper);
        courses = new CourseRepository(helper);
        session = new SessionManager(settings, users);

        AppCompatDelegate.setDefaultNightMode(
                settings.isDarkMode() ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        DemoSeeder.seedIfNeeded(users, courses);

        projectRows.add(new ScoreComponent("Quizzes", "45", "50", "20"));
        projectRows.add(new ScoreComponent("Laboratory", "88", "100", "20"));
        projectRows.add(new ScoreComponent("Midterm exam", "78", "100", "30"));
        projectRows.add(new ScoreComponent("Final exam", "", "100", "30"));
    }

    public SettingsStore getSettings() { return settings; }
    public UserRepository getUsers() { return users; }
    public CourseRepository getCourses() { return courses; }
    public SessionManager getSession() { return session; }
    public List<ScoreComponent> getProjectRows() { return projectRows; }
}
