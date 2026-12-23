package com.trackademic.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.trackademic.app.logic.FormulaType;

/** Small preferences: dark mode, transmutation formula, who is signed in. */
public class SettingsStore {
    private static final String FILE = "trackademic_prefs";
    private static final String DARK = "dark_mode";
    private static final String FORMULA = "formula_type";
    private static final String BASE = "formula_base";
    private static final String MULT = "formula_multiplier";
    private static final String SESSION = "session_user";
    public static final long NO_SESSION = -1;

    private final SharedPreferences prefs;

    public SettingsStore(Context context) {
        prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean isDarkMode() { return prefs.getBoolean(DARK, false); }
    public void setDarkMode(boolean on) { prefs.edit().putBoolean(DARK, on).apply(); }

    public FormulaType getFormulaType() { return FormulaType.fromName(prefs.getString(FORMULA, "DEFAULT")); }
    public void setFormulaType(FormulaType t) { prefs.edit().putString(FORMULA, t.name()).apply(); }

    public String getCustomBase() { return prefs.getString(BASE, "37.5"); }
    public void setCustomBase(String v) { prefs.edit().putString(BASE, v).apply(); }
    public String getCustomMultiplier() { return prefs.getString(MULT, "0.625"); }
    public void setCustomMultiplier(String v) { prefs.edit().putString(MULT, v).apply(); }

    /** Words in a course name that keep it out of the GWA, written as a comma list (NSTP, PATHFIT by default). */
    public String getExcluded() { return prefs.getString("excluded_words", "NSTP, PATHFIT"); }
    public void setExcluded(String v) { prefs.edit().putString("excluded_words", v == null ? "" : v).apply(); }
    /** The listed word found in this course name, or null when the course counts. */
    public String findExcluded(String courseName) {
        String name = courseName == null ? "" : courseName.toUpperCase(java.util.Locale.ROOT);
        for (String w : getExcluded().split(",")) {
            String k = w.trim().toUpperCase(java.util.Locale.ROOT);
            if (!k.isEmpty() && name.contains(k)) return k;
        }
        return null;
    }

    /** Whether this student has already been asked to set up their school rules. */
    public boolean isRulesAsked(long userId) { return prefs.getBoolean("rules_asked_" + userId, false); }
    public void setRulesAsked(long userId) { prefs.edit().putBoolean("rules_asked_" + userId, true).apply(); }

    public long getSessionUserId() { return prefs.getLong(SESSION, NO_SESSION); }
    public void setSessionUserId(long id) { prefs.edit().putLong(SESSION, id).apply(); }

    public String getGuestAvatar() { return prefs.getString("guest_avatar", ""); }
    public void setGuestAvatar(String id) { prefs.edit().putString("guest_avatar", id).apply(); }

    /** Per-student yes/no answers such as residency and regular load. */
    public boolean isConfirmed(long userId, String key) { return prefs.getBoolean(key + "_" + userId, false); }
    public void setConfirmed(long userId, String key, boolean value) {
        prefs.edit().putBoolean(key + "_" + userId, value).apply();
    }
}