package com.trackademic.app.logic;

import java.util.Locale;

/** Outcome of reading a percentage against the grading system. */
public class GradeResult {
    private final Double grade; // null = remedial (70 to 74)
    private final String label;

    public GradeResult(Double grade, String label) {
        this.grade = grade;
        this.label = label;
    }

    public boolean isRemedial() { return grade == null; }
    public Double getGrade() { return grade; }
    public String getLabel() { return label; }

    public String getGradeText() {
        return grade == null ? "3.00 or 5.00" : String.format(Locale.US, "%.2f", grade);
    }
}
