package com.trackademic.app.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.CourseStatus;

/**
 * Latin honors rules:
 * Summa: GWA up to 1.25, no grade below 1.75. Magna: up to 1.50, none below 2.00.
 * Cum laude: up to 1.75, none below 2.50. No failing, incomplete or dropped subject.
 * Residency and regular load are confirmed by the student.
 */
public final class HonorsEvaluator {
    public static final String KEY_RESIDENCY = "residency";
    public static final String KEY_LOAD = "load";

    private HonorsEvaluator() { }

    public static HonorsResult evaluate(List<Course> courses, boolean residencyOk, boolean loadOk) {
        double gwa = GwaCalculator.gwa(courses);
        double worst = GwaCalculator.lowestGrade(courses);
        boolean hasData = false;
        List<Course> failing = new ArrayList<>(), inc = new ArrayList<>(), dropped = new ArrayList<>();
        for (Course c : courses) {
            if (c.isGraded()) {
                hasData = true;
                if (c.getGrade() >= 5.0) failing.add(c);
            } else if (c.getStatus() == CourseStatus.INC) {
                inc.add(c);
            } else if (c.getStatus() == CourseStatus.DROPPED) {
                dropped.add(c);
            }
        }
        boolean clean = failing.isEmpty() && inc.isEmpty() && dropped.isEmpty();

        HonorsTier tier = null;
        if (hasData) {
            for (HonorsTier t : HonorsTier.values()) {
                if (t.qualifies(gwa, worst)) { tier = t; break; }
            }
        }
        HonorsTier effective = clean ? tier : null;
        boolean confirmed = residencyOk && loadOk;
        String gwaText = String.format(Locale.US, "%.3f", gwa);
        String worstText = String.format(Locale.US, "%.2f", worst);

        // headline and subline
        String headline, subline;
        if (!hasData) {
            headline = "No data yet";
            subline = "Add your graded courses to check.";
        } else if (!clean) {
            List<String> reasons = new ArrayList<>();
            if (!failing.isEmpty()) reasons.add(failing.size() + (failing.size() > 1 ? " failing grades" : " failing grade"));
            if (!inc.isEmpty()) reasons.add(inc.size() + " incomplete");
            if (!dropped.isEmpty()) reasons.add(dropped.size() + " dropped");
            headline = "Not eligible for Latin honors";
            subline = "You have " + join(reasons) + ".";
        } else if (effective == null) {
            headline = "Not eligible for Latin honors";
            subline = "GWA " + gwaText + ", lowest grade " + worstText + ". The limits are not met yet.";
        } else {
            headline = (confirmed ? "Eligible for " : "On track for ") + effective.getTitle();
            subline = confirmed ? "GWA " + gwaText + ", lowest grade " + worstText + "."
                    : "Confirm residency and load below to finalize.";
        }

        // next-step hint for the Home screen
        String nextLine;
        if (courses.isEmpty()) {
            nextLine = "Add a course to start tracking your standing.";
        } else if (!hasData) {
            nextLine = "Add a graded course to see where you stand.";
        } else if (!clean) {
            nextLine = "A failing, incomplete or dropped subject makes you ineligible for Latin honors.";
        } else if (effective == HonorsTier.SUMMA) {
            nextLine = "You meet the Summa cum laude GWA and lowest-grade limits. Confirm residency and load in Honors.";
        } else {
            HonorsTier target = effective == null ? HonorsTier.CUM_LAUDE : HonorsTier.values()[effective.ordinal() - 1];
            String why = gwa > target.getMaxGwa()
                    ? "Your GWA is " + String.format(Locale.US, "%.3f", gwa - target.getMaxGwa())
                    + " above the " + String.format(Locale.US, "%.2f", target.getMaxGwa()) + " limit."
                    : "Your lowest grade (" + worstText + ") is above the "
                    + String.format(Locale.US, "%.2f", target.getMaxLowestGrade()) + " limit.";
            nextLine = "Next up: " + target.getTitle() + ". " + why;
        }

        String shortName = !hasData ? "NO DATA YET" : effective == null ? "NO HONORS YET" : effective.getTitle().toUpperCase(Locale.ROOT);

        // checklist
        List<Requirement> reqs = new ArrayList<>();
        reqs.add(new Requirement("GWA within the limit",
                hasData ? "Your GWA is " + gwaText + ". Limits: 1.25 Summa, 1.50 Magna, 1.75 Cum laude."
                        : "Add graded courses to compute your GWA.",
                !hasData ? Requirement.Status.CONFIRM : (gwa <= 1.75 ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        reqs.add(new Requirement("Lowest grade within the limit",
                hasData ? "Your lowest grade is " + worstText + ". Limits: 1.75 Summa, 2.00 Magna, 2.50 Cum laude."
                        : "No graded courses yet.",
                !hasData ? Requirement.Status.CONFIRM : (worst <= 2.5 ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        reqs.add(new Requirement("No failing grade",
                failing.isEmpty() ? "None of your courses has a 5.00." : names(failing),
                !hasData ? Requirement.Status.CONFIRM : (failing.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET), null));
        reqs.add(new Requirement("No incomplete grade",
                inc.isEmpty() ? "No course is marked INC." : names(inc),
                inc.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET, null));
        reqs.add(new Requirement("No dropped subject",
                dropped.isEmpty() ? "No course is marked Dropped." : names(dropped),
                dropped.isEmpty() ? Requirement.Status.MET : Requirement.Status.NOT_MET, null));
        reqs.add(new Requirement("Residency",
                "Finished the required years or units in your school. Rules differ by school, so confirm yours.",
                residencyOk ? Requirement.Status.MET : Requirement.Status.CONFIRM, KEY_RESIDENCY));
        reqs.add(new Requirement("Regular load",
                "Carried the regular load each term, as your school defines it.",
                loadOk ? Requirement.Status.MET : Requirement.Status.CONFIRM, KEY_LOAD));

        return new HonorsResult(gwa, worst, hasData, clean, effective, confirmed, reqs, headline, subline, nextLine, shortName);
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
}
