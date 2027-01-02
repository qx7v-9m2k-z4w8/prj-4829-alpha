package com.povrax.aicompanion.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FollowPursuitTest {
    @Test
    public void lookaheadUsesDistanceInsteadOfNodeCount() {
        List<BlockPos> route = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(2, 64, 0), new BlockPos(10, 64, 0));
        assertEquals(route.get(2), FollowSteering.selectTarget(route, 0, 64.0, target -> true));
        assertTrue(FollowSteering.LOOK_AHEAD_DISTANCE >= 2.5 && FollowSteering.LOOK_AHEAD_DISTANCE <= 3.0);

        List<BlockPos> spaced = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(2, 64, 0), new BlockPos(3, 64, 0), new BlockPos(4, 64, 0));
        assertEquals(spaced.get(3), FollowSteering.selectTarget(spaced, 0, 64.0, target -> true));
    }

    @Test
    public void lookaheadRetainsSamePlaneAndClearLineGuards() {
        List<BlockPos> route = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 65, 0),
                new BlockPos(2, 64, 0), new BlockPos(3, 64, 0));
        assertEquals(route.get(3), FollowSteering.selectTarget(route, 0, 64.0,
                target -> !target.equals(route.get(2).getBottomCenter())));
    }

    @Test
    public void progressPlaneIncludesZeroAndRejectsPositiveDot() {
        assertTrue(FollowRouteState.shouldAdvancePassedNode(0, 2,
                new Vec3(-1.0, 0.0, 0.0), new Vec3(0.0, 1.0, 0.0)));
        assertTrue(FollowRouteState.shouldAdvancePassedNode(0, 2,
                new Vec3(-1.0, 0.0, 0.0), new Vec3(1.0, 0.0, 0.0)));
        assertFalse(FollowRouteState.shouldAdvancePassedNode(0, 2,
                new Vec3(1.0, 0.0, 0.0), new Vec3(1.0, 0.0, 0.0)));
        assertTrue(FollowRouteState.shouldAdvancePassedDownhillNode(0, 2,
                new Vec3(-1.0, 4.0, 0.0), new Vec3(0.0, -4.0, 1.0)));
        assertFalse(FollowRouteState.shouldAdvancePassedDownhillNode(0, 2,
                new Vec3(1.0, 4.0, 0.0), new Vec3(1.0, -4.0, 0.0)));
    }

    @Test
    public void sharpTurnsUseFortyFiveDegreesAndCosineThrottle() {
        assertFalse(FollowSteering.isSharpTurn(45.0, 0.0));
        assertTrue(FollowSteering.isSharpTurn(45.01, 0.0));
        assertFalse(FollowSteering.isSharpTurn(179.0, -179.0));
        assertTrue(FollowSteering.isSharpTurn(90.0, 0.0));
        assertEquals(0.5, FollowSteering.cosineThrottle(60.0), 0.000001);
        assertEquals(0.0, FollowSteering.cosineThrottle(90.0), 0.000001);
        assertEquals(1.0F, FollowSteering.forwardThrottle(45.0, 0.0), 0.0F);
        assertEquals(0.5F, FollowSteering.forwardThrottle(60.0, 0.0), 0.000001F);
        assertEquals(1.0F, FollowSteering.forwardThrottle(179.0, -179.0), 0.0F);
    }
}
