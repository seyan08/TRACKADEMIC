package com.trackademic.app.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.Term;

/** Groups courses by term and works out how the GWA moves from term to term. */
public final class TermAnalyzer {
    private TermAnalyzer() { }

    /** Terms in school order. Courses with no term are left out (see unassigned). */
    public static List<TermSummary> group(List<Course> courses) {
        Map<Integer, List<Course>> byTerm = new TreeMap<>();
        for (Course c : courses) {
            if (!Term.isValid(c.getTerm())) continue;
            byTerm.computeIfAbsent(c.getTerm(), k -> new ArrayList<>()).add(c);
        }
        List<TermSummary> list = new ArrayList<>();
        for (Map.Entry<Integer, List<Course>> e : byTerm.entrySet()) {
            list.add(new TermSummary(e.getKey(), e.getValue()));
        }
        return list;
    }

    public static List<Course> unassigned(List<Course> courses) {
        List<Course> list = new ArrayList<>();
        for (Course c : courses) if (!Term.isValid(c.getTerm())) list.add(c);
        return list;
    }

    /** Only the terms that have a GWA; these are the points on the chart. */
    public static List<TermSummary> withGwa(List<TermSummary> terms) {
        List<TermSummary> list = new ArrayList<>();
        for (TermSummary t : terms) if (t.hasGwa()) list.add(t);
        return list;
    }

    /** The latest term a course was put in, or Term.DEFAULT when none was. */
    public static int latestTerm(List<Course> courses) {
        int latest = Term.NONE;
        for (Course c : courses) if (Term.isValid(c.getTerm()) && c.getTerm() > latest) latest = c.getTerm();
        return latest == Term.NONE ? Term.DEFAULT : latest;
    }

    /** Previous GWA minus latest GWA (positive = improved), or null with fewer than two terms. */
    public static Double latestChange(List<TermSummary> graded) {
        int n = graded.size();
        if (n < 2) return null;
        return graded.get(n - 2).getGwa() - graded.get(n - 1).getGwa();
    }

    /** First GWA minus latest GWA, or null with fewer than two terms. */
    public static Double overallChange(List<TermSummary> graded) {
        int n = graded.size();
        if (n < 2) return null;
        return graded.get(0).getGwa() - graded.get(n - 1).getGwa();
    }

    public static Trend trend(List<TermSummary> graded) {
        Double change = latestChange(graded);
        return change == null ? Trend.NOT_ENOUGH : Trend.fromChange(change);
    }
}