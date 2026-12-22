package com.trackademic.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.trackademic.app.logic.HonorsEvaluator;
import com.trackademic.app.logic.HonorsPolicy;
import com.trackademic.app.logic.HonorsResult;
import com.trackademic.app.model.Course;

/**
 * Saves each student's Latin honors rules on the phone. For a Google account the rules are also
 * saved in Firestore (users/{uid}/settings/prefs, field "policy"), so the website shows the same rules.
 */
public class PolicyStore {
    private static final String FILE = "trackademic_policy";

    private final SharedPreferences prefs;
    private final CloudSync cloud;

    public PolicyStore(Context context, CloudSync cloud) {
        this.prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        this.cloud = cloud;
    }

    /** The student's own rules, or the default rules when none were saved. */
    public HonorsPolicy get(long userId) {
        return HonorsPolicy.fromJson(prefs.getString(key(userId), ""));
    }

    public void save(long userId, HonorsPolicy policy) {
        String json = policy.toJson();
        prefs.edit().putString(key(userId), json).apply();
        if (cloud.isCloudUser(userId)) {
            Map<String, Object> data = new HashMap<>();
            data.put("policy", json);
            settingsDoc().set(data, SetOptions.merge());
        }
    }

    /** Checks the courses against this student's rules. */
    public HonorsResult evaluate(long userId, List<Course> courses, SettingsStore settings) {
        return HonorsEvaluator.evaluate(courses, get(userId), id -> settings.isConfirmed(userId, id));
    }

    /** Downloads the rules saved in the cloud (if any), then runs {@code done}. */
    public void pull(long userId, Runnable done) {
        if (!cloud.isCloudUser(userId)) {
            done.run();
            return;
        }
        settingsDoc().get().addOnCompleteListener(task -> {
            try {
                if (task.isSuccessful() && task.getResult() != null) {
                    String json = task.getResult().exists() ? task.getResult().getString("policy") : null;
                    if (json != null && !json.trim().isEmpty()) {
                        prefs.edit().putString(key(userId), HonorsPolicy.fromJson(json).toJson()).apply();
                    } else if (!get(userId).isDefault()) {
                        save(userId, get(userId)); // rules made on this phone before: upload them
                    }
                }
            } catch (RuntimeException ignored) {
                // keep the rules saved on the phone
            }
            done.run();
        });
    }

    private DocumentReference settingsDoc() {
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        return FirebaseFirestore.getInstance().collection("users").document(fu.getUid())
                .collection("settings").document("prefs");
    }

    private static String key(long userId) {
        return "policy_" + userId;
    }
}