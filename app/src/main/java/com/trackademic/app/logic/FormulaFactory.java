package com.trackademic.app.logic;

/** Builds the right TransmutationFormula for the student's setting. */
public final class FormulaFactory {
    private FormulaFactory() { }

    public static boolean isCustomValid(String base, String multiplier) {
        try {
            Double.parseDouble(base.trim());
            Double.parseDouble(multiplier.trim());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static TransmutationFormula create(FormulaType type, String base, String multiplier) {
        switch (type) {
            case RAW:
                return new RawOnlyFormula();
            case CUSTOM:
                if (isCustomValid(base, multiplier)) {
                    return new LinearFormula(Double.parseDouble(base.trim()), Double.parseDouble(multiplier.trim()));
                }
                return new DefaultFormula(); // incomplete custom formula falls back to the default
            default:
                return new DefaultFormula();
        }
    }
}
