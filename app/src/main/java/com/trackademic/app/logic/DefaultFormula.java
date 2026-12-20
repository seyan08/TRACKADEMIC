package com.trackademic.app.logic;

/** The default formula: 37.5 + (raw % x 0.625). */
public class DefaultFormula extends LinearFormula {
    public static final double BASE = 37.5;
    public static final double MULTIPLIER = 0.625;

    public DefaultFormula() {
        super(BASE, MULTIPLIER);
    }
}
