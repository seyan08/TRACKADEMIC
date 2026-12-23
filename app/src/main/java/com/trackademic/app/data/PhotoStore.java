package com.trackademic.app.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import android.util.Base64;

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

    /** A small copy (192 px JPEG) of the photo as a text "data URL", so the website can show it too. */
    public static String toDataUrl(Context ctx, long userId) {
        Bitmap bmp = load(ctx, userId);
        if (bmp == null) return "";
        float scale = Math.min(1f, 192f / Math.max(bmp.getWidth(), bmp.getHeight()));
        if (scale < 1f) {
            bmp = Bitmap.createScaledBitmap(bmp, Math.round(bmp.getWidth() * scale), Math.round(bmp.getHeight() * scale), true);
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        bmp.compress(Bitmap.CompressFormat.JPEG, 80, out);
        return "data:image/jpeg;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    /** Saves a photo that came from the cloud as a "data URL". */
    public static void saveDataUrl(Context ctx, long userId, String dataUrl) throws IOException {
        int comma = dataUrl.indexOf(',');
        if (comma < 0) throw new IOException("Not a data URL");
        byte[] bytes = Base64.decode(dataUrl.substring(comma + 1), Base64.DEFAULT);
        try (FileOutputStream out = new FileOutputStream(fileFor(ctx, userId))) {
            out.write(bytes);
        }
    }
}