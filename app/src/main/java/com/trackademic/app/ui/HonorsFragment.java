package com.trackademic.app.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;
import java.util.Locale;

import com.trackademic.app.R;
import com.trackademic.app.data.PolicyStore;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.logic.HonorsPolicy;
import com.trackademic.app.logic.HonorsResult;
import com.trackademic.app.logic.Requirement;
import com.trackademic.app.model.Course;
import com.trackademic.app.model.User;
import com.trackademic.app.ui.widget.HonorsScaleView;

/** Latin honors: the school's rules, status, scale, level list and the requirements checklist. */
public class HonorsFragment extends BaseFragment {
    private TextView tvTitle, tvSub, tvPolicyTitle, tvPolicyNote;
    private HonorsScaleView scale;
    private LinearLayout llTiers, llReqs;

    @Override
    protected int layoutRes() { return R.layout.fragment_honors; }

    @Override
    protected void onBind(@NonNull View root) {
        tvTitle = root.findViewById(R.id.tvHonorsTitle);
        tvSub = root.findViewById(R.id.tvHonorsSub);
        tvPolicyTitle = root.findViewById(R.id.tvPolicyTitle);
        tvPolicyNote = root.findViewById(R.id.tvPolicyNote);
        scale = root.findViewById(R.id.scaleView);
        llTiers = root.findViewById(R.id.llTiers);
        llReqs = root.findViewById(R.id.llReqs);

        root.findViewById(R.id.btnEditRules).setOnClickListener(v -> {
            int containerId = ((View) requireView().getParent()).getId();
            getParentFragmentManager().beginTransaction()
                    .replace(containerId, new PolicyEditorFragment()).commit();
        });
    }

    @Override
    protected void refresh() {
        Context ctx = requireContext();
        User user = user();
        SettingsStore s = app().getSettings();
        PolicyStore policies = new PolicyStore(ctx, app().getCourses().cloud());
        List<Course> courses = app().getCourses().getActive(user.getId());
        HonorsResult h = policies.evaluate(user.getId(), courses, s);
        boolean custom = !h.getPolicy().isDefault();

        tvPolicyTitle.setText(custom ? "Your school's rules" : "Default rules");
        tvPolicyNote.setText(custom ? "The levels and requirements below are the ones you set."
                : "Common rules for Philippine universities. Schools differ, so edit them to match your student handbook.");

        tvTitle.setText(h.getHeadline());
        tvSub.setText(h.getSubline());
        scale.setScale(h.getLevels(), h.getGwa());

        LayoutInflater inflater = LayoutInflater.from(ctx);
        llTiers.removeAllViews();
        List<HonorsPolicy.Level> levels = h.getLevels();
        for (int i = 0; i < levels.size(); i++) {
            HonorsPolicy.Level level = levels.get(i);
            double lower = i == 0 ? 1.0 : levels.get(i - 1).getMaxGwa() + 0.01;
            View row = inflater.inflate(R.layout.item_tier, llTiers, false);
            boolean here = h.reaches(level);
            ((MaterialCardView) row).setCardBackgroundColor(UiUtils.color(ctx, here ? R.color.mint : R.color.card));
            ((MaterialCardView) row).setStrokeColor(UiUtils.color(ctx, R.color.brandGreen));
            ((MaterialCardView) row).setStrokeWidth(here ? UiUtils.dp(ctx, 2) : 0);
            ((TextView) row.findViewById(R.id.tvTierName)).setText(level.getTitle());
            ((TextView) row.findViewById(R.id.tvTierRange)).setText(String.format(Locale.US,
                    "GWA %.2f – %.2f · lowest grade %.2f", lower, level.getMaxGwa(), level.getMaxLowest()));
            TextView tag = row.findViewById(R.id.tvTierTag);
            String text;
            if (here) text = "You are here";
            else if (h.getTier() != null && h.isClean() && levels.indexOf(h.getTier()) < i) text = "Lower tier";
            else text = "Aim higher";
            tag.setText(text);
            if (here) UiUtils.pill(tag, UiUtils.color(ctx, R.color.brandGreen), UiUtils.color(ctx, R.color.white));
            else UiUtils.pill(tag, UiUtils.color(ctx, R.color.pinkSoft), UiUtils.color(ctx, R.color.onPink));
            llTiers.addView(row);
        }

        llReqs.removeAllViews();
        for (Requirement r : h.getRequirements()) {
            View row = inflater.inflate(R.layout.item_requirement, llReqs, false);
            ((TextView) row.findViewById(R.id.tvReqLabel)).setText(r.getLabel());
            TextView detail = row.findViewById(R.id.tvReqDetail);
            detail.setText(r.getDetail());
            detail.setVisibility(r.getDetail() == null || r.getDetail().isEmpty() ? View.GONE : View.VISIBLE);
            TextView tag = row.findViewById(R.id.tvReqTag);
            switch (r.getStatus()) {
                case MET:
                    tag.setText("Met");
                    UiUtils.pill(tag, UiUtils.color(ctx, R.color.brandGreen), UiUtils.color(ctx, R.color.white));
                    break;
                case NOT_MET:
                    tag.setText("Not met");
                    UiUtils.pill(tag, UiUtils.color(ctx, R.color.brandPink), UiUtils.color(ctx, R.color.white));
                    break;
                default:
                    tag.setText("Confirm");
                    UiUtils.pill(tag, UiUtils.color(ctx, R.color.pinkSoft), UiUtils.color(ctx, R.color.onPink));
            }
            View toggleRow = row.findViewById(R.id.rowToggle);
            if (r.hasToggle()) {
                toggleRow.setVisibility(View.VISIBLE);
                MaterialSwitch sw = row.findViewById(R.id.switchReq);
                sw.setContentDescription("I meet the " + r.getLabel() + " requirement");
                sw.setChecked(s.isConfirmed(user.getId(), r.getToggleKey()));
                sw.setOnCheckedChangeListener((b, checked) -> {
                    s.setConfirmed(user.getId(), r.getToggleKey(), checked);
                    new com.trackademic.app.data.PrefsSync(app()).push();
                    refresh();
                });
            } else {
                toggleRow.setVisibility(View.GONE);
            }
            llReqs.addView(row);
        }
    }
}