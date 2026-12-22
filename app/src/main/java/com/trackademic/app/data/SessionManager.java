package com.trackademic.app.data;

import com.google.firebase.auth.FirebaseAuth;

import com.trackademic.app.model.User;

/** Knows who is signed in (a student, the guest, or nobody). */
public class SessionManager {
    private final SettingsStore settings;
    private final UserRepository users;

    public SessionManager(SettingsStore settings, UserRepository users) {
        this.settings = settings;
        this.users = users;
    }

    public boolean isSignedIn() {
        return settings.getSessionUserId() != SettingsStore.NO_SESSION && getCurrentUser() != null;
    }

    public User getCurrentUser() {
        long id = settings.getSessionUserId();
        if (id == SettingsStore.NO_SESSION) return null;
        if (id == User.GUEST_ID) {
            User g = User.guest();
            g.setAvatarId(settings.getGuestAvatar());
            return g;
        }
        return users.findById(id);
    }

    public void signIn(User user) { settings.setSessionUserId(user.getId()); }
    public void signInAsGuest() { settings.setSessionUserId(User.GUEST_ID); }

    /** Saves the chosen avatar for a student, or for the guest. */
    public void saveAvatar(User user, String avatarId) {
        user.setAvatarId(avatarId);
        if (user.isGuest()) settings.setGuestAvatar(avatarId);
        else users.updateAvatar(user.getId(), avatarId);
    }

    public void signOut() {
        FirebaseAuth.getInstance().signOut(); // also ends a Google session
        settings.setSessionUserId(SettingsStore.NO_SESSION);
    }
}