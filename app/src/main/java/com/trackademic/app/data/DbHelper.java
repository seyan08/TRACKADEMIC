package com.trackademic.app.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/** Creates the SQLite database: one table for students, one for courses. */
public class DbHelper extends SQLiteOpenHelper {
    private static final String DB_NAME = "trackademic.db";
    private static final int DB_VERSION = 3;

    public DbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "name TEXT NOT NULL,"
                + "email TEXT NOT NULL UNIQUE,"
                + "salt TEXT NOT NULL,"
                + "pass_hash TEXT NOT NULL,"
                + "avatar_id TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE courses ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "user_id INTEGER NOT NULL,"
                + "name TEXT NOT NULL,"
                + "units INTEGER NOT NULL,"
                + "grade REAL,"
                + "status TEXT NOT NULL,"
                + "deleted_at INTEGER NOT NULL DEFAULT 0,"
                + "term INTEGER NOT NULL DEFAULT 0,"
                + "cloud_id TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE INDEX idx_courses_user ON courses(user_id)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Version 2 added the term of each course. Existing courses start with no term (0).
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE courses ADD COLUMN term INTEGER NOT NULL DEFAULT 0");
        }
        // Version 3 added the cloud id used to match a course with its Firestore document.
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE courses ADD COLUMN cloud_id TEXT NOT NULL DEFAULT ''");
        }
    }
}