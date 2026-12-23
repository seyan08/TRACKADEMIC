package com.trackademic.app.ui;

import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.IOException;
import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.data.PhotoStore;
import com.trackademic.app.data.PrefsSync;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.logic.DefaultFormula;
import com.trackademic.app.logic.FormulaFactory;
import com.trackademic.app.logic.FormulaType;
import com.trackademic.app.logic.LinearFormula;
import com.trackademic.app.model.User;

/** Profile picture, transmutation formula, dark mode, guest options and sign out. */
public class SettingsFragment extends BaseFragment {
    private ImageView ivProfile;
    private TextView tvName, tvEmail, tvPhotoError, tvPreview, tvFormulaError;
    private GridLayout glAvatars;
    private View btnRemovePhoto, cardGuest, llCustom;
    private RadioGroup rgFormula;
    private EditText etBase, etMult;
    private MaterialSwitch swDark;
    private View btnPick;
    private boolean binding = false;
    private View btnChangePassword, btnDeleteAccount, btnAddPassword, llGeneral, llAccount;
    private TextView tvAccountInfo, tvPasswordNote;
    private boolean accountTab = false;
    private final AccountActions account = new AccountActions(this);
    private final android.os.Handler syncHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private PrefsSync prefsSync;
    private final Runnable syncTask = () -> { if (prefsSync != null) prefsSync.push(); };

    /** Uploads the settings to the cloud shortly after the last change. */
    private void syncSoon() {
        syncHandler.removeCallbacks(syncTask);
        syncHandler.postDelayed(syncTask, 700);
    }

