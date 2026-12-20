package com.trackademic.app.model;

/** How a course is counted. Only GRADED courses count toward the GWA. */
public enum CourseStatus {
    GRADED("Graded"),
    INC("INC"),
    DROPPED("Dropped");

    private final String label;

    CourseStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static CourseStatus fromName(String name) {
        for (CourseStatus s : values()) {
            if (s.name().equals(name)) return s;
        }
        return GRADED;
    }
}
