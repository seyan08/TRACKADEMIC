package com.trackademic.app.logic;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The school's grading system table. Everything about grades is read from here. */
public final class GradeScale {

    /** One row of the grading table. */
    public static final class Band {
        public final String label;
        public final double grade;
        public final double minPercent;
        public final String range;

        Band(String label, double grade, double minPercent, String range) {
            this.label = label;
            this.grade = grade;
            this.minPercent = minPercent;
            this.range = range;
        }

        public String getGradeText() {
            return String.format(Locale.US, "%.2f", grade);
        }
    }

    private static final List<Band> BANDS = new ArrayList<>();

    static {
        BANDS.add(new Band("Excellent", 1.00, 98, "98 – 100"));
        BANDS.add(new Band("Superior", 1.25, 94, "94 – 97"));
        BANDS.add(new Band("Very Good", 1.50, 90, "90 – 93"));
        BANDS.add(new Band("Good", 1.75, 88, "88 – 89"));
        BANDS.add(new Band("Meritorious", 2.00, 85, "85 – 87"));
        BANDS.add(new Band("Very Satisfactory", 2.25, 83, "83 – 84"));
        BANDS.add(new Band("Satisfactory", 2.50, 80, "80 – 82"));
        BANDS.add(new Band("Fairly Satisfactory", 2.75, 78, "78 – 79"));
        BANDS.add(new Band("Passing", 3.00, 75, "75 – 77"));
    }

    /** Grades a student may record for a course. */
    public static final double[] VALID_GRADES = {1.00, 1.25, 1.50, 1.75, 2.00, 2.25, 2.50, 2.75, 3.00, 5.00};

    private GradeScale() { }

    public static List<Band> getBands() {
        return BANDS;
    }

    /** Reads a (transmuted or raw) percentage. 70 to 74 is remedial, below 70 is failure. */
    public static GradeResult evaluate(double percent) {
        for (Band b : BANDS) {
            if (percent >= b.minPercent) return new GradeResult(b.grade, b.label);
        }
        if (percent >= 70) return new GradeResult(null, "Remedial");
        return new GradeResult(5.00, "Failure");
    }

    public static boolean isValidGrade(double g) {
        for (double v : VALID_GRADES) {
            if (Math.abs(v - g) < 0.0001) return true;
        }
        return false;
    }

    /** Rating name for a recorded grade, for example 1.25 = Superior. */
    public static String describe(double grade) {
        for (Band b : BANDS) {
            if (Math.abs(b.grade - grade) < 0.0001) return b.label;
        }
        return grade >= 5.0 ? "Failure" : "";
    }
}
