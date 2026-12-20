package com.trackademic.app.logic;

/** One line of the honors checklist. */
public class Requirement {
    public enum Status { MET, NOT_MET, CONFIRM }

    private final String label;
    private final String detail;
    private final Status status;
    private final String toggleKey; // non-null when the student confirms it by hand

    public Requirement(String label, String detail, Status status, String toggleKey) {
        this.label = label;
        this.detail = detail;
        this.status = status;
        this.toggleKey = toggleKey;
    }

    public String getLabel() { return label; }
    public String getDetail() { return detail; }
    public Status getStatus() { return status; }
    public String getToggleKey() { return toggleKey; }
    public boolean hasToggle() { return toggleKey != null; }
}
