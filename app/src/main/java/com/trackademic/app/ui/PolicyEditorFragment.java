package com.trackademic.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.trackademic.app.R;
import com.trackademic.app.data.PolicyStore;
import com.trackademic.app.logic.HonorsPolicy;

/** Lets a student change the Latin honors rules to match their own school. */
public class PolicyEditorFragment extends BaseFragment {
    private LinearLayout llLevels, llExtras;
    private MaterialSwitch swFailing, swInc, swDropped;
    private EditText etFailAt, etExcluded;
    private TextView tvError;
    private boolean loaded;
    private int newRowCounter;

    @Override
    protected int layoutRes() { return R.layout.fragment_policy_editor; }

    @Override
    protected void onBind(@NonNull View root) {
        llLevels = root.findViewById(R.id.llLevels);
        llExtras = root.findViewById(R.id.llExtras);
        swFailing = root.findViewById(R.id.swFailing);
        swInc = root.findViewById(R.id.swInc);
        swDropped = root.findViewById(R.id.swDropped);
        etFailAt = root.findViewById(R.id.etFailAt);
        etExcluded = root.findViewById(R.id.etExcluded);
        tvError = root.findViewById(R.id.tvPolicyError);

        MaterialButton back = root.findViewById(R.id.btnBack);
        back.setOnClickListener(v -> goBack());
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { goBack(); }
        });

        root.findViewById(R.id.btnAddLevel).setOnClickListener(v -> {
            hideError();
            addLevelRow("t" + System.currentTimeMillis() + "_" + (newRowCounter++), "", "", "");
        });
        root.findViewById(R.id.btnAddExtra).setOnClickListener(v -> {
            hideError();
            addExtraRow("x" + System.currentTimeMillis() + "_" + (newRowCounter++), "", "");
        });
        root.findViewById(R.id.btnSavePolicy).setOnClickListener(v -> save());
        root.findViewById(R.id.btnResetPolicy).setOnClickListener(v -> {
            fill(HonorsPolicy.defaults());
            etExcluded.setText("NSTP, PATHFIT");
            hideError();
            Toast.makeText(requireContext(), "Default rules loaded. Tap Save to keep them.", Toast.LENGTH_SHORT).show();
        });
    }

    /** Fills the form once. Coming back from another app must not erase what the student typed. */
    @Override
    protected void refresh() {
        if (loaded) return;
        loaded = true;
        fill(store().get(user().getId()));
        etExcluded.setText(app().getSettings().getExcluded());
    }

    private PolicyStore store() {
        return new PolicyStore(requireContext(), app().getCourses().cloud());
    }

    private void goBack() {
        int containerId = ((View) requireView().getParent()).getId();
        getParentFragmentManager().beginTransaction().replace(containerId, new HonorsFragment()).commit();
    }

    private void fill(HonorsPolicy p) {
        swFailing.setChecked(p.isNoFailing());
        swInc.setChecked(p.isNoIncomplete());
        swDropped.setChecked(p.isNoDropped());
        etFailAt.setText(HonorsPolicy.format(p.getFailAt()));
        llLevels.removeAllViews();
        for (HonorsPolicy.Level l : p.getLevels()) {
            addLevelRow(l.getId(), l.getTitle(), HonorsPolicy.format(l.getMaxGwa()), HonorsPolicy.format(l.getMaxLowest()));
        }
        llExtras.removeAllViews();
        for (HonorsPolicy.Extra x : p.getExtras()) addExtraRow(x.getId(), x.getLabel(), x.getDetail());
    }

    private void addLevelRow(String id, String title, String gwa, String lowest) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_policy_level, llLevels, false);
        row.setTag(id);
        ((EditText) row.findViewById(R.id.etLevelTitle)).setText(title);
        ((EditText) row.findViewById(R.id.etLevelGwa)).setText(gwa);
        ((EditText) row.findViewById(R.id.etLevelLow)).setText(lowest);
        row.findViewById(R.id.btnRemoveLevel).setOnClickListener(v -> {
            if (llLevels.getChildCount() <= 1) {
                showError("Keep at least one honors level.");
                return;
            }
            hideError();
            llLevels.removeView(row);
        });
        llLevels.addView(row);
    }

    private void addExtraRow(String id, String label, String detail) {
        View row = LayoutInflater.from(requireContext()).inflate(R.layout.item_policy_extra, llExtras, false);
        row.setTag(id);
        ((EditText) row.findViewById(R.id.etExtraLabel)).setText(label);
        ((EditText) row.findViewById(R.id.etExtraDetail)).setText(detail);
        row.findViewById(R.id.btnRemoveExtra).setOnClickListener(v -> {
            hideError();
            llExtras.removeView(row);
        });
        llExtras.addView(row);
    }

    /** Reads the form, checks it, and saves it. Shows a message when something is wrong. */
    private void save() {
        Double failAt = HonorsPolicy.parseNumber(etFailAt.getText());
        if (failAt == null || failAt < 1.25 || failAt > 5) {
            showError("A failing grade must be a number from 1.25 to 5.00.");
            return;
        }
        if (llLevels.getChildCount() == 0) {
            showError("Add at least one honors level.");
            return;
        }

        List<HonorsPolicy.Level> levels = new ArrayList<>();
        Set<Double> limits = new HashSet<>();
        for (int i = 0; i < llLevels.getChildCount(); i++) {
            View row = llLevels.getChildAt(i);
            String title = ((EditText) row.findViewById(R.id.etLevelTitle)).getText().toString().trim();
            if (title.isEmpty()) {
                showError("Level " + (i + 1) + " needs a name.");
                return;
            }
            Double gwa = HonorsPolicy.parseNumber(((EditText) row.findViewById(R.id.etLevelGwa)).getText());
            Double low = HonorsPolicy.parseNumber(((EditText) row.findViewById(R.id.etLevelLow)).getText());
            if (gwa == null || gwa < 1 || gwa > 5) {
                showError(title + ": the GWA limit must be a number from 1.00 to 5.00.");
                return;
            }
            if (low == null || low < 1 || low > 5) {
                showError(title + ": the lowest grade allowed must be a number from 1.00 to 5.00.");
                return;
            }
            if (!limits.add(gwa)) {
                showError("Two levels have the same GWA limit. Give each level its own limit.");
                return;
            }
            levels.add(new HonorsPolicy.Level((String) row.getTag(), title, gwa, low));
        }

        List<HonorsPolicy.Extra> extras = new ArrayList<>();
        for (int i = 0; i < llExtras.getChildCount(); i++) {
            View row = llExtras.getChildAt(i);
            String label = ((EditText) row.findViewById(R.id.etExtraLabel)).getText().toString().trim();
            if (label.isEmpty()) {
                showError("Requirement " + (i + 1) + " needs a name, or remove it.");
                return;
            }
            String detail = ((EditText) row.findViewById(R.id.etExtraDetail)).getText().toString().trim();
            extras.add(new HonorsPolicy.Extra((String) row.getTag(), label, detail));
        }

        HonorsPolicy policy = new HonorsPolicy(failAt, swFailing.isChecked(), swInc.isChecked(),
                swDropped.isChecked(), levels, extras);
        store().save(user().getId(), policy);
        app().getSettings().setExcluded(etExcluded.getText().toString().trim());
        new com.trackademic.app.data.PrefsSync(app()).push();
        Toast.makeText(requireContext(), "School rules saved.", Toast.LENGTH_SHORT).show();
        goBack();
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(View.VISIBLE);
    }

    private void hideError() {
        tvError.setVisibility(View.GONE);
    }
}