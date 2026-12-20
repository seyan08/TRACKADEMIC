package com.trackademic.app.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Shader;
import android.media.ThumbnailUtils;

import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.model.User;

/** Draws a round profile picture: the gallery photo, the chosen avatar, or the student's initial. */
public final class AvatarRenderer {
    private AvatarRenderer() { }

    public static Bitmap render(Context ctx, User user, int px) {
        Bitmap photo = PhotoStore.load(ctx, user.getId());
        if (photo != null) return circlePhoto(photo, px);
        AvatarType type = AvatarType.fromId(user.getAvatarId());
        if (type != null) return renderType(type, px);
        return renderText(user.getInitial(), 0xFFC2255C, px);
    }

    public static Bitmap renderType(AvatarType type, int px) {
        return drawCircleWithText(type.emoji, type.background, px, 0.55f, false);
    }

    private static Bitmap renderText(String text, int bg, int px) {
        return drawCircleWithText(text, bg, px, 0.45f, true);
    }

    private static Bitmap drawCircleWithText(String text, int bg, int px, float textScale, boolean whiteBold) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(bg);
        canvas.drawCircle(px / 2f, px / 2f, px / 2f, p);
        p.setColor(Color.WHITE);
        p.setTextSize(px * textScale);
        p.setTextAlign(Paint.Align.CENTER);
        if (whiteBold) p.setFakeBoldText(true);
        Paint.FontMetrics fm = p.getFontMetrics();
        canvas.drawText(text, px / 2f, px / 2f - (fm.ascent + fm.descent) / 2f, p);
        return out;
    }

    private static Bitmap circlePhoto(Bitmap photo, int px) {
        Bitmap square = ThumbnailUtils.extractThumbnail(photo, px, px);
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP));
        new Canvas(out).drawCircle(px / 2f, px / 2f, px / 2f, p);
        return out;
    }
}
