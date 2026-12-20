package com.trackademic.app.logic;

/** base + (raw % x multiplier), kept between 0 and 100. */
public class LinearFormula implements TransmutationFormula {
    private final double base;
    private final double multiplier;

    public LinearFormula(double base, double multiplier) {
        this.base = base;
        this.multiplier = multiplier;
    }

    @Override
    public double apply(double rawPercent) {
        return Math.max(0, Math.min(100, base + rawPercent * multiplier));
    }

    @Override
    public boolean transmutes() { return true; }

    @Override
    public String describe() {
        return trim(base) + " + (raw % × " + trim(multiplier) + ")";
    }

    private static String trim(double v) {
        double r = Math.round(v * 10000.0) / 10000.0;
        return r == Math.floor(r) ? String.valueOf((long) r) : String.valueOf(r);
    }
}
