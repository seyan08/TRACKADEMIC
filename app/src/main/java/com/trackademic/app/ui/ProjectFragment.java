package com.trackademic.app.ui;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.logic.FormulaFactory;
import com.trackademic.app.logic.FormulaType;
import com.trackademic.app.logic.GradeResult;
import com.trackademic.app.logic.GradeScale;
import com.trackademic.app.logic.ProjectCalculator;
import com.trackademic.app.logic.TransmutationFormula;
import com.trackademic.app.model.ScoreComponent;

/** Predicts a course grade from weighted scores. Shows raw and transmuted grades by the chosen formula. */
public class ProjectFragment extends BaseFragment {
    private TextView tvPredGrade, tvPredLabel, tvRaw, tvTrans, tvNote;
    private View llTrans;
    private LinearLayout llRows, llTable;
    private boolean tableOpen = false;
    private GradeResult lastResult;

    @Override
    protected int layoutRes() { return R.layout.fragment_project; }

    @Override
    protected void onBind(@NonNull View root) {
        tvPredGrade = root.findViewById(R.id.tvPredGrade);
        tvPredLabel = root.findViewById(R.id.tvPredLabel);
        tvRaw = root.findViewById(R.id.tvRawValue);
        tvTrans = root.findViewById(R.id.tvTransValue);
        tvNote = root.findViewById(R.id.tvFormulaNote);
        llTrans = root.findViewById(R.id.llTrans);
        llRows = root.findViewById(R.id.llRows);
        llTable = root.findViewById(R.id.llTable);

        root.findViewById(R.id.btnAddRow).setOnClickListener(v -> {
            app().getProjectRows().add(new ScoreComponent("", "", "", ""));
            buildRows();
            recalc();
        });
        root.findViewById(R.id.btnChangeFormula).setOnClickListener(v ->
                ((MainActivity) requireActivity()).navigateTo(R.id.nav_settings));
        root.findViewById(R.id.btnTable).setOnClickListener(v -> {
            tableOpen = !tableOpen;
            recalc();
        });
    }

    @Override
    protected void refresh() {
        buildRows();
        recalc();
    }

    private void buildRows() {
        List<ScoreComponent> rows = app().getProjectRows();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        llRows.removeAllViews();
        for (ScoreComponent r : rows) {
            View row = inflater.inflate(R.layout.item_component_row, llRows, false);
            EditText name = row.findViewById(R.id.etRowName);
            EditText score = row.findViewById(R.id.etRowScore);
            EditText total = row.findViewById(R.id.etRowTotal);
            EditText weight = row.findViewById(R.id.etRowWeight);
            name.setText(r.name);
            score.setText(r.score);
            total.setText(r.total);
            weight.setText(r.weight);
            name.addTextChangedListener(new Watcher(s -> { r.name = s; }));
            score.addTextChangedListener(new Watcher(s -> { r.score = s; recalc(); }));
            total.addTextChangedListener(new Watcher(s -> { r.total = s; recalc(); }));
            weight.addTextChangedListener(new Watcher(s -> { r.weight = s; recalc(); }));
            row.findViewById(R.id.btnRowRemove).setOnClickListener(v -> {
                rows.remove(r);
                buildRows();
                recalc();
            });
            llRows.addView(row);
        }
    }

