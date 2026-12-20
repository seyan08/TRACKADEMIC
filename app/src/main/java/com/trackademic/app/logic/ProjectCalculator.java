package com.trackademic.app.logic;

import java.util.List;

import com.trackademic.app.model.ScoreComponent;

/** Computes the raw grade for the Project screen from weighted components. */
public final class ProjectCalculator {
    private ProjectCalculator() { }

    /** Raw percentage over the weights entered, or null when no row is usable. */
    public static Double rawPercent(List<ScoreComponent> rows) {
        double points = 0, weights = 0;
        for (ScoreComponent r : rows) {
            if (!r.isUsable()) continue;
            points += r.getWeightedPoints();
            weights += r.getWeight();
        }
        return weights > 0 ? points / weights * 100.0 : null;
    }

    public static double weightUsed(List<ScoreComponent> rows) {
        double weights = 0;
        for (ScoreComponent r : rows) if (r.isUsable()) weights += r.getWeight();
        return weights;
    }
}
