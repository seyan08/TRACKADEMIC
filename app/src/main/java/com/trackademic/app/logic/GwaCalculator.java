package com.trackademic.app.logic;

import java.util.List;

import com.trackademic.app.model.Course;

/** GWA = sum(units x grade) / sum(units), over graded courses only. */
public final class GwaCalculator {
    private GwaCalculator() { }

    public static double gwa(List<Course> courses) {
        int units = 0;
        double weighted = 0;
        for (Course c : courses) {
            if (!c.isGraded()) continue;
            units += c.getUnits();
            weighted += c.getUnits() * c.getGrade();
        }
        if (units == 0) return 0;
        return Math.round(weighted / units * 1000.0) / 1000.0;
    }

    public static int gradedUnits(List<Course> courses) {
        int units = 0;
        for (Course c : courses) if (c.isGraded()) units += c.getUnits();
        return units;
    }

    /** The worst (highest) recorded grade, or 0 with no graded course. */
    public static double lowestGrade(List<Course> courses) {
        double worst = 0;
        for (Course c : courses) if (c.isGraded() && c.getGrade() > worst) worst = c.getGrade();
        return worst;
    }
}
