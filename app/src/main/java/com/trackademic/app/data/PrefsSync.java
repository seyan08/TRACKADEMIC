package com.trackademic.app.data;

import android.content.Context;

import androidx.appcompat.app.AppCompatDelegate;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.Map;

import com.trackademic.app.TrackademicApp;
import com.trackademic.app.logic.FormulaType;
import com.trackademic.app.logic.HonorsPolicy;
import com.trackademic.app.model.User;

/**
 * Keeps the settings the same on the phone and the website: dark mode, grade formula, avatar,
 * profile photo and the honors confirmations. They live in Firestore at users/{uid}/settings/prefs.
 */
public class PrefsSync {
    private final Context ctx;
    private final SettingsStore settings;
    private final CloudSync cloud;
    private final SessionManager session;

    public PrefsSync(TrackademicApp app) {
        this.ctx = app.getApplicationContext();
        this.settings = app.getSettings();
        this.cloud = app.getCourses().cloud();
        this.session = app.getSession();
    }

    private DocumentReference doc() {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (fu == null) return null;
        return FirebaseFirestore.getInstance().collection("users").document(fu.getUid())
                .collection("settings").document("prefs");
    }

    private boolean syncs(User u) {
        return u != null && !u.isGuest() && cloud.isCloudUser(u.getId()) && doc() != null;
    }

    /** Uploads this phone's settings (only for a signed-in cloud account). */
    public void push() {
        User u = session.getCurrentUser();
        if (!syncs(u)) return;
        Map<String, Object> m = new HashMap<>();
        m.put("dark", settings.isDarkMode());
        m.put("formulaType", settings.getFormulaType().name());
        m.put("base", settings.getCustomBase());
        m.put("mult", settings.getCustomMultiplier());
        m.put("excluded", settings.getExcluded());
        m.put("rulesAsked", settings.isRulesAsked(u.getId()));
        m.put("avatar", u.getAvatarId());
        m.put("photo", PhotoStore.toDataUrl(ctx, u.getId()));
        Map<String, Object> ok = new HashMap<>();
        for (HonorsPolicy.Extra e : new PolicyStore(ctx, cloud).get(u.getId()).getExtras()) {
            ok.put(e.getId(), settings.isConfirmed(u.getId(), e.getId()));
        }
        m.put("ok", ok);
        doc().set(m, SetOptions.merge());
    }

    /** Downloads the settings saved in the cloud, applies them, then runs {@code done}. */
    public void pull(User u, Runnable done) {
        if (!syncs(u)) {
            done.run();
            return;
        }
        doc().get().addOnCompleteListener(task -> {
            try {
                if (task.isSuccessful() && task.getResult() != null) {
                    DocumentSnapshot d = task.getResult();
                    if (d.exists()) apply(u, d);
                    push(); // anything that exists only on this phone goes up too
                }
            } catch (RuntimeException ignored) {
                // keep what is on the phone
            }
            done.run();
        });
    }

    private void apply(User u, DocumentSnapshot d) {
        Boolean dark = d.getBoolean("dark");
        if (dark != null) {
            settings.setDarkMode(dark);
            AppCompatDelegate.setDefaultNightMode(dark ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        }
        String formula = d.getString("formulaType");
        if (formula != null) settings.setFormulaType(FormulaType.fromName(formula));
        Object base = d.get("base");
        if (base != null) settings.setCustomBase(String.valueOf(base));
        Object mult = d.get("mult");
        if (mult != null) settings.setCustomMultiplier(String.valueOf(mult));
        Object excl = d.get("excluded");
        if (excl != null) settings.setExcluded(String.valueOf(excl));
        Boolean asked = d.getBoolean("rulesAsked");
        if (asked != null && asked) settings.setRulesAsked(u.getId());

        String photo = d.getString("photo");
        String avatar = d.getString("avatar");
        if (photo != null && !photo.isEmpty()) {
            try {
                PhotoStore.saveDataUrl(ctx, u.getId(), photo);
                session.saveAvatar(u, "");
            } catch (java.io.IOException ignored) {
                // keep the current picture
            }
        } else if (avatar != null && (d.contains("photo") || !PhotoStore.exists(ctx, u.getId()))) {
            PhotoStore.delete(ctx, u.getId());
            session.saveAvatar(u, avatar);
        }

        Object ok = d.get("ok");
        if (ok instanceof Map) {
            for (Map.Entry<?, ?> e : ((Map<?, ?>) ok).entrySet()) {
                if (e.getKey() instanceof String && e.getValue() instanceof Boolean) {
                    settings.setConfirmed(u.getId(), (String) e.getKey(), (Boolean) e.getValue());
                }
            }
        }
    }
}