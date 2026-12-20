package com.trackademic.app.ui;

import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.logic.GwaCalculator;
import com.trackademic.app.logic.HonorsEvaluator;
import com.trackademic.app.logic.HonorsResult;
import com.trackademic.app.model.Course;
import com.trackademic.app.model.User;

/** The dashboard: GWA ring, honors status, shortcuts and recent courses. */
public class HomeFragment extends BaseFragment {
    private ImageView ivAvatar;
    private TextView tvGwa, tvHonors, tvUnits, tvNext, tvRecentEmpty;
    private CircularProgressIndicator ring;
    private LinearLayout llRecent;

    @Override
    protected int layoutRes() { return R.layout.fragment_home; }

    @Override
    protected void onBind(@NonNull View root) {
        ivAvatar = root.findViewById(R.id.ivAvatar);
        tvGwa = root.findViewById(R.id.tvGwa);
        tvHonors = root.findViewById(R.id.tvHonors);
        tvUnits = root.findViewById(R.id.tvUnits);
        tvNext = root.findViewById(R.id.tvNext);
        tvRecentEmpty = root.findViewById(R.id.tvRecentEmpty);
        ring = root.findViewById(R.id.progressRing);
        llRecent = root.findViewById(R.id.llRecent);

        ivAvatar.setOnClickListener(v -> ((MainActivity) requireActivity()).navigateTo(R.id.nav_settings));
        root.findViewById(R.id.btnTileGrades).setOnClickListener(v -> ((MainActivity) requireActivity()).navigateTo(R.id.nav_grades));
        root.findViewById(R.id.btnTileHonors).setOnClickListener(v -> ((MainActivity) requireActivity()).navigateTo(R.id.nav_honors));
        root.findViewById(R.id.btnTileProject).setOnClickListener(v -> ((MainActivity) requireActivity()).navigateTo(R.id.nav_project));
    }

    @Override
    protected void refresh() {
        User user = user();
        SettingsStore s = app().getSettings();
        List<Course> courses = app().getCourses().getActive(user.getId());
        HonorsResult h = HonorsEvaluator.evaluate(courses,
                s.isConfirmed(user.getId(), HonorsEvaluator.KEY_RESIDENCY),
                s.isConfirmed(user.getId(), HonorsEvaluator.KEY_LOAD));

        double gwa = h.getGwa();
        tvGwa.setText(String.format(Locale.US, "%.3f", gwa));
        tvHonors.setText(h.getShortName());
        UiUtils.pill(tvHonors, UiUtils.color(requireContext(), R.color.mintPale), UiUtils.color(requireContext(), R.color.fixedDarkGreen));
        double fill = gwa == 0 ? 0 : Math.max(0, Math.min(1, (5 - gwa) / 4));
        ring.setProgress((int) Math.round(fill * 100));
        tvUnits.setText(String.valueOf(GwaCalculator.gradedUnits(courses)));
        tvNext.setText(h.getNextLine());
        ivAvatar.setImageBitmap(AvatarRenderer.render(requireContext(), user, UiUtils.dp(requireContext(), 44)));

        List<Course> recent = new ArrayList<>(courses);
        Collections.reverse(recent);
        if (recent.size() > 3) recent = recent.subList(0, 3);
        CourseListRenderer.render(llRecent, recent, false, 0, null);
        tvRecentEmpty.setVisibility(courses.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
