package com.povrax.aicompanion.navigation;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FollowJumpSprintPolicyTest {
    @Test
    public void openCorridorBoostUsesStrictDistanceAndYawBoundaries() {
        assertTrue(FollowJumpSprintPolicy.shouldBoost(true, 4.51, 14.99, 3, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 4.5, 0, 3, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 15, 3, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, -15, 3, 3, true, false, false));
    }

    @Test
    public void boostRequiresCorridorHeadroomAndSafeGroundedState() {
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 0, 2, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 0, 3, 2, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 0, 3, 3, false, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 0, 3, 3, true, true, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, 0, 3, 3, true, false, true));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(false, 5, 0, 3, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, Double.NaN, 0, 3, 3, true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 5, Double.NaN, 3, 3, true, false, false));
    }
}
