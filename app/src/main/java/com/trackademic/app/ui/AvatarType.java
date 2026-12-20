package com.trackademic.app.ui;

import android.graphics.Color;

/** The cute avatars a student can choose from. */
public enum AvatarType {
    KITTY("kitty", "Kitty", "\uD83D\uDC31", 0xFFFFD1E0),
    BUNNY("bunny", "Bunny", "\uD83D\uDC30", 0xFFD9F5E5),
    FROGGY("froggy", "Froggy", "\uD83D\uDC38", 0xFFBFF3D5),
    BEAR("bear", "Bear", "\uD83D\uDC3B", 0xFFFFE3EC),
    BERRY("berry", "Strawberry", "\uD83C\uDF53", 0xFFD9F5E5),
    AVOCADO("avocado", "Avocado", "\uD83E\uDD51", 0xFFFFE3EC),
    BLOSSOM("blossom", "Blossom", "\uD83C\uDF38", 0xFFD9F5E5),
    CHICK("chick", "Chick", "\uD83D\uDC25", 0xFFFFD1E0);

    public final String id;
    public final String label;
    public final String emoji;
    public final int background;

    AvatarType(String id, String label, String emoji, int background) {
        this.id = id;
        this.label = label;
        this.emoji = emoji;
        this.background = background;
    }

    public static AvatarType fromId(String id) {
        for (AvatarType t : values()) if (t.id.equals(id)) return t;
        return null;
    }
}
