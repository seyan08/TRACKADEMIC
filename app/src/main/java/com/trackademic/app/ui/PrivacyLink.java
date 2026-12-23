package com.trackademic.app.ui;

import android.content.Intent;
import android.net.Uri;
import android.widget.TextView;
import android.widget.Toast;

/** Makes a text view open the Privacy Policy page of the Trackademic website. */
public final class PrivacyLink {
    public static final String URL = "https://trackademic-7150b.web.app/privacy.html";

    private PrivacyLink() { }

    public static void attach(TextView tv) {
        tv.setOnClickListener(v -> {
            try {
                v.getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(URL)));
            } catch (Exception e) {
                Toast.makeText(v.getContext(), "Could not open the page. Visit " + URL, Toast.LENGTH_LONG).show();
            }
        });
    }
}