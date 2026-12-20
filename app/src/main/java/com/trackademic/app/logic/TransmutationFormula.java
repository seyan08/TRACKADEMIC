package com.trackademic.app.logic;

/** Strategy: turns a raw percentage into the grade the school reads. */
public interface TransmutationFormula {
    double apply(double rawPercent);

    /** False when the raw grade is used as is. */
    boolean transmutes();

    String describe();
}
