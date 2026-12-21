package com.trackademic.app.ui;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.List;

import com.trackademic.app.R;
import com.trackademic.app.data.CourseRepository;
import com.trackademic.app.logic.GradeScale;
import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;

/** Add, edit and delete grades. Deleted grades can be restored for 30 days. */
public class GradesFragment extends BaseFragment implements CourseListRenderer.Listener {
    private static final long DAY = 24L * 60 * 60 * 1000;

    private TextView tvFormTitle, tvUnits, tvError, tvOk, tvCoursesEmpty, tvBinMsg, tvBinEmpty;
    private EditText etCourse, etGrade;
    private ChipGroup cgStatus, cgGrades;
    private LinearLayout llGradeSection, llCourses, llBin, llTrash;
    private MaterialButton btnSave, btnCancelEdit, btnBin;

    private long editId = 0;
    private int units = 3;
    private CourseStatus status = CourseStatus.GRADED;
    private String error = "";
    private boolean binOpen = false;

    @Override
    protected int layoutRes() { return R.layout.fragment_grades; }

    @Override
    protected void onBind(@NonNull View root) {
        tvFormTitle = root.findViewById(R.id.tvFormTitle);
        tvUnits = root.findViewById(R.id.tvUnits);
        tvError = root.findViewById(R.id.tvError);
        tvOk = root.findViewById(R.id.tvOk);
        tvCoursesEmpty = root.findViewById(R.id.tvCoursesEmpty);
        tvBinMsg = root.findViewById(R.id.tvBinMsg);
        tvBinEmpty = root.findViewById(R.id.tvBinEmpty);
        etCourse = root.findViewById(R.id.etCourse);
        etGrade = root.findViewById(R.id.etGrade);
        cgStatus = root.findViewById(R.id.cgStatus);
        cgGrades = root.findViewById(R.id.cgGrades);
        llGradeSection = root.findViewById(R.id.llGradeSection);
        llCourses = root.findViewById(R.id.llCourses);
        llBin = root.findViewById(R.id.llBin);
        llTrash = root.findViewById(R.id.llTrash);
        btnSave = root.findViewById(R.id.btnSave);
        btnCancelEdit = root.findViewById(R.id.btnCancelEdit);
        btnBin = root.findViewById(R.id.btnBin);

        // quick grade chips, from the grading system
        for (double g : GradeScale.VALID_GRADES) {
            String text = String.format(java.util.Locale.US, "%.2f", g);
            Chip chip = new Chip(requireContext());
            chip.setText(text);
            chip.setChipBackgroundColorResource(R.color.mint);
            chip.setTextColor(UiUtils.color(requireContext(), R.color.onMint));
            chip.setChipStrokeWidth(0f);
            chip.setChipMinHeight(UiUtils.dp(requireContext(), 44));
            chip.setChipCornerRadius(UiUtils.dp(requireContext(), 14));
            chip.setTypeface(chip.getTypeface(), android.graphics.Typeface.BOLD);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> {
                etGrade.setText(text);
                error = "";
                updateError();
            });
            cgGrades.addView(chip);
        }

        etCourse.addTextChangedListener(new SimpleWatcher(() -> {
            error = "";
            tvOk.setVisibility(View.GONE);
            updateError();
        }));
        etGrade.addTextChangedListener(new SimpleWatcher(() -> {
            error = "";
            updateError();
        }));

        root.findViewById(R.id.btnUnitsMinus).setOnClickListener(v -> setUnits(units - 1));
        root.findViewById(R.id.btnUnitsPlus).setOnClickListener(v -> setUnits(units + 1));
        cgStatus.setOnCheckedStateChangeListener((group, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            status = id == R.id.chipInc ? CourseStatus.INC : id == R.id.chipDropped ? CourseStatus.DROPPED : CourseStatus.GRADED;
            llGradeSection.setVisibility(status == CourseStatus.GRADED ? View.VISIBLE : View.GONE);
            error = "";
            updateError();
        });
        cgStatus.check(R.id.chipGraded);