    private final ActivityResultLauncher<String> picker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> usePhoto(uri));

    private void usePhoto(android.net.Uri uri) {
        if (uri == null || user() == null) return;
        try {
            User u = user();
            PhotoStore.save(requireContext(), u.getId(), uri);
            app().getSession().saveAvatar(u, "");
            syncSoon();
            tvPhotoError.setVisibility(View.GONE);
            glAvatars.setVisibility(View.GONE);
            refresh();
        } catch (IOException e) {
            tvPhotoError.setText("Could not use that photo. Try another one.");
            tvPhotoError.setVisibility(View.VISIBLE);
        }
    }

    private boolean hasFullPhotoAccess() {
        String p = android.os.Build.VERSION.SDK_INT >= 33
                ? android.Manifest.permission.READ_MEDIA_IMAGES
                : android.Manifest.permission.READ_EXTERNAL_STORAGE;
        return androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), p)
                == android.content.pm.PackageManager.PERMISSION_GRANTED;
    }

    /** Opens the gallery: the system picker for full access, or only the photos the person allowed. */
    private void openPhotos() {
        if (hasFullPhotoAccess() || android.os.Build.VERSION.SDK_INT < 34) picker.launch("image/*");
        else showAllowedPhotos();
    }

    /** With limited access, lists only the photos the person chose to share. */
    private void showAllowedPhotos() {
        final java.util.List<android.net.Uri> uris = new java.util.ArrayList<>();
        String[] proj = {android.provider.MediaStore.Images.Media._ID};
        try (android.database.Cursor c = requireContext().getContentResolver().query(
                android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, proj, null, null,
                android.provider.MediaStore.Images.Media.DATE_ADDED + " DESC")) {
            while (c != null && c.moveToNext() && uris.size() < 120) {
                uris.add(android.content.ContentUris.withAppendedId(
                        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, c.getLong(0)));
            }
        } catch (Exception ignored) { }
        if (uris.isEmpty()) {
            // Nothing listed (or the list could not be read): fall back to the system picker so the person can always choose.
            picker.launch("image/*");
            return;
        }
        final androidx.appcompat.app.AlertDialog[] dlg = new androidx.appcompat.app.AlertDialog[1];
        android.widget.GridLayout grid = new android.widget.GridLayout(requireContext());
        grid.setColumnCount(3);
        int size = (int) (getResources().getDisplayMetrics().widthPixels * 0.26f);
        int pad = (int) (getResources().getDisplayMetrics().density * 3);
        for (android.net.Uri u : uris) {
            android.widget.ImageView iv = new android.widget.ImageView(requireContext());
            android.widget.GridLayout.LayoutParams lp = new android.widget.GridLayout.LayoutParams();
            lp.width = size; lp.height = size; lp.setMargins(pad, pad, pad, pad);
            iv.setLayoutParams(lp);
            iv.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            try {
                iv.setImageBitmap(requireContext().getContentResolver().loadThumbnail(u, new android.util.Size(200, 200), null));
            } catch (Exception e) { iv.setBackgroundColor(0xFFCCCCCC); }
            iv.setOnClickListener(v -> { if (dlg[0] != null) dlg[0].dismiss(); usePhoto(u); });
            grid.addView(iv);
        }
        android.widget.ScrollView sv = new android.widget.ScrollView(requireContext());
        sv.addView(grid);
        dlg[0] = new com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                .setTitle("Choose a photo")
                .setView(sv)
                .setPositiveButton("Allow more photos", (d, w) -> permissionLauncher.launch(photoPermissions()))
                .setNeutralButton("Browse all", (d, w) -> picker.launch("image/*"))
                .setNegativeButton("Cancel", null)
                .create();
        dlg[0].show();
    }

    /** Asks for access to photos first, then opens the gallery. */
    private final ActivityResultLauncher<String[]> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                if (hasPhotoAccess()) {
                    tvPhotoError.setVisibility(View.GONE);
                    // Wait a moment: the permission screen is still closing, and a screen opened right now can be dropped.
                    new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
                        if (isAdded()) openPhotos();
                    }, 400);
                } else {
                    tvPhotoError.setText("Photo access was not allowed. To pick a picture, allow Photos for Trackademic in your phone's Settings.");
                    tvPhotoError.setVisibility(View.VISIBLE);
                }
            });

    private String[] photoPermissions() {
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            return new String[]{android.Manifest.permission.READ_MEDIA_IMAGES, android.Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED};
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) return new String[]{android.Manifest.permission.READ_MEDIA_IMAGES};
        return new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE};
    }

    private boolean hasPhotoAccess() {
        for (String p : photoPermissions()) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(requireContext(), p)
                    == android.content.pm.PackageManager.PERMISSION_GRANTED) return true;
        }
        return false;
    }

    @Override
    protected int layoutRes() { return R.layout.fragment_settings; }

    @Override
    protected void onBind(@NonNull View root) {
        ivProfile = root.findViewById(R.id.ivProfileAvatar);
        tvName = root.findViewById(R.id.tvProfileName);
        tvEmail = root.findViewById(R.id.tvProfileEmail);
        tvPhotoError = root.findViewById(R.id.tvPhotoError);
        tvPreview = root.findViewById(R.id.tvFormulaPreview);
        tvFormulaError = root.findViewById(R.id.tvFormulaError);
        glAvatars = root.findViewById(R.id.glAvatars);
        btnRemovePhoto = root.findViewById(R.id.btnRemovePhoto);
        cardGuest = root.findViewById(R.id.cardGuest);
        llCustom = root.findViewById(R.id.llCustom);
        rgFormula = root.findViewById(R.id.rgFormula);
        etBase = root.findViewById(R.id.etBase);
        etMult = root.findViewById(R.id.etMult);
        swDark = root.findViewById(R.id.swDark);
        btnPick = root.findViewById(R.id.btnPickAvatar);

        twoLine(root.findViewById(R.id.rbDefault));
        twoLine(root.findViewById(R.id.rbCustom));
        twoLine(root.findViewById(R.id.rbRaw));

        // the avatar choices stay hidden until the student asks for them
        btnPick.setOnClickListener(v -> {
            boolean show = glAvatars.getVisibility() != View.VISIBLE;
            glAvatars.setVisibility(show ? View.VISIBLE : View.GONE);
            updatePickLabel();
        });
        buildAvatarGrid();
        root.findViewById(R.id.btnGallery).setOnClickListener(v -> {
            if (hasPhotoAccess()) openPhotos();
            else permissionLauncher.launch(photoPermissions());
        });
        btnRemovePhoto.setOnClickListener(v -> {
            User u = user();
            PhotoStore.delete(requireContext(), u.getId());
            app().getSession().saveAvatar(u, "");
            syncSoon();
            refresh();
        });

        rgFormula.setOnCheckedChangeListener((g, id) -> {
            if (binding) return;
            FormulaType t = id == R.id.rbCustom ? FormulaType.CUSTOM : id == R.id.rbRaw ? FormulaType.RAW : FormulaType.DEFAULT;
            app().getSettings().setFormulaType(t);
            syncSoon();
            updateFormulaUi();
        });
        etBase.addTextChangedListener(new Watcher(s -> {
            if (!binding) { app().getSettings().setCustomBase(s); syncSoon(); updateFormulaUi(); }
        }));
        etMult.addTextChangedListener(new Watcher(s -> {
            if (!binding) { app().getSettings().setCustomMultiplier(s); syncSoon(); updateFormulaUi(); }
        }));

        root.findViewById(R.id.btnSaveGuest).setOnClickListener(v -> {
            app().getSession().signOut(); // the guest's courses stay so they can move to the new account
            Intent i = new Intent(requireContext(), AuthActivity.class);
            i.putExtra(AuthActivity.EXTRA_CARRY, true);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
        root.findViewById(R.id.btnSignOut).setOnClickListener(v -> signOut());
        prefsSync = new PrefsSync(app());
        llGeneral = root.findViewById(R.id.llGeneral);
        llAccount = root.findViewById(R.id.llAccount);
        tvAccountInfo = root.findViewById(R.id.tvAccountInfo);
        tvPasswordNote = root.findViewById(R.id.tvPasswordNote);
        btnAddPassword = root.findViewById(R.id.btnAddPassword);
        if (android.os.Build.VERSION.SDK_INT >= 26) tvPasswordNote.setJustificationMode(android.text.Layout.JUSTIFICATION_MODE_INTER_WORD);
        com.google.android.material.button.MaterialButtonToggleGroup tabs = root.findViewById(R.id.toggleSettings);
        tabs.check(accountTab ? R.id.btnTabAccount : R.id.btnTabGeneral);
        showTab(accountTab);
        tabs.addOnButtonCheckedListener((g, id, checked) -> { if (checked) showTab(id == R.id.btnTabAccount); });
        account.setOnChanged(() -> { if (isAdded()) refresh(); });
        btnAddPassword.setOnClickListener(v -> account.addPassword());
        btnChangePassword = root.findViewById(R.id.btnChangePassword);
        btnDeleteAccount = root.findViewById(R.id.btnDeleteAccount);
        btnChangePassword.setOnClickListener(v -> account.changePassword());
        btnDeleteAccount.setOnClickListener(v -> account.deleteAccount());
        PrivacyLink.attach(root.findViewById(R.id.tvPrivacy));
    }

    @Override
    protected void refresh() {
        Context ctx = requireContext();
        User u = user();
        tvName.setText(u.getName());
        tvEmail.setText(u.isGuest() ? "Guest mode · not saved" : u.getEmail());
        ivProfile.setImageBitmap(AvatarRenderer.render(ctx, u, UiUtils.dp(ctx, 76)));
        boolean hasPicture = PhotoStore.exists(ctx, u.getId()) || !u.getAvatarId().isEmpty();
        btnRemovePhoto.setVisibility(hasPicture ? View.VISIBLE : View.GONE);
        cardGuest.setVisibility(u.isGuest() ? View.VISIBLE : View.GONE);
        btnChangePassword.setVisibility(account.canChangePassword() ? View.VISIBLE : View.GONE);
        btnDeleteAccount.setVisibility(account.canDelete() ? View.VISIBLE : View.GONE);
        boolean add = account.canAddPassword();
        btnAddPassword.setVisibility(add ? View.VISIBLE : View.GONE);
        tvPasswordNote.setVisibility(add ? View.VISIBLE : View.GONE);
        tvAccountInfo.setText(account.signInMethod());
        updatePickLabel();
        buildAvatarGrid();

        java.util.List<com.trackademic.app.model.Course> active = app().getCourses().getActive(u.getId());
        ((TextView) getView().findViewById(R.id.tvCourseCount)).setText(String.valueOf(active.size()));
        double g = com.trackademic.app.logic.GwaCalculator.gwa(active);
        ((TextView) getView().findViewById(R.id.tvStatGwa)).setText(g == 0 ? "—" : String.format(Locale.US, "%.3f", g));

        SettingsStore s = app().getSettings();
        binding = true;
        FormulaType t = s.getFormulaType();
        rgFormula.check(t == FormulaType.CUSTOM ? R.id.rbCustom : t == FormulaType.RAW ? R.id.rbRaw : R.id.rbDefault);
        etBase.setText(s.getCustomBase());
        etMult.setText(s.getCustomMultiplier());
        swDark.setOnCheckedChangeListener(null);
        swDark.setChecked(s.isDarkMode());
        swDark.setOnCheckedChangeListener((b, on) -> {
            s.setDarkMode(on);
            syncSoon();
            AppCompatDelegate.setDefaultNightMode(on ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
        });
        binding = false;
        updateFormulaUi();
    }

    private void showTab(boolean account) {
        accountTab = account;
        llGeneral.setVisibility(account ? View.GONE : View.VISIBLE);
        llAccount.setVisibility(account ? View.VISIBLE : View.GONE);
    }

    /** Styles "Title\nSubtitle" radio text: bold title, small muted subtitle. */
    private void twoLine(TextView tv) {
        String full = tv.getText().toString();
        int nl = full.indexOf('\n');
        if (nl < 0) return;
        android.text.SpannableString sp = new android.text.SpannableString(full);
        sp.setSpan(new android.text.style.StyleSpan(android.graphics.Typeface.BOLD), 0, nl, 0);
        sp.setSpan(new android.text.style.AbsoluteSizeSpan(13, true), nl + 1, full.length(), 0);
        sp.setSpan(new android.text.style.ForegroundColorSpan(UiUtils.color(requireContext(), R.color.muted)), nl + 1, full.length(), 0);
        tv.setText(sp);
    }

    private void updatePickLabel() {
        User u = user();
        boolean open = glAvatars.getVisibility() == View.VISIBLE;
        boolean has = u != null && (!u.getAvatarId().isEmpty() || PhotoStore.exists(requireContext(), u.getId()));
        ((TextView) btnPick).setText(open ? "Hide avatars" : has ? "Pick a new avatar" : "Pick an avatar");
    }

    private void buildAvatarGrid() {
        Context ctx = requireContext();
        User u = user();
        glAvatars.removeAllViews();
        int size = UiUtils.dp(ctx, 56), margin = UiUtils.dp(ctx, 6);
        boolean photo = u != null && PhotoStore.exists(ctx, u.getId());
        for (AvatarType type : AvatarType.values()) {
            ImageView iv = new ImageView(ctx);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = size;
            lp.height = size;
            lp.setMargins(margin, margin, margin, margin);
            iv.setLayoutParams(lp);
            iv.setImageBitmap(AvatarRenderer.renderType(type, size));
            iv.setContentDescription(type.label + " avatar");
            iv.setPadding(UiUtils.dp(ctx, 2), UiUtils.dp(ctx, 2), UiUtils.dp(ctx, 2), UiUtils.dp(ctx, 2));
            if (u != null && !photo && type.id.equals(u.getAvatarId())) {
                GradientDrawable ring = new GradientDrawable();
                ring.setShape(GradientDrawable.OVAL);
                ring.setColor(0x00000000);
                ring.setStroke(UiUtils.dp(ctx, 3), UiUtils.color(ctx, R.color.brandGreen));
                iv.setBackground(ring);
            }
            iv.setOnClickListener(v -> {
                User cur = user();
                PhotoStore.delete(requireContext(), cur.getId());
                app().getSession().saveAvatar(cur, type.id);
                syncSoon();
                glAvatars.setVisibility(View.GONE);
                refresh();
            });
            glAvatars.addView(iv);
        }
    }

    private void updateFormulaUi() {
        SettingsStore s = app().getSettings();
        boolean custom = s.getFormulaType() == FormulaType.CUSTOM;
        llCustom.setVisibility(custom ? View.VISIBLE : View.GONE);
        boolean valid = FormulaFactory.isCustomValid(s.getCustomBase(), s.getCustomMultiplier());
        tvFormulaError.setVisibility(custom && !valid ? View.VISIBLE : View.GONE);
        if (custom && valid) {
            LinearFormula f = new LinearFormula(Double.parseDouble(s.getCustomBase().trim()), Double.parseDouble(s.getCustomMultiplier().trim()));
            tvPreview.setText(String.format(Locale.US, "%s. Example: a raw grade of 80%% becomes %.2f%%.", f.describe(), f.apply(80)));
        } else {
            tvPreview.setText(String.format(Locale.US, "Default: %s. A raw grade of 80%% becomes %.2f%%.",
                    new DefaultFormula().describe(), new DefaultFormula().apply(80)));
        }
        tvPreview.setVisibility(custom ? View.VISIBLE : View.GONE);
    }

    private void signOut() {
        User u = user();
        if (u != null && u.isGuest()) {
            app().getCourses().clearUser(User.GUEST_ID);
            PhotoStore.delete(requireContext(), User.GUEST_ID);
            app().getSettings().setGuestAvatar("");
        }
        app().getSession().signOut();
        Intent i = new Intent(requireContext(), AuthActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }

    private interface TextAction { void run(String text); }

    private static class Watcher implements TextWatcher {
        private final TextAction action;
        Watcher(TextAction action) { this.action = action; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void afterTextChanged(Editable s) { action.run(s.toString()); }
    }
}