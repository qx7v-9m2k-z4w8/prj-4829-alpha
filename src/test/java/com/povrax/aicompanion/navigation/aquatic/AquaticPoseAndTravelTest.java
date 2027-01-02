package com.povrax.aicompanion.navigation.aquatic;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AquaticPoseAndTravelTest {
    @Test
    public void surfacePoseUsesSeparateHysteresisAndLock() {
        assertFalse(AquaticPoseAndTravel.nextSurfaceSwim(false, 5.5));
        assertTrue(AquaticPoseAndTravel.nextSurfaceSwim(false, 5.5001));
        assertFalse(AquaticPoseAndTravel.nextSurfaceSwim(true, 3.8));
        assertTrue(AquaticPoseAndTravel.nextSurfaceSwim(true, 3.8001));
        assertEquals(20, AquaticPoseAndTravel.nextPoseLock(0, true));
        assertEquals(19, AquaticPoseAndTravel.nextPoseLock(20, false));
        assertTrue(AquaticPoseAndTravel.nextSurfacePose(true, 100.0, 1));
    }

    @Test
    public void groundedDryLandKeepsSprintDespiteShoreAquaticState() {
        assertTrue(AquaticPoseAndTravel.allowSprint(true, true, false, true, false, false));
        assertTrue(AquaticPoseAndTravel.allowSprint(true, true, true, false, true, true));
        assertFalse(AquaticPoseAndTravel.allowSprint(true, true, false, false, true, true));
        assertFalse(AquaticPoseAndTravel.allowSprint(false, false, false, true, false, false));
    }

    @Test
    public void swimmingNeverRequestsVanillaJump() {
        assertFalse(AquaticPoseAndTravel.allowWaterJump(true, true));
        assertTrue(AquaticPoseAndTravel.allowWaterJump(false, true));
        assertFalse(AquaticPoseAndTravel.allowWaterJump(false, false));
        assertTrue(AquaticPoseAndTravel.shouldSurfaceJump(0.15));
        assertFalse(AquaticPoseAndTravel.shouldSurfaceJump(0.149));
    }

    @Test
    public void lowCeilingRetainsTunnelSwimming() {
        assertTrue(AquaticPoseAndTravel.shouldRetainTunnel(false));
        assertFalse(AquaticPoseAndTravel.shouldRetainTunnel(true));
    }

    @Test
    public void nearCapsAndUnderwaterPoseBoundariesAreExplicit() {
        assertEquals(0.05, AquaticPoseAndTravel.nearUnderwaterSpeed(0.01), 0.0);
        assertEquals(0.09, AquaticPoseAndTravel.nearUnderwaterSpeed(0.2), 0.0);
        assertTrue(AquaticPoseAndTravel.shouldCapUnderwater3D(true, 4.5, 3.0));
        assertFalse(AquaticPoseAndTravel.shouldCapUnderwater3D(true, 4.5001, 3.0));
        assertEquals(Pose.SWIMMING, AquaticPoseAndTravel.nodeGuidedUnderwaterPose());
        assertTrue(AquaticPoseAndTravel.shouldLockSurfaceSwimming(true, false, true, false));
        assertFalse(AquaticPoseAndTravel.shouldLockSurfaceSwimming(true, false, true, false, true));
    }

    @Test
    public void dryTargetAndSurfaceNudgeKeepVerticalMotionSeparate() {
        assertEquals(0.08, AquaticPoseAndTravel.dryTargetVerticalSpeed(true, 0.02), 0.0);
        assertEquals(0.02, AquaticPoseAndTravel.dryTargetVerticalSpeed(false, 0.2), 0.0);
        assertTrue(AquaticPoseAndTravel.needsSurfaceNudge(63.5, 64.0));
        assertFalse(AquaticPoseAndTravel.needsSurfaceNudge(63.7, 64.0));
    }

    @Test
    public void bobbingCapRequiresActualStandingBobState() {
        assertTrue(AquaticPoseAndTravel.shouldApplyBobbingCap(true, false, false, false, true));
        assertFalse(AquaticPoseAndTravel.shouldApplyBobbingCap(false, false, false, false, true));
        assertFalse(AquaticPoseAndTravel.shouldApplyBobbingCap(true, true, false, false, true));
        assertFalse(AquaticPoseAndTravel.shouldApplyBobbingCap(true, false, true, false, true));
        assertFalse(AquaticPoseAndTravel.shouldApplyBobbingCap(true, false, false, true, true));
        assertFalse(AquaticPoseAndTravel.shouldApplyBobbingCap(true, false, false, false, false));
    }

    @Test
    public void bobbingCapPreservesVerticalJumpAscent() {
        Vec3 capped = AquaticPoseAndTravel.capBobbing(new Vec3(1.0, 0.42, -1.0), 0.06);
        assertEquals(0.06, capped.horizontalDistance(), 0.000001);
        assertEquals(0.42, capped.y, 0.0);
    }

    @Test
    public void surfaceBobJumpIncludesSubmergedCompanionAndFluidThreshold() {
        assertTrue(AquaticPoseAndTravel.shouldSurfaceBobJump(true, 0.0));
        assertTrue(AquaticPoseAndTravel.shouldSurfaceBobJump(false, 0.15));
        assertFalse(AquaticPoseAndTravel.shouldSurfaceBobJump(false, 0.149));
        assertFalse(AquaticPoseAndTravel.shouldSurfaceBobJump(false, 0.0));
    }
}
