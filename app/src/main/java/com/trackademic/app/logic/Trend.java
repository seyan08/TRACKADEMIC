package com.trackademic.app.logic;

/** Whether the student is getting better. In this grading system a LOWER GWA is better. */
public enum Trend {
    NOT_ENOUGH, IMPROVING, STEADY, DECLINING;

    /** Terms closer than this (in GWA points) count as "steady". */
    public static final double STEADY_BAND = 0.02;

    /** change = previous GWA minus latest GWA, so a positive change means improvement. */
    public static Trend fromChange(double change) {
        if (change > STEADY_BAND) return IMPROVING;
        if (change < -STEADY_BAND) return DECLINING;
        return STEADY;
    }
}