    private void recalc() {
        Context ctx = requireContext();
        SettingsStore s = app().getSettings();
        FormulaType type = s.getFormulaType();
        TransmutationFormula formula = FormulaFactory.create(type, s.getCustomBase(), s.getCustomMultiplier());
        List<ScoreComponent> rows = app().getProjectRows();
        Double raw = ProjectCalculator.rawPercent(rows);
        double used = ProjectCalculator.weightUsed(rows);

        llTrans.setVisibility(formula.transmutes() ? View.VISIBLE : View.GONE);
        lastResult = null;
        if (raw == null) {
            tvPredGrade.setText("—");
            tvPredGrade.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
            tvPredLabel.setText("No score yet");
            tvRaw.setText("—");
            tvTrans.setText("—");
        } else {
            double basis = formula.apply(raw);
            lastResult = GradeScale.evaluate(basis);
            tvPredGrade.setText(lastResult.getGradeText());
            tvPredGrade.setTextSize(TypedValue.COMPLEX_UNIT_SP, lastResult.isRemedial() ? 30 : 54);
            tvPredLabel.setText(lastResult.getLabel());
            tvRaw.setText(String.format(Locale.US, "%.2f%%", raw));
            tvTrans.setText(String.format(Locale.US, "%.2f%%", basis));
        }
        UiUtils.pill(tvPredLabel, UiUtils.color(ctx, R.color.brandGreenDeepDarker), UiUtils.color(ctx, R.color.mintPale));

        String note = formula.transmutes()
                ? "Transmuted = " + formula.describe() + ". The equivalent grade is read from the transmuted grade."
                : "Showing the raw grade only. The equivalent grade is read from the raw percentage.";
        if (type == FormulaType.CUSTOM && !FormulaFactory.isCustomValid(s.getCustomBase(), s.getCustomMultiplier())) {
            note += " (Your school formula is incomplete, so the default is used.)";
        }
        note += used > 0 ? " " + trim(used) + "% of the total weight is counted." : " Enter scores below to see a prediction.";
        if (lastResult != null && lastResult.isRemedial()) {
            note += " Your computed grade is 70 to 74, so a remedial activity decides between 3.00 and 5.00.";
        }
        tvNote.setText(note);

        renderTable(ctx);
    }

    private void renderTable(Context ctx) {
        llTable.setVisibility(tableOpen ? View.VISIBLE : View.GONE);
        ((TextView) getView().findViewById(R.id.btnTable)).setText(tableOpen ? "Hide grading table" : "Show grading table");
        if (!tableOpen) return;
        llTable.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        addScaleRow(inflater, "RATING", "GRADE", "PERCENT", false);
        styleHeader(llTable.getChildAt(0));
        for (GradeScale.Band b : GradeScale.getBands()) {
            boolean hit = lastResult != null && !lastResult.isRemedial() && lastResult.getGrade() == b.grade;
            addScaleRow(inflater, b.label, b.getGradeText(), b.range, hit);
        }
        addScaleRow(inflater, "Remedial", "3.00 / 5.00", "70 – 74", lastResult != null && lastResult.isRemedial());
        addScaleRow(inflater, "Failure", "5.00", "Below 70",
                lastResult != null && !lastResult.isRemedial() && lastResult.getGrade() == 5.0);
        addScaleRow(inflater, "Incomplete", "INC", "—", false);
        TextView note = new TextView(ctx);
        note.setText("A computed grade of 70 to 74 gets a remedial activity: the final grade is either passing (3.00) or failure (5.00).");
        note.setTextSize(12);
        note.setTextColor(UiUtils.color(ctx, R.color.muted));
        note.setPadding(0, UiUtils.dp(ctx, 10), 0, 0);
        llTable.addView(note);
    }

    private void styleHeader(View row) {
        for (int id : new int[]{R.id.tvScaleLabel, R.id.tvScaleGrade, R.id.tvScaleRange}) {
            TextView t = row.findViewById(id);
            t.setTextSize(11);
            t.setLetterSpacing(0.08f);
            t.setTextColor(UiUtils.color(requireContext(), R.color.muted));
        }
    }

    private void addScaleRow(LayoutInflater inflater, String label, String grade, String range, boolean highlight) {
        Context ctx = requireContext();
        View row = inflater.inflate(R.layout.item_scale_row, llTable, false);
        TextView a = row.findViewById(R.id.tvScaleLabel), b = row.findViewById(R.id.tvScaleGrade), c = row.findViewById(R.id.tvScaleRange);
        a.setText(label);
        b.setText(grade);
        c.setText(range);
        if (highlight) {
            row.setBackgroundResource(R.drawable.bg_scale_hit);
            int white = UiUtils.color(ctx, R.color.white);
            a.setTextColor(white); b.setTextColor(white); c.setTextColor(white);
        }
        llTable.addView(row);
    }

    private static String trim(double v) {
        return v == Math.floor(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.1f", v);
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
