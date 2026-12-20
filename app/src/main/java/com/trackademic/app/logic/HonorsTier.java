package com.trackademic.app.logic;

/** A Latin honors level with its GWA limit and lowest allowed grade. */
public enum HonorsTier {
    SUMMA("Summa cum laude", "1.00 – 1.25", 1.25, 1.75),
    MAGNA("Magna cum laude", "1.26 – 1.50", 1.50, 2.00),
    CUM_LAUDE("Cum laude", "1.51 – 1.75", 1.75, 2.50);

    private final String title;
    private final String gwaRange;
    private final double maxGwa;
    private final double maxLowestGrade;

    HonorsTier(String title, String gwaRange, double maxGwa, double maxLowestGrade) {
        this.title = title;
        this.gwaRange = gwaRange;
        this.maxGwa = maxGwa;
        this.maxLowestGrade = maxLowestGrade;
    }

    public boolean qualifies(double gwa, double lowestGrade) {
        return gwa <= maxGwa && lowestGrade <= maxLowestGrade;
    }

    public String getTitle() { return title; }
    public String getGwaRange() { return gwaRange; }
    public double getMaxGwa() { return maxGwa; }
    public double getMaxLowestGrade() { return maxLowestGrade; }
}
