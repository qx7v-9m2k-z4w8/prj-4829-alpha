package com.povrax.aicompanion.navigation;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Focused regressions for continuous, non-braking land route following. */
public class FollowContinuityTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void passedProjectionWorksForFinalAndDistantNodes() {
        Vec3 travel = new Vec3(1.0, 0.0, 0.0);
        assertTrue(FollowRouteState.shouldAdvancePassedNodeImmediate(0, 1, travel,
                new Vec3(-3.0, 0.0, 0.0)));
        assertTrue(FollowRouteState.shouldAdvancePassedNodeImmediate(0, 2, travel,
                new Vec3(-0.5, 2.0, 0.0)));
        assertFalse(FollowRouteState.shouldAdvancePassedNodeImmediate(0, 2, travel,
                new Vec3(3.0, 0.0, 0.0)));
        assertTrue(FollowRouteState.shouldAdvancePassedNodeImmediate(0, 2, Vec3.ZERO,
                new Vec3(-0.85, 0.0, 0.0)));
        assertFalse(FollowRouteState.shouldAdvancePassedNodeImmediate(0, 2, Vec3.ZERO,
                new Vec3(-0.8501, 0.0, 0.0)));
    }

    @Test
    public void behindSteeringIsLimitedToOnePointTwoBlocks() {
        Vec3 travel = new Vec3(1.0, 0.0, 0.0);
        assertTrue(FollowSteering.isBehindWithin(travel, new Vec3(-1.2, 0.0, 0.0), 1.2));
        assertFalse(FollowSteering.isBehindWithin(travel, new Vec3(-1.2001, 0.0, 0.0), 1.2));
        assertFalse(FollowSteering.isBehindWithin(travel, new Vec3(0.0, 0.0, 1.0), 1.2));
        assertFalse(FollowSteering.isBehindWithin(Vec3.ZERO, new Vec3(-0.5, 0.0, 0.0), 1.2));
    }

    @Test
    public void routeEndContinuesBeyondTheNearTargetMargin() {
        assertTrue(FollowRouteState.shouldContinueRouteEnd(4.51, 2.0));
        assertFalse(FollowRouteState.shouldContinueRouteEnd(4.5, 2.0));
        assertFalse(FollowRouteState.shouldContinueRouteEnd(Double.NaN, 2.0));
    }

    @Test
    public void halfSlabAndStairRisesKeepSprintWithoutAutoStepJump() {
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, 45.0, 0.5,
                true, false, false, true));
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, -45.0, 0.60,
                true, false, true, true));
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, 350.0, 0.5,
                true, false, false, true));
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, 0.0, -0.5,
                true, false, false, true));
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, 0.0, -1.0,
                true, false, false, true));
        assertFalse(FollowRouteState.shouldContinuousSprint(4.0, 0.0, -1.0,
                true, false, false, false));
        assertFalse(FollowRouteState.shouldContinuousSprint(3.5, 0.0, 0.5,
                true, false, false, true));
        assertFalse(FollowRouteState.shouldContinuousSprint(4.0, 45.01, 0.5,
                true, false, false, true));
        assertFalse(FollowRouteState.shouldContinuousSprint(4.0, 0.0, 0.6001,
                true, false, false, true));
        assertFalse(FollowRouteState.shouldContinuousSprint(4.0, 0.0, 0.5,
                true, false, true, false));
        assertTrue(FollowTraversal.isLowStep(0.60));
        assertFalse(FollowTraversal.isLowStep(0.6001));
    }

    @Test
    public void routeContinuitySurvivesFollowJumpSprintPolicy() {
        assertTrue(FollowRouteState.shouldContinueRouteEnd(4.51, 2.0));
        assertTrue(FollowRouteState.shouldContinuousSprint(4.0, 0.0, 0.5,
                true, false, false, true));
        assertTrue(FollowJumpSprintPolicy.shouldBoost(true, 4.51, 0.0, 3, 3,
                true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(false, 4.51, 0.0, 3, 3,
                true, false, false));
    }
}
