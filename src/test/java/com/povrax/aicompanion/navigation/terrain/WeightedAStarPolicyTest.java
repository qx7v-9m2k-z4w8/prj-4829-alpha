package com.povrax.aicompanion.navigation.terrain;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class WeightedAStarPolicyTest {
    @Test
    public void priorityIsGPlusOnePointThreeFiveH() {
        assertEquals(1.35, WeightedAStarPolicy.HEURISTIC_WEIGHT, 0.0);
        assertEquals(13.4, WeightedAStarPolicy.priority(8.0, 4.0), 0.000001);
        assertEquals(8.0, WeightedAStarPolicy.priority(8.0, 0.0), 0.0);
    }
}
