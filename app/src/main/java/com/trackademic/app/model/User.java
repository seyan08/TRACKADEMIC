package com.trackademic.app.model;

/** A signed-in student, or the guest (id 0). */
public class User {
    public static final long GUEST_ID = 0;

    private final long id;
    private final String name;
    private final String email;
    private String avatarId;

    public User(long id, String name, String email, String avatarId) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.avatarId = avatarId;
    }

    public static User guest() {
        return new User(GUEST_ID, "Guest", "", "");
    }

    public boolean isGuest() { return id == GUEST_ID; }
    public long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getAvatarId() { return avatarId; }
    public void setAvatarId(String avatarId) { this.avatarId = avatarId; }

    public String getInitial() {
        return name == null || name.trim().isEmpty() ? "?" : name.trim().substring(0, 1).toUpperCase();
    }
}