        btnSave.setOnClickListener(v -> save());
        btnCancelEdit.setOnClickListener(v -> resetForm());
        btnBin.setOnClickListener(v -> {
            binOpen = !binOpen;
            tvBinMsg.setVisibility(View.GONE);
            refresh();
        });
    }

    @Override
    protected void refresh() {
        long uid = user().getId();
        List<Course> active = app().getCourses().getActive(uid);
        CourseListRenderer.render(llCourses, active, true, editId, this);
        tvCoursesEmpty.setVisibility(active.isEmpty() ? View.VISIBLE : View.GONE);
        tvUnits.setText(String.valueOf(units));
        renderBin(uid);
    }

    // ---- saving ----

    private void save() {
        long uid = user().getId();
        CourseRepository repo = app().getCourses();
        String name = Course.normalizeName(etCourse.getText().toString());
        if (name.isEmpty()) { fail("Enter a course name."); return; }
        if (name.contains("NSTP") || name.contains("PATHFIT")) { fail("NSTP and PATHFIT are not included in your GWA."); return; }
        if (repo.nameExists(uid, name, editId)) { fail(duplicateMessage(name)); return; }

        Double grade = null;
        if (status == CourseStatus.GRADED) {
            try {
                grade = Double.parseDouble(etGrade.getText().toString().trim());
            } catch (NumberFormatException ignored) {
                grade = null;
            }
            if (grade == null || !GradeScale.isValidGrade(grade)) {
                fail("Use a grade from the grading system: 1.00, 1.25, 1.50, 1.75, 2.00, 2.25, 2.50, 2.75, 3.00 or 5.00.");
                return;
            }
        }
        boolean updating = editId != 0;
        Course course = new Course(editId, uid, name, units, grade, status, 0);
        if (updating) repo.update(course); else repo.add(course);
        resetForm();
        tvOk.setText((updating ? "Updated " : "Saved ") + name);
        tvOk.setVisibility(View.VISIBLE);
        refresh();
    }

    private void fail(String message) {
        error = message;
        tvOk.setVisibility(View.GONE);
        updateError();
    }

    private String duplicateMessage(String name) {
        return name + " is already in your list. Tap it below to edit its grade instead.";
    }

    /** Shows the last error, or a live warning while the typed name is already taken. */
    private void updateError() {
        String message = error;
        if (message.isEmpty()) {
            String name = Course.normalizeName(etCourse.getText().toString());
            if (!name.isEmpty() && app().getCourses().nameExists(user().getId(), name, editId)) {
                message = duplicateMessage(name);
            }
        }
        tvError.setText(message);
        tvError.setVisibility(message.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void setUnits(int value) {
        units = Math.max(1, Math.min(9, value));
        tvUnits.setText(String.valueOf(units));
    }

    private void resetForm() {
        editId = 0;
        etCourse.setText("");
        etGrade.setText("");
        status = CourseStatus.GRADED;
        cgStatus.check(R.id.chipGraded);
        setUnits(3);
        error = "";
        tvFormTitle.setText("Add grades");
        btnSave.setText("Save grade");
        btnCancelEdit.setVisibility(View.GONE);
        updateError();
        refresh();
    }

    // ---- list actions ----

    @Override
    public void onEdit(Course c) {
        editId = c.getId();
        etCourse.setText(c.getName());
        setUnits(c.getUnits());
        etGrade.setText(c.isGraded() ? c.getGradeText() : "");
        cgStatus.check(c.getStatus() == CourseStatus.INC ? R.id.chipInc
                : c.getStatus() == CourseStatus.DROPPED ? R.id.chipDropped : R.id.chipGraded);
        tvFormTitle.setText("Update grade");
        btnSave.setText("Update grade");
        btnCancelEdit.setVisibility(View.VISIBLE);
        tvOk.setVisibility(View.GONE);
        error = "";
        updateError();
        refresh();
    }

    @Override
    public void onDelete(Course c) {
        app().getCourses().softDelete(c.getId(), System.currentTimeMillis());
        if (editId == c.getId()) resetForm();
        tvOk.setText("Deleted " + c.getName() + ". You can restore it from Recently deleted for 30 days.");
        tvOk.setVisibility(View.VISIBLE);
        refresh();
    }

    // ---- recently deleted ----

    private void renderBin(long uid) {
        List<Course> trash = app().getCourses().getRecentlyDeleted(uid);
        btnBin.setText("Recently deleted (" + trash.size() + ")");
        llBin.setVisibility(binOpen ? View.VISIBLE : View.GONE);
        tvBinEmpty.setVisibility(trash.isEmpty() ? View.VISIBLE : View.GONE);
        llTrash.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        long now = System.currentTimeMillis();
        for (Course c : trash) {
            View row = inflater.inflate(R.layout.item_trash, llTrash, false);
            long days = (now - c.getDeletedAt()) / DAY;
            long left = Math.max(1, 30 - days);
            ((TextView) row.findViewById(R.id.tvTrashName)).setText(c.getName());
            ((TextView) row.findViewById(R.id.tvTrashMeta)).setText(c.getGradeText() + " · deleted "
                    + (days == 0 ? "today" : days + (days == 1 ? " day ago" : " days ago")));
            TextView tvLeft = row.findViewById(R.id.tvTrashLeft);
            tvLeft.setText(left + (left == 1 ? " day left to restore" : " days left to restore"));
            tvLeft.setTextColor(UiUtils.color(requireContext(), left <= 7 ? R.color.pinkText : R.color.muted));
            row.findViewById(R.id.btnRestore).setOnClickListener(v -> restore(c));
            row.findViewById(R.id.btnForever).setOnClickListener(v -> {
                app().getCourses().deleteForever(c.getId());
                binMessage("Deleted " + c.getName() + " for good.");
            });
            llTrash.addView(row);
        }
    }

    private void restore(Course c) {
        if (app().getCourses().nameExists(user().getId(), c.getName(), 0)) {
            binMessage("A course named " + c.getName() + " is already in your list. Delete or rename it first.");
            return;
        }
        app().getCourses().restore(c.getId());
        binMessage("Restored " + c.getName() + ".");
    }

    private void binMessage(String message) {
        tvBinMsg.setText(message);
        tvBinMsg.setVisibility(View.VISIBLE);
        refresh();
    }

    /** A TextWatcher that only cares that the text changed. */
    private static class SimpleWatcher implements TextWatcher {
        private final Runnable action;
        SimpleWatcher(Runnable action) { this.action = action; }
        @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
        @Override public void afterTextChanged(Editable s) { action.run(); }
    }
}
