package com.trackademic.app.logic;

public enum FormulaType {
    DEFAULT, CUSTOM, RAW;

    public static FormulaType fromName(String name) {
        for (FormulaType t : values()) {
            if (t.name().equals(name)) return t;
        }
        return DEFAULT;
    }
}
