package com.trackademic.app.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Keeps a student's gallery photo in the app's private storage (resized, max 512 px). */
public final class PhotoStore {
    private static final int MAX_SIDE = 512;

    private PhotoStore() { }

    private static File fileFor(Context ctx, long userId) {
        return new File(ctx.getFilesDir(), "avatar_" + userId + ".jpg");
    }

    public static boolean exists(Context ctx, long userId) {
        return fileFor(ctx, userId).exists();
    }

    public static Bitmap load(Context ctx, long userId) {
        File f = fileFor(ctx, userId);
        return f.exists() ? BitmapFactory.decodeFile(f.getAbsolutePath()) : null;
    }

    public static void delete(Context ctx, long userId) {
        File f = fileFor(ctx, userId);
        if (f.exists()) //noinspection ResultOfMethodCallIgnored
            f.delete();
    }

    /** Reads the picked image, shrinks it, and saves it. */
    public static void save(Context ctx, long userId, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, bounds);
        }
        int sample = 1;
        while (bounds.outWidth / sample > MAX_SIDE * 2 || bounds.outHeight / sample > MAX_SIDE * 2) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        Bitmap bmp;
        try (InputStream in = ctx.getContentResolver().openInputStream(uri)) {
            bmp = BitmapFactory.decodeStream(in, null, opts);
        }
        if (bmp == null) throw new IOException("Not an image");
        float scale = Math.min(1f, (float) MAX_SIDE / Math.max(bmp.getWidth(), bmp.getHeight()));
        if (scale < 1f) {
            bmp = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * scale), Math.round(bmp.getHeight() * scale), true);
        }
        try (FileOutputStream out = new FileOutputStream(fileFor(ctx, userId))) {
            bmp.compress(Bitmap.CompressFormat.JPEG, 90, out);
        }
    }
}
