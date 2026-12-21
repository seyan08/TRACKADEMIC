package com.trackademic.app.model;

import java.util.ArrayList;
import java.util.List;

/**
 * A school term, stored as one number: year level x 10 + semester.
 * 11 = 1st Year, 1st Sem   12 = 1st Year, 2nd Sem   13 = 1st Year, Midyear   21 = 2nd Year, 1st Sem ...
 * Sorting these numbers sorts the terms in the order a student takes them. 0 means "no term yet".
 */
public final class Term {
    public static final int NONE = 0;
    public static final int DEFAULT = 11;
    public static final int MAX_YEAR = 6;

    private static final String[] YEARS = {"", "1st Year", "2nd Year", "3rd Year", "4th Year", "5th Year", "6th Year"};
    private static final String[] SEMS = {"", "1st Sem", "2nd Sem", "Midyear"};
    private static final String[] SHORT_SEMS = {"", "S1", "S2", "Mid"};

    private Term() { }

    public static int code(int year, int sem) { return year * 10 + sem; }

    public static boolean isValid(int code) {
        int year = code / 10, sem = code % 10;
        return year >= 1 && year <= MAX_YEAR && sem >= 1 && sem <= 3;
    }

    /** "1st Year · 1st Sem", or "No term" for 0. */
    public static String label(int code) {
        if (!isValid(code)) return "No term";
        return YEARS[code / 10] + " · " + SEMS[code % 10];
    }

    /** "Y1 S1", short enough for a chart axis. */
    public static String shortLabel(int code) {
        if (!isValid(code)) return "—";
        return "Y" + (code / 10) + " " + SHORT_SEMS[code % 10];
    }

    /** Every term a student can pick, in order. */
    public static List<Integer> all() {
        List<Integer> list = new ArrayList<>();
        for (int y = 1; y <= MAX_YEAR; y++) {
            for (int s = 1; s <= 3; s++) list.add(code(y, s));
        }
        return list;
    }
}