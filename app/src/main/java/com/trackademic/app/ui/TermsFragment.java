package com.trackademic.app.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.google.android.material.button.MaterialButton;

import com.trackademic.app.R;
import com.trackademic.app.logic.TermAnalyzer;
import com.trackademic.app.logic.TermSummary;
import com.trackademic.app.logic.Trend;
import com.trackademic.app.model.Course;
import com.trackademic.app.model.Term;
import com.trackademic.app.ui.widget.TrendChartView;

/** Courses grouped by term, each term's GWA, and a chart that shows whether the student is improving. */
public class TermsFragment extends BaseFragment implements CourseListRenderer.Listener {
    private TextView tvHeadline, tvNote, tvChartHint, tvEmpty;
    private TrendChartView chart;
    private LinearLayout llTerms, llUnassigned, llUnassignedCourses;

    @Override
    protected int layoutRes() { return R.layout.fragment_terms; }

    @Override
    protected void onBind(@NonNull View root) {
        tvHeadline = root.findViewById(R.id.tvTrendHeadline);
        tvNote = root.findViewById(R.id.tvTrendNote);
        tvChartHint = root.findViewById(R.id.tvChartHint);
        tvEmpty = root.findViewById(R.id.tvTermsEmpty);
        chart = root.findViewById(R.id.trendChart);
        llTerms = root.findViewById(R.id.llTerms);
        llUnassigned = root.findViewById(R.id.llUnassigned);
        llUnassignedCourses = root.findViewById(R.id.llUnassignedCourses);

        MaterialButton back = root.findViewById(R.id.btnBack);
        back.setOnClickListener(v -> goBack());
        // the phone's back button also returns to Grades
        requireActivity().getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { goBack(); }
        });
    }

    /** Shows the Grades screen again in the same container that holds this screen. */
    private void goBack() {
        int containerId = ((View) requireView().getParent()).getId();
        getParentFragmentManager().beginTransaction().replace(containerId, new GradesFragment()).commit();
    }

    @Override
    protected void refresh() {
        List<Course> courses = app().getCourses().getActive(user().getId());
        List<TermSummary> terms = TermAnalyzer.group(courses);
        List<TermSummary> graded = TermAnalyzer.withGwa(terms);

        renderTrend(graded);
        renderTerms(terms);

        List<Course> loose = TermAnalyzer.unassigned(courses);
        llUnassigned.setVisibility(loose.isEmpty() ? View.GONE : View.VISIBLE);
        CourseListRenderer.render(llUnassignedCourses, loose, false, 0, this);
        tvEmpty.setVisibility(terms.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // ---- trend card ----

    private void renderTrend(List<TermSummary> graded) {
        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (TermSummary t : graded) {
            labels.add(Term.shortLabel(t.getTerm()));
            values.add(t.getGwa());
        }
        chart.setData(labels, values);
        boolean hasData = !graded.isEmpty();
        chart.setVisibility(hasData ? View.VISIBLE : View.GONE);
        tvChartHint.setVisibility(hasData ? View.VISIBLE : View.GONE);

        Trend trend = TermAnalyzer.trend(graded);
        Double change = TermAnalyzer.latestChange(graded);
        switch (trend) {
            case IMPROVING:
                tvHeadline.setText("You're improving");
                tvHeadline.setTextColor(UiUtils.color(requireContext(), R.color.fixedBrandGreen));
                tvNote.setText(String.format(Locale.US, "Your latest term is %.3f better than the one before.", change));
                break;
            case DECLINING:
                tvHeadline.setText("Your GWA slipped");
                tvHeadline.setTextColor(UiUtils.color(requireContext(), R.color.pinkText));
                tvNote.setText(String.format(Locale.US, "Your latest term is %.3f worse than the one before. You can bring it back up.", -change));
                break;
            case STEADY:
                tvHeadline.setText("Holding steady");
                tvHeadline.setTextColor(UiUtils.color(requireContext(), R.color.ink));
                tvNote.setText("Your last two terms are about the same.");
                break;
            default:
                tvHeadline.setText(hasData ? "One term so far" : "No trend yet");
                tvHeadline.setTextColor(UiUtils.color(requireContext(), R.color.ink));
                tvNote.setText("Grade courses in at least two terms to see if you're improving.");
        }
        Double overall = TermAnalyzer.overallChange(graded);
        if (overall != null && graded.size() > 2) {
            TermSummary first = graded.get(0), last = graded.get(graded.size() - 1);
            tvNote.append(String.format(Locale.US, " Since %s: %.3f to %.3f.", first.getLabel(), first.getGwa(), last.getGwa()));
        }
    }

    // ---- one section per term ----

    private void renderTerms(List<TermSummary> terms) {
        llTerms.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        TermSummary previous = null;
        for (TermSummary t : terms) {
            View section = inflater.inflate(R.layout.item_term, llTerms, false);
            ((TextView) section.findViewById(R.id.tvTermName)).setText(t.getLabel());
            int n = t.getCourses().size();
            ((TextView) section.findViewById(R.id.tvTermMeta)).setText(
                    n + (n == 1 ? " course · " : " courses · ") + t.getTotalUnits() + " units");

            TextView gwa = section.findViewById(R.id.tvTermGwa);
            TextView delta = section.findViewById(R.id.tvTermDelta);
            if (t.hasGwa()) {
                gwa.setText(String.format(Locale.US, "%.3f", t.getGwa()));
                if (t.getGwa() <= 1.75) {
                    UiUtils.tag(gwa, UiUtils.color(requireContext(), R.color.mint), UiUtils.color(requireContext(), R.color.onMint), 12);
                } else {
                    UiUtils.tag(gwa, UiUtils.color(requireContext(), R.color.pinkSoft), UiUtils.color(requireContext(), R.color.onPink), 12);
                }
            } else {
                gwa.setText("No GWA");
                UiUtils.tag(gwa, UiUtils.color(requireContext(), R.color.card), UiUtils.color(requireContext(), R.color.muted), 12);
            }

            if (t.hasGwa() && previous != null) {
                double change = previous.getGwa() - t.getGwa();
                Trend trend = Trend.fromChange(change);
                if (trend == Trend.IMPROVING) {
                    delta.setText(String.format(Locale.US, "▲ %.3f better", change));
                    delta.setTextColor(UiUtils.color(requireContext(), R.color.fixedBrandGreen));
                } else if (trend == Trend.DECLINING) {
                    delta.setText(String.format(Locale.US, "▼ %.3f worse", -change));
                    delta.setTextColor(UiUtils.color(requireContext(), R.color.pinkText));
                } else {
                    delta.setText("● same");
                    delta.setTextColor(UiUtils.color(requireContext(), R.color.muted));
                }
                delta.setVisibility(View.VISIBLE);
            } else {
                delta.setVisibility(View.GONE);
            }
            if (t.hasGwa()) previous = t;

            LinearLayout list = section.findViewById(R.id.llTermCourses);
            CourseListRenderer.render(list, t.getCourses(), false, 0, this);
            llTerms.addView(section);
        }
    }

    // ---- tapping a course lets you move it to another term ----

    @Override
    public void onEdit(Course course) {
        TermPicker.show(requireContext(), course.getTerm(), term -> {
            app().getCourses().setTerm(course.getId(), term);
            refresh();
        });
    }

    @Override
    public void onDelete(Course course) {
        // Deleting happens on the Grades screen.
    }
}