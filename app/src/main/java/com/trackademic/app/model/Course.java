package com.trackademic.app.model;

import java.util.Locale;

import com.trackademic.app.logic.GradeScale;

/** One course record. A course with deletedAt > 0 sits in "Recently deleted". */
public class Course {
    private long id;
    private final long userId;
    private String name;
    private int units;
    private Double grade; // null unless status == GRADED
    private CourseStatus status;
    private long deletedAt; // 0 = active
    private int term; // see Term; 0 = no term yet

    public Course(long id, long userId, String name, int units, Double grade,
                  CourseStatus status, long deletedAt) {
        this(id, userId, name, units, grade, status, deletedAt, 0);
    }

    public Course(long id, long userId, String name, int units, Double grade,
                  CourseStatus status, long deletedAt, int term) {
        this.term = term;
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.units = units;
        this.grade = grade;
        this.status = status;
        this.deletedAt = deletedAt;
    }

    /** Course names are stored trimmed, upper-case and with single spaces. */
    public static String normalizeName(String raw) {
        return raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    public boolean isGraded() {
        return status == CourseStatus.GRADED && grade != null;
    }

    public boolean isDeleted() {
        return deletedAt > 0;
    }

    public String getGradeText() {
        if (isGraded()) return String.format(Locale.US, "%.2f", grade);
        return status == CourseStatus.INC ? "INC" : "DRP";
    }

    public String getDescription() {
        if (isGraded()) return GradeScale.describe(grade);
        return status == CourseStatus.INC ? "Incomplete, not counted" : "Dropped, not counted";
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getUserId() { return userId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public int getUnits() { return units; }
    public void setUnits(int units) { this.units = units; }
    public Double getGrade() { return grade; }
    public void setGrade(Double grade) { this.grade = grade; }
    public CourseStatus getStatus() { return status; }
    public void setStatus(CourseStatus status) { this.status = status; }
    public long getDeletedAt() { return deletedAt; }
    public void setDeletedAt(long deletedAt) { this.deletedAt = deletedAt; }
    public int getTerm() { return term; }
    public void setTerm(int term) { this.term = term; }
}