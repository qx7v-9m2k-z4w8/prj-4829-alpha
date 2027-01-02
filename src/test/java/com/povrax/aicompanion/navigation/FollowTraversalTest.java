package com.povrax.aicompanion.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FollowTraversalTest {
    @Test
    public void waterExitAcceptsOnlyHalfStepHeight() {
        assertEquals(0.65, FollowTraversal.WATER_EXIT_MAX_HEIGHT, 0.0);
    }

    @Test
    public void waterlinePitchIsLevelOnlyInsideTheDepthBand() {
        assertEquals(0.0F, FollowTraversal.waterPitch(35.0F, 0.10), 0.0F);
        assertEquals(0.0F, FollowTraversal.waterPitch(35.0F,
                FollowTraversal.WATERLINE_DEPTH), 0.0F);
        assertEquals(35.0F, FollowTraversal.waterPitch(35.0F, 0.20), 0.0F);
        assertEquals(35.0F, FollowTraversal.waterPitch(35.0F, 0.0), 0.0F);
    }

    @Test
    public void waterTurnUsesHorizontalSpeedTimesFiveBlocks() {
        Vec3 direction = FollowTraversal.waterTurnDirection(new Vec3(0.0, 0.0, 0.0),
                new Vec3(2.0, 0.0, 0.0), new Vec3(0.0, 0.0, 20.0));
        assertEquals(-10.0, direction.x, 0.000001);
        assertEquals(20.0, direction.z, 0.000001);
        Vec3 stopped = FollowTraversal.waterTurnDirection(new Vec3(0.0, 0.0, 0.0),
                Vec3.ZERO, new Vec3(0.0, 0.0, 20.0));
        assertEquals(0.0, stopped.x, 0.0);
        assertEquals(20.0, stopped.z, 0.0);
    }

    @Test
    public void waterTurnGoesDirectNearShoreOrOnWaterExit() {
        Vec3 self = Vec3.ZERO;
        Vec3 velocity = new Vec3(2.0, 0.0, 0.0);
        Vec3 nearShore = new Vec3(4.0, 0.0, 0.0);
        Vec3 direct = FollowTraversal.waterTurnDirection(self, velocity, nearShore);
        assertEquals(4.0, direct.x, 0.000001);
        assertEquals(0.0, direct.z, 0.000001);

        Vec3 farTarget = new Vec3(0.0, 0.0, 20.0);
        Vec3 exit = FollowTraversal.waterTurnDirection(self, velocity, farTarget, true);
        assertEquals(0.0, exit.x, 0.000001);
        assertEquals(20.0, exit.z, 0.000001);
    }

    @Test
    public void stairAndSlabJumpOnlyAboveAutoStepHeight() {
        assertTrue(FollowTraversal.stairJumpAllowed(false, 64.0, 64.0));
        assertFalse(FollowTraversal.stairJumpAllowed(true, 64.0, 64.60));
        assertTrue(FollowTraversal.stairJumpAllowed(true, 64.0, 64.61));
        assertFalse(FollowTraversal.stairJumpAllowed(true, 64.0, 64.10));
        assertFalse(FollowTraversal.stairJumpAllowed(true, 64.0, 63.0));
    }

    @Test
    public void glidingRequiresDistanceOpenSkyAndUsableElytra() {
        assertTrue(FollowTraversal.shouldGlide(8.01, true, true));
        assertFalse(FollowTraversal.shouldGlide(8.0, true, true));
        assertFalse(FollowTraversal.shouldGlide(9.0, false, true));
        assertFalse(FollowTraversal.shouldGlide(9.0, true, false));
    }

    @Test
    public void nearPlayerSuppressesFlatJumpButKeepsRealStepJump() {
        assertTrue(FollowTraversal.isNearTarget(4.3, 1.8));
        assertFalse(FollowTraversal.isNearTarget(4.3001, 1.8));
        assertTrue(FollowTraversal.isNearTarget(Double.NaN, 1.8));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.0, 1.0, 4.0, 1.8, true, false));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.2, 1.0, 4.0, 1.8, true, false));
        assertTrue(FollowTraversal.shouldJump(64.0, 64.61, 1.0, 4.0, 1.8, true, false));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.0, 1.0, 4.0, 1.8, true, true));
        assertTrue(FollowTraversal.shouldJump(64.0, 64.61, 1.0, 4.0, 1.8, true, true));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.0, 2.0, 5.0, 1.8, true, false));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.0, 2.0, 5.0, 1.8, false, true));
        assertTrue(FollowTraversal.shouldJump(64.0, 64.61, 2.0, 5.0, 1.8, false, true));
        assertFalse(FollowTraversal.shouldJump(64.0, 64.0, 2.0, 5.0, 1.8, false, false));
        assertTrue(FollowModule.shouldSprint(4.31, true, false, false, 0.0, 4.3));
        assertFalse(FollowModule.shouldSprint(4.3, true, false, false, 0.0, 4.3));
    }

    @Test
    public void preJumpChecksOnlyTheNextLookaheadNodeWithin135Blocks() {
        assertEquals(1.35, FollowTraversal.PRE_JUMP_LOOKAHEAD_DISTANCE, 0.0);
        Vec3 self = new Vec3(0.5, 64.0, 0.5);
        List<BlockPos> rising = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 65, 0));
        assertTrue(FollowTraversal.shouldPreJump(rising, 0, self, 64.0));
        assertFalse(FollowTraversal.shouldPreJump(rising, 1, self, 64.0));
        assertFalse(FollowTraversal.shouldPreJump(rising, -1, self, 64.0));

        List<BlockPos> flat = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0));
        assertFalse(FollowTraversal.shouldPreJump(flat, 0, self, 64.0));
        List<BlockPos> distant = List.of(new BlockPos(0, 64, 0), new BlockPos(3, 65, 0));
        assertFalse(FollowTraversal.shouldPreJump(distant, 0, self, 64.0));
        List<BlockPos> laterRise = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(1, 65, 0));
        assertFalse(FollowTraversal.shouldPreJump(laterRise, 0, self, 64.0));
        assertFalse(FollowTraversal.shouldPreJump(rising, 0, self, 64.95));
    }

    @Test
    public void preContactLookAheadPrefersSteeringAndFallsBackToVelocity() {
        Vec3 origin = new Vec3(0.5, 64.0, 0.5);
        Vec3 steering = FollowTraversal.preContactLookAhead(origin, new Vec3(0.0, 0.0, 2.0),
                new Vec3(2.0, 0.0, 0.0));
        assertEquals(0.5, steering.x, 0.000001);
        assertEquals(1.35, steering.z, 0.000001);
        Vec3 fallback = FollowTraversal.preContactLookAhead(origin, Vec3.ZERO, new Vec3(2.0, 0.0, 0.0));
        assertEquals(1.35, fallback.x, 0.000001);
        assertEquals(0.5, fallback.z, 0.000001);
        Vec3 diagonal = FollowTraversal.preContactLookAhead(origin, new Vec3(3.0, 0.0, 4.0));
        assertEquals(1.01, diagonal.x, 0.000001);
        assertEquals(1.18, diagonal.z, 0.000001);
        assertNull(FollowTraversal.preContactLookAhead(origin, Vec3.ZERO));
        assertNull(FollowTraversal.preContactLookAhead(origin, new Vec3(Double.NaN, 0.0, 0.0)));
    }

    @Test
    public void preContactStepUsesInclusivePointFiveFiveToOnePointZeroFiveBand() {
        assertTrue(FollowTraversal.isPreContactStepHeight(64.0, 64.55));
        assertTrue(FollowTraversal.isPreContactStepHeight(64.0, 65.0));
        assertTrue(FollowTraversal.isPreContactStepHeight(64.0, 65.05));
        assertFalse(FollowTraversal.isPreContactStepHeight(64.0, 64.54));
        assertFalse(FollowTraversal.isPreContactStepHeight(64.0, 65.06));
        assertFalse(FollowTraversal.isPreContactStepHeight(64.0, 64.1));
        assertTrue(FollowTraversal.onBlockEdge(new Vec3(1.0, 64.0, 0.5)));
        assertFalse(FollowTraversal.onBlockEdge(new Vec3(0.5, 64.0, 0.5)));
        assertEquals(0.85, FollowTraversal.PRE_CONTACT_LOOK_AHEAD, 0.0);
        assertEquals(0.55, FollowTraversal.PRE_CONTACT_MIN_STEP_HEIGHT, 0.0);
        assertEquals(1.05, FollowTraversal.PRE_CONTACT_STEP_HEIGHT, 0.0);
    }

    @Test
    public void collisionStepHeightIsBounded() {
        assertTrue(FollowTraversal.isJumpableStepHeight(64.0, 65.0));
        assertTrue(FollowTraversal.isJumpableStepHeight(64.0, 65.25));
        assertFalse(FollowTraversal.isJumpableStepHeight(64.0, 64.1));
        assertFalse(FollowTraversal.isJumpableStepHeight(64.0, 65.26));
    }
}
