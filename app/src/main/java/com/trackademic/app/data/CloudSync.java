package com.trackademic.app.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;

/**
 * Keeps the phone's database and Firestore (users/{uid}/courses) in step, so the app and the
 * website show the same grades. The local database stays the source the screens read from.
 */
public class CloudSync {
    public interface Done {
        void onDone(boolean ok, String message);
    }

    private final DbHelper helper;

    public CloudSync(DbHelper helper) {
        this.helper = helper;
    }

    /** True when this local student is the Google account that is signed in right now. */
    public boolean isCloudUser(long localUserId) {
        return cloudUid(localUserId) != null;
    }

    /** Finds or creates the local student row for a Google account and returns its id. */
    public long ensureLocalUser(FirebaseUser fu) {
        String email = fu.getEmail() == null ? "" : fu.getEmail().trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = helper.getWritableDatabase();
        try (Cursor c = db.rawQuery("SELECT id FROM users WHERE email = ?", new String[]{email})) {
            if (c.moveToFirst()) return c.getLong(0);
        }
        String name = fu.getDisplayName();
        if (name == null || name.trim().isEmpty()) {
            int at = email.indexOf('@');
            name = at > 0 ? email.substring(0, at) : "Student";
        }
        ContentValues v = new ContentValues();
        v.put("name", name.trim());
        v.put("email", email);
        v.put("salt", randomHex());
        v.put("pass_hash", randomHex()); // nobody knows this, so the row is Google-only
        return db.insert("users", null, v);
    }

