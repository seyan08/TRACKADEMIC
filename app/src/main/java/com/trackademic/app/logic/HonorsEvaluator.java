package com.trackademic.app.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;

/**
 * Checks a student's courses against a school's Latin honors rules (a HonorsPolicy).
 * A level is reached when the GWA is within its limit and no grade is worse than its lowest allowed grade.
 * Failing, incomplete and dropped subjects block honors when the school's rules say so.
 * Extra requirements such as residency are confirmed by the student.
 */
public final class HonorsEvaluator {
    private HonorsEvaluator() { }

    /**
     * @param confirmed tells whether the student confirmed an extra requirement, given its id
     */
    public static HonorsResult evaluate(List<Course> courses, HonorsPolicy policy, Predicate<String> confirmed) {
        List<HonorsPolicy.Level> levels = policy.getLevels();
        double gwa = GwaCalculator.gwa(courses);
        double worst = GwaCalculator.lowestGrade(courses);
        boolean hasData = false;
        List<Course> failing = new ArrayList<>(), inc = new ArrayList<>(), dropped = new ArrayList<>();
        for (Course c : courses) {
            if (c.isGraded()) {
                hasData = true;
                if (c.getGrade() >= policy.getFailAt()) failing.add(c);
            } else if (c.getStatus() == CourseStatus.INC) {
                inc.add(c);
            } else if (c.getStatus() == CourseStatus.DROPPED) {
                dropped.add(c);
            }
        }
        List<Course> blockFailing = policy.isNoFailing() ? failing : new ArrayList<Course>();
        List<Course> blockInc = policy.isNoIncomplete() ? inc : new ArrayList<Course>();
        List<Course> blockDropped = policy.isNoDropped() ? dropped : new ArrayList<Course>();
        boolean clean = blockFailing.isEmpty() && blockInc.isEmpty() && blockDropped.isEmpty();

        HonorsPolicy.Level tier = null;
        if (hasData) {
            for (HonorsPolicy.Level l : levels) {
                if (l.qualifies(gwa, worst)) { tier = l; break; }
            }
        }
        HonorsPolicy.Level effective = clean ? tier : null;

        boolean allConfirmed = true;
        List<Boolean> extraOk = new ArrayList<>();
        for (HonorsPolicy.Extra x : policy.getExtras()) {
            boolean ok = confirmed.test(x.getId());
            extraOk.add(ok);
            if (!ok) allConfirmed = false;
        }
        String gwaText = String.format(Locale.US, "%.3f", gwa);
        String worstText = HonorsPolicy.format(worst);

        // headline and subline
        String headline, subline;
        if (!hasData) {
            headline = "No data yet";
            subline = "Add your graded courses to check.";
        } else if (!clean) {
            List<String> reasons = new ArrayList<>();
            if (!blockFailing.isEmpty()) reasons.add(blockFailing.size() + (blockFailing.size() > 1 ? " failing grades" : " failing grade"));
            if (!blockInc.isEmpty()) reasons.add(blockInc.size() + " incomplete");
            if (!blockDropped.isEmpty()) reasons.add(blockDropped.size() + " dropped");
            headline = "Not eligible for Latin honors";
            subline = "You have " + join(reasons) + ".";
        } else if (effective == null) {
            headline = "Not eligible for Latin honors";
            subline = "GWA " + gwaText + ", lowest grade " + worstText + ". The limits are not met yet.";
        } else {
            headline = (allConfirmed ? "Eligible for " : "On track for ") + effective.getTitle();
            subline = allConfirmed ? "GWA " + gwaText + ", lowest grade " + worstText + "."
                    : "Confirm your other requirements below to finalize.";
        }

        // next-step hint for the Home screen
        List<String> ruleNames = new ArrayList<>();
        if (policy.isNoFailing()) ruleNames.add("failing");
        if (policy.isNoIncomplete()) ruleNames.add("incomplete");
        if (policy.isNoDropped()) ruleNames.add("dropped");
        String nextLine;
        if (courses.isEmpty()) {
            nextLine = "Add a course to start tracking your standing.";
        } else if (!hasData) {
            nextLine = "Add a graded course to see where you stand.";
        } else if (!clean) {
            nextLine = "A " + orList(ruleNames) + " subject makes you ineligible for Latin honors under your school's rules.";
        } else if (effective != null && effective == levels.get(0)) {
            nextLine = "You meet the " + effective.getTitle() + " GWA and lowest-grade limits."
                    + (allConfirmed ? "" : " Confirm your other requirements in Honors.");
        } else {
            HonorsPolicy.Level target = effective == null ? levels.get(levels.size() - 1)
                    : levels.get(levels.indexOf(effective) - 1);
            String why = gwa > target.getMaxGwa()
                    ? "Your GWA is " + String.format(Locale.US, "%.3f", gwa - target.getMaxGwa())
                    + " above the " + HonorsPolicy.format(target.getMaxGwa()) + " limit."
                    : "Your lowest grade (" + worstText + ") is above the "
                    + HonorsPolicy.format(target.getMaxLowest()) + " limit.";
            nextLine = "Next up: " + target.getTitle() + ". " + why;
        }

        String shortName = !hasData ? "NO DATA YET" : effective == null ? "NO HONORS YET" : effective.getTitle().toUpperCase(Locale.ROOT);

        // checklist
        StringBuilder limits = new StringBuilder(), lows = new StringBuilder();
        double bestLowLimit = 0;
        for (int i = 0; i < levels.size(); i++) {
            HonorsPolicy.Level l = levels.get(i);
            if (i > 0) { limits.append(", "); lows.append(", "); }
            limits.append(HonorsPolicy.format(l.getMaxGwa())).append(' ').append(l.getTitle());
            lows.append(HonorsPolicy.format(l.getMaxLowest())).append(' ').append(l.getTitle());
            bestLowLimit = Math.max(bestLowLimit, l.getMaxLowest());
        }
        double gwaLimit = levels.get(levels.size() - 1).getMaxGwa();

        List<Requirement> reqs = new ArrayList<>();
        reqs.add(new Requirement("GWA within the limit",
                hasData ? "Your GWA is " + gwaText + ". Limits: " + limits + "."
                        : "Add graded courses to compute your GWA.",
                !hasData ? Requirement.Status.CONFIRM : (gwa <= gwaLimit ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        reqs.add(new Requirement("Lowest grade within the limit",
                hasData ? "Your lowest grade is " + worstText + ". Limits: " + lows + "."
                        : "No graded courses yet.",
                !hasData ? Requirement.Status.CONFIRM : (worst <= bestLowLimit ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        if (policy.isNoFailing()) {
            reqs.add(new Requirement("No failing grade",
                    failing.isEmpty() ? "None of your courses is " + HonorsPolicy.format(policy.getFailAt()) + " or worse." : names(failing),
                    !hasData ? Requirement.Status.CONFIRM : (failing.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        }
        if (policy.isNoIncomplete()) {
            reqs.add(new Requirement("No incomplete grade",
                    inc.isEmpty() ? "No course is marked INC." : names(inc),
                    inc.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET, null));
        }
        if (policy.isNoDropped()) {
            reqs.add(new Requirement("No dropped subject",
                    dropped.isEmpty() ? "No course is marked Dropped." : names(dropped),
                    dropped.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET, null));
        }
        for (int i = 0; i < policy.getExtras().size(); i++) {
            HonorsPolicy.Extra x = policy.getExtras().get(i);
            reqs.add(new Requirement(x.getLabel(), x.getDetail(),
                    extraOk.get(i) ? Requirement.Status.MET : Requirement.Status.CONFIRM, x.getId()));
        }

        return new HonorsResult(gwa, worst, hasData, clean, effective, allConfirmed,
                reqs, headline, subline, nextLine, shortName, policy);
    }

    private static String names(List<Course> list) {
        List<String> n = new ArrayList<>();
        for (Course c : list) n.add(c.getName());
        return join(n);
    }

    private static String join(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private static String orList(List<String> parts) {
        if (parts.size() <= 1) return join(parts);
        return join(parts.subList(0, parts.size() - 1)) + " or " + parts.get(parts.size() - 1);
    }
}