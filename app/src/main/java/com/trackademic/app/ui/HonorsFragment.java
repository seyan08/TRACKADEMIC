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

import com.trackademic.app.R;
import com.trackademic.app.data.SettingsStore;
import com.trackademic.app.logic.HonorsEvaluator;
import com.trackademic.app.logic.HonorsResult;
import com.trackademic.app.logic.HonorsTier;
import com.trackademic.app.logic.Requirement;
import com.trackademic.app.model.Course;
import com.trackademic.app.model.User;
import com.trackademic.app.ui.widget.HonorsScaleView;

/** Latin honors: status, scale, tier list and the requirements checklist. */
public class HonorsFragment extends BaseFragment {
    private TextView tvTitle, tvSub;
    private HonorsScaleView scale;
    private LinearLayout llTiers, llReqs;

    @Override
    protected int layoutRes() { return R.layout.fragment_honors; }

    @Override
    protected void onBind(@NonNull View root) {
        tvTitle = root.findViewById(R.id.tvHonorsTitle);
        tvSub = root.findViewById(R.id.tvHonorsSub);
        scale = root.findViewById(R.id.scaleView);
        llTiers = root.findViewById(R.id.llTiers);
        llReqs = root.findViewById(R.id.llReqs);
    }

    @Override
    protected void refresh() {
        Context ctx = requireContext();
        User user = user();
        SettingsStore s = app().getSettings();
        List<Course> courses = app().getCourses().getActive(user.getId());
        HonorsResult h = HonorsEvaluator.evaluate(courses,
                s.isConfirmed(user.getId(), HonorsEvaluator.KEY_RESIDENCY),
                s.isConfirmed(user.getId(), HonorsEvaluator.KEY_LOAD));

        tvTitle.setText(h.getHeadline());
        tvSub.setText(h.getSubline());
        scale.setGwa(h.getGwa());

        LayoutInflater inflater = LayoutInflater.from(ctx);
        llTiers.removeAllViews();
        for (HonorsTier tier : HonorsTier.values()) {
            View row = inflater.inflate(R.layout.item_tier, llTiers, false);
            boolean here = h.reaches(tier);
            ((MaterialCardView) row).setCardBackgroundColor(UiUtils.color(ctx, here ? R.color.mint : R.color.card));
            ((MaterialCardView) row).setStrokeColor(UiUtils.color(ctx, R.color.brandGreen));
            ((MaterialCardView) row).setStrokeWidth(here ? UiUtils.dp(ctx, 2) : 0);
            ((TextView) row.findViewById(R.id.tvTierName)).setText(tier.getTitle());
            ((TextView) row.findViewById(R.id.tvTierRange)).setText(String.format(java.util.Locale.US,
                    "GWA %s · lowest grade %.2f", tier.getGwaRange(), tier.getMaxLowestGrade()));
            TextView tag = row.findViewById(R.id.tvTierTag);
            String text;
            if (here) text = "You are here";
            else if (h.getTier() != null && h.isClean() && h.getTier().ordinal() < tier.ordinal()) text = "Lower tier";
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
            ((TextView) row.findViewById(R.id.tvReqDetail)).setText(r.getDetail());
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
                    refresh();
                });
            } else {
                toggleRow.setVisibility(View.GONE);
            }
            llReqs.addView(row);
        }
    }
}
