package com.trackademic.app.logic;

import java.util.List;

/** Everything the Home and Honors screens need to show about Latin honors. */
public class HonorsResult {
    private final double gwa;
    private final double lowestGrade;
    private final boolean hasData;
    private final boolean clean;
    private final HonorsTier tier; // null = no honors
    private final boolean confirmed;
    private final List<Requirement> requirements;
    private final String headline;
    private final String subline;
    private final String nextLine;
    private final String shortName;

    public HonorsResult(double gwa, double lowestGrade, boolean hasData, boolean clean, HonorsTier tier,
                        boolean confirmed, List<Requirement> requirements,
                        String headline, String subline, String nextLine, String shortName) {
        this.gwa = gwa;
        this.lowestGrade = lowestGrade;
        this.hasData = hasData;
        this.clean = clean;
        this.tier = tier;
        this.confirmed = confirmed;
        this.requirements = requirements;
        this.headline = headline;
        this.subline = subline;
        this.nextLine = nextLine;
        this.shortName = shortName;
    }

    public double getGwa() { return gwa; }
    public double getLowestGrade() { return lowestGrade; }
    public boolean hasData() { return hasData; }
    public boolean isClean() { return clean; }
    public HonorsTier getTier() { return tier; }
    public boolean isConfirmed() { return confirmed; }
    public List<Requirement> getRequirements() { return requirements; }
    public String getHeadline() { return headline; }
    public String getSubline() { return subline; }
    public String getNextLine() { return nextLine; }
    public String getShortName() { return shortName; }

    /** True when this tier is the one the student reaches right now. */
    public boolean reaches(HonorsTier t) {
        return clean && tier == t;
    }
}
