package com.trackademic.app.logic;

import java.util.List;

import com.trackademic.app.model.Course;
import com.trackademic.app.model.Term;

/** One term with its courses and its own GWA. */
public final class TermSummary {
    private final int term;
    private final List<Course> courses;
    private final double gwa;
    private final int gradedUnits;

    public TermSummary(int term, List<Course> courses) {
        this.term = term;
        this.courses = courses;
        this.gwa = GwaCalculator.gwa(courses);
        this.gradedUnits = GwaCalculator.gradedUnits(courses);
    }

    public int getTerm() { return term; }
    public String getLabel() { return Term.label(term); }
    public List<Course> getCourses() { return courses; }
    /** 0 when the term has no graded course. */
    public double getGwa() { return gwa; }
    public int getGradedUnits() { return gradedUnits; }
    public boolean hasGwa() { return gradedUnits > 0; }

    public int getTotalUnits() {
        int units = 0;
        for (Course c : courses) units += c.getUnits();
        return units;
    }
}