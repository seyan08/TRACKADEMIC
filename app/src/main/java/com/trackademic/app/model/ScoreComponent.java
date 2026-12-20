package com.trackademic.app.model;

/** One row of the Project screen: quizzes, midterm, final exam and so on. */
public class ScoreComponent {
    public String name;
    public String score;
    public String total;
    public String weight;

    public ScoreComponent(String name, String score, String total, String weight) {
        this.name = name;
        this.score = score;
        this.total = total;
        this.weight = weight;
    }

    private static Double parse(String s) {
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return null;
        }
    }

    /** A row counts only when score, total and weight are numbers and total > 0. */
    public boolean isUsable() {
        Double sc = parse(score), t = parse(total), w = parse(weight);
        return sc != null && t != null && w != null && t > 0;
    }

    public double getWeight() { return parse(weight); }

    /** Weighted points this row contributes: score / total * weight. */
    public double getWeightedPoints() {
        return parse(score) / parse(total) * parse(weight);
    }
}
