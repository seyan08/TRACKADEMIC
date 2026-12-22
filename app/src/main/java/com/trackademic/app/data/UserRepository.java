package com.trackademic.app.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

import com.trackademic.app.model.User;

/** Accounts. Passwords are salted and hashed with SHA-256, never stored as text. */
public class UserRepository {
    private static final Pattern EMAIL = Pattern.compile("^\\S+@\\S+\\.\\S+$");
    private final DbHelper helper;

    public UserRepository(DbHelper helper) {
        this.helper = helper;
    }

    public User register(String name, String email, String password, String confirm) throws AuthException {
        name = name.trim();
        email = email.trim().toLowerCase(Locale.ROOT);
        if (name.isEmpty()) throw new AuthException("Enter your name.");
        if (!EMAIL.matcher(email).matches()) throw new AuthException("Enter a valid email address.");
        if (password.length() < 6) throw new AuthException("Password must be at least 6 characters.");
        if (!password.equals(confirm)) throw new AuthException("Passwords do not match.");
        if (emailTaken(email)) throw new AuthException("An account with this email already exists. Try signing in.");

        String salt = newSalt();
        ContentValues v = new ContentValues();
        v.put("name", name);
        v.put("email", email);
        v.put("salt", salt);
        v.put("pass_hash", hash(salt, password));
        long id = helper.getWritableDatabase().insert("users", null, v);
        return new User(id, name, email, "");
    }

    public User login(String email, String password) throws AuthException {
        email = email.trim().toLowerCase(Locale.ROOT);
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery("SELECT id, name, salt, pass_hash, avatar_id FROM users WHERE email = ?",
                new String[]{email})) {
            if (c.moveToFirst() && hash(c.getString(2), password).equals(c.getString(3))) {
                return new User(c.getLong(0), c.getString(1), email, c.getString(4));
            }
        }
        throw new AuthException("Email or password is incorrect.");
    }

    public User findById(long id) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT name, email, avatar_id FROM users WHERE id = ?", new String[]{String.valueOf(id)})) {
            if (c.moveToFirst()) return new User(id, c.getString(0), c.getString(1), c.getString(2));
        }
        return null;
    }

    public void updateAvatar(long userId, String avatarId) {
        ContentValues v = new ContentValues();
        v.put("avatar_id", avatarId);
        helper.getWritableDatabase().update("users", v, "id = ?", new String[]{String.valueOf(userId)});
    }

    /** Checks a password for a student stored on this phone. */
    public void verifyPassword(long userId, String password) throws AuthException {
        User u = findById(userId);
        if (u == null) throw new AuthException("Account not found.");
        login(u.getEmail(), password);
    }

    /** Sets a new password for a student stored on this phone. */
    public void setPassword(long userId, String password) {
        String salt = newSalt();
        ContentValues v = new ContentValues();
        v.put("salt", salt);
        v.put("pass_hash", hash(salt, password));
        helper.getWritableDatabase().update("users", v, "id = ?", new String[]{String.valueOf(userId)});
    }

    /** Removes the student row from this phone. */
    public void deleteUser(long userId) {
        helper.getWritableDatabase().delete("users", "id = ?", new String[]{String.valueOf(userId)});
    }

    public boolean emailTaken(String email) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT 1 FROM users WHERE email = ?", new String[]{email.trim().toLowerCase(Locale.ROOT)})) {
            return c.moveToFirst();
        }
    }

    private static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return toHex(b);
    }

    private static String hash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return toHex(md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte x : bytes) sb.append(String.format("%02x", x));
        return sb.toString();
    }
}