    /** Downloads the cloud courses into the phone, and uploads any phone-only courses. */
    public void pull(long localUserId, Done done) {
        String uid = cloudUid(localUserId);
        if (uid == null) {
            done.onDone(true, null);
            return;
        }
        col(uid).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                done.onDone(false, "Could not reach the cloud. Showing the grades saved on this phone.");
                return;
            }
            try {
                merge(localUserId, task.getResult().getDocuments());
                done.onDone(true, null);
            } catch (RuntimeException e) {
                done.onDone(false, "Sync problem. Showing the grades saved on this phone.");
            }
        });
    }

    /** Uploads one course (new or changed). Does nothing for guests and email accounts. */
    public void onChanged(long courseId) {
        Row r = load(courseId);
        if (r == null) return;
        String uid = cloudUid(r.userId);
        if (uid == null) return;
        boolean isNew = r.cloudId.isEmpty();
        if (isNew) {
            r.cloudId = UUID.randomUUID().toString();
            ContentValues v = new ContentValues();
            v.put("cloud_id", r.cloudId);
            helper.getWritableDatabase().update("courses", v, "id = ?", new String[]{String.valueOf(courseId)});
        }
        Map<String, Object> data = new HashMap<>();
        data.put("name", r.name);
        data.put("units", (long) r.units);
        data.put("grade", r.grade);
        data.put("status", r.status);
        data.put("term", (long) r.term);
        data.put("deletedAt", r.deletedAt);
        if (isNew) data.put("createdAt", System.currentTimeMillis());
        col(uid).document(r.cloudId).set(data, SetOptions.merge());
    }

    /** Call BEFORE removing the local row, so the cloud copy can be removed too. */
    public void deleteRemote(long courseId) {
        Row r = load(courseId);
        if (r == null || r.cloudId.isEmpty()) return;
        String uid = cloudUid(r.userId);
        if (uid == null) return;
        col(uid).document(r.cloudId).delete();
    }

    // ------------------------------------------------------------------ internals

    private void merge(long localUserId, List<DocumentSnapshot> docs) {
        SQLiteDatabase db = helper.getWritableDatabase();
        Set<String> cloudIds = new HashSet<>();
        Set<String> activeNames = new HashSet<>();
        List<Long> toDelete = new ArrayList<>();
        List<Long> toPush = new ArrayList<>();

        db.beginTransaction();
        try {
            for (DocumentSnapshot d : docs) {
                String name = Course.normalizeName(d.getString("name"));
                if (name.isEmpty()) continue;
                String cid = d.getId();
                cloudIds.add(cid);

                ContentValues v = new ContentValues();
                v.put("user_id", localUserId);
                v.put("name", name);
                v.put("units", (int) num(d.get("units"), 3));
                Object g = d.get("grade");
                if (g instanceof Number) v.put("grade", ((Number) g).doubleValue());
                else v.putNull("grade");
                v.put("status", CourseStatus.fromName(d.getString("status")).name());
                long deletedAt = num(d.get("deletedAt"), 0);
                v.put("deleted_at", deletedAt);
                v.put("term", (int) num(d.get("term"), 0));

                long localId = findByCloudId(db, localUserId, cid);
                if (localId >= 0) {
                    db.update("courses", v, "id = ?", new String[]{String.valueOf(localId)});
                } else {
                    v.put("cloud_id", cid);
                    db.insert("courses", null, v);
                }
                if (deletedAt == 0) activeNames.add(name);
            }

            try (Cursor c = db.rawQuery(
                    "SELECT id, cloud_id, name, deleted_at FROM courses WHERE user_id = ?",
                    new String[]{String.valueOf(localUserId)})) {
                while (c.moveToNext()) {
                    long id = c.getLong(0);
                    String cid = c.getString(1);
                    if (!cid.isEmpty()) {
                        // Removed from the cloud (on the website or another phone).
                        if (!cloudIds.contains(cid)) toDelete.add(id);
                    } else if (c.getLong(3) == 0 && activeNames.contains(c.getString(2))) {
                        // Same course already exists in the cloud: keep the cloud copy.
                        toDelete.add(id);
                    } else {
                        toPush.add(id); // only on this phone so far
                    }
                }
            }
            for (long id : toDelete) {
                db.delete("courses", "id = ?", new String[]{String.valueOf(id)});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        for (long id : toPush) onChanged(id);
    }

    private long findByCloudId(SQLiteDatabase db, long userId, String cloudId) {
        try (Cursor c = db.rawQuery("SELECT id FROM courses WHERE user_id = ? AND cloud_id = ?",
                new String[]{String.valueOf(userId), cloudId})) {
            return c.moveToFirst() ? c.getLong(0) : -1;
        }
    }

    private String cloudUid(long localUserId) {
        if (localUserId == 0) return null;
        FirebaseUser fu = FirebaseAuth.getInstance().getCurrentUser();
        if (fu == null || fu.getEmail() == null) return null;
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT email FROM users WHERE id = ?", new String[]{String.valueOf(localUserId)})) {
            if (c.moveToFirst() && fu.getEmail().trim().equalsIgnoreCase(c.getString(0))) {
                return fu.getUid();
            }
        }
        return null;
    }

    private CollectionReference col(String uid) {
        return FirebaseFirestore.getInstance().collection("users").document(uid).collection("courses");
    }

    private Row load(long courseId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT user_id, cloud_id, name, units, grade, status, deleted_at, term FROM courses WHERE id = ?",
                new String[]{String.valueOf(courseId)})) {
            if (!c.moveToFirst()) return null;
            Row r = new Row();
            r.userId = c.getLong(0);
            r.cloudId = c.getString(1);
            r.name = c.getString(2);
            r.units = c.getInt(3);
            r.grade = c.isNull(4) ? null : c.getDouble(4);
            r.status = c.getString(5);
            r.deletedAt = c.getLong(6);
            r.term = c.getInt(7);
            return r;
        }
    }

    private static long num(Object o, long fallback) {
        return o instanceof Number ? ((Number) o).longValue() : fallback;
    }

    private static String randomHex() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    private static class Row {
        long userId;
        String cloudId;
        String name;
        int units;
        Double grade;
        String status;
        long deletedAt;
        int term;
    }
}