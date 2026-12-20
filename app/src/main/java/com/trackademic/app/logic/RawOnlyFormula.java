package com.trackademic.app.logic;

/** Shows only the raw grade: no transmutation. */
public class RawOnlyFormula implements TransmutationFormula {
    @Override
    public double apply(double rawPercent) { return rawPercent; }

    @Override
    public boolean transmutes() { return false; }

    @Override
    public String describe() { return "Raw grade only (no transmutation)"; }
}
