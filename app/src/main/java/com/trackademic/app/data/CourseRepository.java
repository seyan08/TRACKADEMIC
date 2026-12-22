package com.trackademic.app.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;

/**
 * Saves courses. Deleting is "soft": a deleted course can be restored for 30 days.
 * Every change is also sent to the cloud when a Google account is signed in.
 */
public class CourseRepository {
    public static final long RESTORE_WINDOW_MS = 30L * 24 * 60 * 60 * 1000;
    private final DbHelper helper;
    private final CloudSync sync;

    public CourseRepository(DbHelper helper) {
        this.helper = helper;
        this.sync = new CloudSync(helper);
    }

    public CloudSync cloud() {
        return sync;
    }

    public List<Course> getActive(long userId) {
        return query("user_id = ? AND deleted_at = 0", userId, "id ASC");
    }

    /** Courses deleted within the last 30 days, newest first. Older ones are removed for good. */
    public List<Course> getRecentlyDeleted(long userId) {
        purgeExpired(userId);
        return query("user_id = ? AND deleted_at > 0", userId, "deleted_at DESC");
    }

    public boolean nameExists(long userId, String normalizedName, long exceptId) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM courses WHERE user_id = ? AND deleted_at = 0 AND name = ? AND id <> ?",
                new String[]{String.valueOf(userId), normalizedName, String.valueOf(exceptId)})) {
            return c.moveToFirst();
        }
    }

    public long add(Course course) {
        long id = helper.getWritableDatabase().insert("courses", null, toValues(course));
        if (id > 0) sync.onChanged(id);
        return id;
    }

    public void update(Course course) {
        helper.getWritableDatabase().update("courses", toValues(course), "id = ?",
                new String[]{String.valueOf(course.getId())});
        sync.onChanged(course.getId());
    }

    /** Moves one course to another term (0 = no term). */
    public void setTerm(long courseId, int term) {
        ContentValues v = new ContentValues();
        v.put("term", term);
        helper.getWritableDatabase().update("courses", v, "id = ?", new String[]{String.valueOf(courseId)});
        sync.onChanged(courseId);
    }

    public void softDelete(long courseId, long whenMs) {
        ContentValues v = new ContentValues();
        v.put("deleted_at", whenMs);
        helper.getWritableDatabase().update("courses", v, "id = ?", new String[]{String.valueOf(courseId)});
        sync.onChanged(courseId);
    }

    public void restore(long courseId) {
        ContentValues v = new ContentValues();
        v.put("deleted_at", 0);
        helper.getWritableDatabase().update("courses", v, "id = ?", new String[]{String.valueOf(courseId)});
        sync.onChanged(courseId);
    }

    public void deleteForever(long courseId) {
        sync.deleteRemote(courseId); // must run before the local row disappears
        helper.getWritableDatabase().delete("courses", "id = ?", new String[]{String.valueOf(courseId)});
    }

    /** Only used for the guest, whose data is never sent to the cloud. */
    public void clearUser(long userId) {
        helper.getWritableDatabase().delete("courses", "user_id = ?", new String[]{String.valueOf(userId)});
    }

    /** Moves every course (including deleted ones) to another account, used when a guest signs up. */
    public void moveUser(long fromUserId, long toUserId) {
        ContentValues v = new ContentValues();
        v.put("user_id", toUserId);
        helper.getWritableDatabase().update("courses", v, "user_id = ?", new String[]{String.valueOf(fromUserId)});
    }

    private void purgeExpired(long userId) {
        long cutoff = System.currentTimeMillis() - RESTORE_WINDOW_MS;
        List<Long> ids = new ArrayList<>();
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT id FROM courses WHERE user_id = ? AND deleted_at > 0 AND deleted_at < ?",
                new String[]{String.valueOf(userId), String.valueOf(cutoff)})) {
            while (c.moveToNext()) ids.add(c.getLong(0));
        }
        for (long id : ids) deleteForever(id);
    }

    private List<Course> query(String where, long userId, String order) {
        List<Course> list = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.query("courses", null, where, new String[]{String.valueOf(userId)}, null, null, order)) {
            while (c.moveToNext()) {
                Double grade = c.isNull(c.getColumnIndexOrThrow("grade")) ? null : c.getDouble(c.getColumnIndexOrThrow("grade"));
                list.add(new Course(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getLong(c.getColumnIndexOrThrow("user_id")),
                        c.getString(c.getColumnIndexOrThrow("name")),
                        c.getInt(c.getColumnIndexOrThrow("units")),
                        grade,
                        CourseStatus.fromName(c.getString(c.getColumnIndexOrThrow("status"))),
                        c.getLong(c.getColumnIndexOrThrow("deleted_at")),
                        c.getInt(c.getColumnIndexOrThrow("term"))));
            }
        }
        return list;
    }

    private ContentValues toValues(Course c) {
        ContentValues v = new ContentValues();
        v.put("user_id", c.getUserId());
        v.put("name", c.getName());
        v.put("units", c.getUnits());
        if (c.getGrade() == null) v.putNull("grade"); else v.put("grade", c.getGrade());
        v.put("status", c.getStatus().name());
        v.put("deleted_at", c.getDeletedAt());
        v.put("term", c.getTerm());
        return v;
    }
}