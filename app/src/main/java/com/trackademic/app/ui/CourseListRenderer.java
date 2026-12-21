package com.trackademic.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.card.MaterialCardView;

import java.util.List;

import com.trackademic.app.R;
import com.trackademic.app.model.Course;

/** Fills a LinearLayout with one card per course. */
public final class CourseListRenderer {

    public interface Listener {
        void onEdit(Course course);
        void onDelete(Course course);
    }

    private CourseListRenderer() { }

    public static void render(LinearLayout container, List<Course> courses, boolean showDelete,
                              long highlightId, Listener listener) {
        Context ctx = container.getContext();
        LayoutInflater inflater = LayoutInflater.from(ctx);
        container.removeAllViews();
        for (Course c : courses) {
            View row = inflater.inflate(R.layout.item_course, container, false);
            MaterialCardView card = row.findViewById(R.id.cardCourse);
            TextView name = row.findViewById(R.id.tvCourseName);
            TextView meta = row.findViewById(R.id.tvCourseMeta);
            TextView grade = row.findViewById(R.id.tvCourseGrade);
            ImageButton delete = row.findViewById(R.id.btnCourseDelete);

            name.setText(c.getName());
            meta.setText(c.getUnits() + " units · " + c.getDescription());
            grade.setText(c.getGradeText());
            colorGrade(grade, c);
            card.setCardBackgroundColor(UiUtils.color(ctx, c.getId() == highlightId ? R.color.mint : R.color.card));
            delete.setVisibility(showDelete ? View.VISIBLE : View.GONE);

            if (listener != null) {
                card.setOnClickListener(v -> listener.onEdit(c));
                delete.setOnClickListener(v -> listener.onDelete(c));
            }
            container.addView(row);
        }
    }

    private static void colorGrade(TextView tv, Course c) {
        Context ctx = tv.getContext();
        if (!c.isGraded() || c.getGrade() > 1.5 && c.getGrade() <= 2.5) {
            UiUtils.tag(tv, UiUtils.color(ctx, R.color.pinkSoft), UiUtils.color(ctx, R.color.onPink), 12);
        } else if (c.getGrade() <= 1.5) {
            UiUtils.tag(tv, UiUtils.color(ctx, R.color.mint), UiUtils.color(ctx, R.color.onMint), 12);
        } else {
            UiUtils.tag(tv, UiUtils.color(ctx, R.color.brandPink), UiUtils.color(ctx, R.color.white), 12);
        }
    }
}
