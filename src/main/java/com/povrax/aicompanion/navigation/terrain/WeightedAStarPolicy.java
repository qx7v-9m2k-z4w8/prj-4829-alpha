package com.povrax.aicompanion.navigation.terrain;

/** Weighted heuristic policy shared by terrain A* queue ordering and focused regressions. */
public final class WeightedAStarPolicy {
    public static final double HEURISTIC_WEIGHT = 1.35;

    private WeightedAStarPolicy() {
    }

    /** A* queue score: accumulated route cost g plus the weighted Euclidean estimate h. */
    public static double priority(double g, double h) {
        return g + HEURISTIC_WEIGHT * h;
    }
}
