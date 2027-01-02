package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.navigation.aquatic.AquaticMotionController;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FollowModuleTest {

    @Test
    public void sprintRequiresDistantFlatGroundedRoute() {
        assertTrue(FollowModule.shouldSprint(4.51, true, false, false, 0.0, 4.5));
        assertFalse(FollowModule.shouldSprint(4.5, true, false, false, 0.0, 4.5));
        assertFalse(FollowModule.shouldSprint(5.0, false, false, false, 0.0, 4.5));
        assertFalse(FollowModule.shouldSprint(5.0, true, true, false, 0.0, 4.5));
        assertFalse(FollowModule.shouldSprint(5.0, true, false, true, 0.0, 4.5));
        assertFalse(FollowModule.shouldSprint(5.0, true, false, false, 0.11, 4.5));
        assertFalse(FollowModule.shouldSprint(5.0, true, false, false, -0.11, 4.5));
    }

    @Test
    public void closeRisingNodesForceJumpOnlyAboveAutoStepHeight() {
        assertTrue(FollowModule.shouldForceRisingStep(true, 64.0, 64.0, 2.0));
        assertFalse(FollowModule.shouldForceRisingStep(false, 64.0, 64.60, 1.35));
        assertTrue(FollowModule.shouldForceRisingStep(false, 64.0, 64.61, 1.35));
        assertFalse(FollowModule.shouldForceRisingStep(false, 64.0, 64.11, 1.36));
        assertFalse(FollowModule.shouldForceRisingStep(false, 64.0, 64.1, 0.5));
        assertFalse(FollowModule.shouldForceRisingStep(false, 64.0, 63.0, 0.5));
    }

    @Test
    public void downhillSuppressesEveryJumpRequest() {
        assertFalse(FollowModule.allowJump(true, true));
        assertFalse(FollowModule.allowJump(true, false));
        assertFalse(FollowModule.allowJump(true, FollowModule.shouldForceRisingStep(true, 64.0, 65.0, 0.5)));
        assertTrue(FollowModule.allowJump(false, true));
        assertFalse(FollowModule.allowJump(false, false));
    }

    @Test
    public void downhillHeadYawSmoothlyFollowsBodyInsteadOfEyeTarget() {
        float aligned = FollowRotation.downhillHeadYaw(0.0F, 90.0F);
        assertTrue(aligned > 0.0F && aligned < 90.0F);
        assertEquals(90.0F, FollowRotation.downhillHeadYaw(90.0F, 90.0F), 0.001F);
        assertEquals(162.0F, FollowRotation.downhillHeadYaw(180.0F, 0.0F), 0.001F);
        float head = 0.0F;
        for (int tick = 0; tick < 8; tick++) head = FollowRotation.downhillHeadYaw(head, 90.0F);
        assertEquals(90.0F, head, 0.001F);
    }

    @Test
    public void knockbackOnlyResetsSwimmingOnLand() {
        assertTrue(FollowModule.shouldResetSwimmingOnKnockback(false));
        assertFalse(FollowModule.shouldResetSwimmingOnKnockback(true));
    }

    @Test
    public void shoreWaterKeepsWaterRouteWithoutRequiringShoreExitLatch() {
        assertTrue(FollowModule.shouldUseWaterRoute(false, () -> true));
        assertFalse(FollowModule.shouldUseWaterRoute(false, () -> false));
        assertTrue(FollowModule.shouldUseWaterRoute(true, () -> false));
        boolean[] queried = {false};
        assertTrue(FollowModule.shouldUseWaterRoute(false, () -> {
            queried[0] = true;
            return true;
        }));
        assertTrue(queried[0]);
        boolean[] skipped = {false};
        assertTrue(FollowModule.shouldUseWaterRoute(true, () -> {
            skipped[0] = true;
            return false;
        }));
        assertFalse(skipped[0]);
    }

    @Test
    public void dryTargetHysteresisKeepsWaterRouteForTenTicks() {
        assertTrue(FollowModule.shouldUseWaterRoute(AquaticMotionController.targetInWaterWithHysteresis(true, false, 9), () -> false));
        assertFalse(FollowModule.shouldUseWaterRoute(AquaticMotionController.targetInWaterWithHysteresis(true, false, 10), () -> false));
        assertTrue(FollowModule.shouldUseWaterRoute(AquaticMotionController.targetInWaterWithHysteresis(true, true, 10), () -> false));
    }

    @Test
    public void followRangeUsesSharedThousandBlockLimit() {
        assertEquals(1000.0, FollowRangePolicy.MAX_RANGE, 0.0);
        assertFalse(FollowModule.beyondFollowRange(32.0));
        assertFalse(FollowModule.beyondFollowRange(1000.0));
        assertTrue(FollowModule.beyondFollowRange(1000.01));
        assertTrue(FollowModule.beyondFollowRange(Double.NaN));
    }

    @Test
    public void routeRecoveryConstantsRemainBounded() {
        assertTrue(FollowModule.STUCK_THRESHOLD_TICKS == 20);
        assertTrue(FollowModule.RECOVERY_DURATION_TICKS == 20);
    }

    @Test
    public void closeRangeHoldUsesConfiguredDistanceAndHysteresis() {
        assertTrue(FollowProximityController.nextHold(false, 3.0, 0.35, 3.0));
        assertFalse(FollowProximityController.nextHold(false, 3.01, 0.0, 3.0));
        assertFalse(FollowProximityController.nextHold(false, 3.0, 0.3501, 3.0));
        assertTrue(FollowProximityController.nextHold(true, 3.7, 0.0, 3.0));
        assertFalse(FollowProximityController.nextHold(true, 3.71, 0.0, 3.0));
        assertTrue(FollowProximityController.nextHold(false, 1.2, 0.0, 0.5));
        assertFalse(FollowProximityController.nextHold(false, 1.21, 0.0, 0.5));
        assertTrue(FollowRotation.CLOSE_RANGE_YAW_STEP == 18.0F);
    }

    @Test
    public void proximityHoldIsSuppressedUntilGroundedOutsideTerrainJump() {
        boolean[] queried = {false};
        assertFalse(FollowModule.shouldHoldProximity(false, false, () -> {
            queried[0] = true; return true;
        }));
        assertFalse(queried[0]);
        assertFalse(FollowModule.shouldHoldProximity(true, true, () -> {
            queried[0] = true; return true;
        }));
        assertFalse(queried[0]);
        assertTrue(FollowModule.shouldHoldProximity(true, false, () -> true));
        assertFalse(FollowModule.shouldHoldProximity(true, false, () -> false));
    }

    @Test
    public void stallTrackingRequiresFollowingAndNoProximityHold() {
        assertTrue(FollowModule.shouldTrackStall(true, false));
        assertFalse(FollowModule.shouldTrackStall(true, true));
        assertFalse(FollowModule.shouldTrackStall(false, false));
        assertFalse(FollowModule.shouldTrackStall(false, true));
    }

    @Test
    public void softPitchLooksUpAndDownWithBoundedSteps() {
        assertEquals(-18.0F, FollowRotation.softPitch(0.0F, 2.0, 1.0), 0.001F);
        assertEquals(18.0F, FollowRotation.softPitch(0.0F, -2.0, 1.0), 0.001F);
        assertEquals(-45.0F, FollowRotation.softPitch(-40.0F, 10.0, 0.0), 0.001F);
        assertEquals(45.0F, FollowRotation.softPitch(40.0F, -10.0, 0.0), 0.001F);
        assertTrue(FollowRotation.CLOSE_RANGE_PITCH_STEP == 18.0F);
    }

    @Test
    public void underwaterNodeFacingUsesDirectNodeYawAndPitch() {
        assertEquals(-90.0F, FollowRotation.nodeYaw(1.0, 0.0, 37.0F), 0.001F);
        assertEquals(37.0F, FollowRotation.nodeYaw(0.0, 0.0, 37.0F), 0.001F);
        assertEquals(-45.0F, FollowRotation.nodePitch(1.0, 1.0), 0.001F);
        assertEquals(-90.0F, FollowRotation.nodePitch(1.0, 0.0), 0.001F);
        assertEquals(90.0F, FollowRotation.nodePitch(-1.0, 0.0), 0.001F);
    }

    @Test
    public void targetLookUsesEyeDeltaForSurfaceAndMagmaTracking() {
        Vec3 look = FollowRotation.targetLook(new Vec3(0.0, 64.0, 0.0), new Vec3(2.0, 66.0, 0.0));
        assertEquals(2.0, look.x, 0.000001);
        assertEquals(2.0, look.y, 0.000001);
        assertEquals(-18.0F, FollowRotation.softPitch(0.0F, look.y, look.horizontalDistance()), 0.001F);
    }

    @Test
    public void normalHeadPitchKeepsSoftStepAndNinetyDegreeLimit() {
        assertEquals(-18.0F, FollowRotation.headPitch(0.0F, 2.0, 1.0), 0.001F);
        assertEquals(-90.0F, FollowRotation.headPitch(-80.0F, 10.0, 0.0), 0.001F);
        assertEquals(90.0F, FollowRotation.headPitch(80.0F, -10.0, 0.0), 0.001F);
    }

    @Test
    public void headTurnIsSoftAndLimitedToFiftyFiveDegreesFromBody() {
        assertEquals(18.0F, FollowRotation.headYaw(0.0F, 0.0F, 90.0F, 18.0F), 0.001F);
        assertEquals(55.0F, FollowRotation.headYaw(0.0F, 0.0F, 180.0F, 100.0F), 0.001F);
        assertEquals(-55.0F, FollowRotation.headYaw(0.0F, 0.0F, -180.0F, 100.0F), 0.001F);
        assertEquals(135.0F, FollowRotation.headYaw(100.0F, 80.0F, 180.0F, 100.0F), 0.001F);
        assertTrue(FollowRotation.HEAD_YAW_LIMIT == 55.0F);
    }

    @Test
    public void lookAheadUsesFarthestCleanNodeWithinThreeNodes() {
        List<BlockPos> route = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(2, 64, 0), new BlockPos(3, 64, 0), new BlockPos(4, 64, 0),
                new BlockPos(5, 64, 0));
        BlockPos selected = FollowSteering.selectTarget(route, 1, 64.0, target -> true);
        assertEquals(route.get(4), selected);
    }

    @Test
    public void lookAheadSelectsFarthestClearSamePlaneNode() {
        List<BlockPos> route = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(2, 64, 0), new BlockPos(3, 64, 0));
        BlockPos selected = FollowSteering.selectTarget(route, 0, 64.0,
                target -> !target.equals(route.get(2).getBottomCenter()));
        assertEquals(route.get(3), selected);

        List<BlockPos> rising = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 65, 0),
                new BlockPos(2, 64, 0));
        assertEquals(rising.get(2), FollowSteering.selectTarget(rising, 0, 64.0, target -> true));
    }

    @Test
    public void ladderEntryRequiresAnEmptyRouteAndRisingGoal() {
        assertTrue(FollowModule.shouldStartLadderEntry(true, 64.51, 64.0));
        assertFalse(FollowModule.shouldStartLadderEntry(true, 64.5, 64.0));
        assertFalse(FollowModule.shouldStartLadderEntry(false, 65.0, 64.0));
        assertFalse(FollowModule.shouldStartLadderEntry(true, Double.NaN, 64.0));
        assertFalse(FollowModule.shouldStartLadderEntry(true, 65.0, Double.NaN));
    }

    @Test
    public void ladderTopExitRequiresMissingHeadWalkableExitAndNearTop() {
        assertTrue(FollowModule.shouldExitLadderTop(false, true, 68.7));
        assertTrue(FollowModule.shouldExitLadderTop(false, true, 68.0));
        assertFalse(FollowModule.shouldExitLadderTop(true, true, 68.7));
        assertFalse(FollowModule.shouldExitLadderTop(false, false, 68.7));
        assertFalse(FollowModule.shouldExitLadderTop(false, true, 67.9));
        assertFalse(FollowModule.shouldExitLadderTop(false, true, Double.NaN));
    }

    @Test
    public void sharpTurnUsesWrappedAngleAndDampsOnlyHorizontalVelocity() {
        assertFalse(FollowSteering.isSharpTurn(25.0, 0.0));
        assertFalse(FollowSteering.isSharpTurn(25.01, 0.0));
        assertFalse(FollowSteering.isSharpTurn(45.0, 0.0));
        assertTrue(FollowSteering.isSharpTurn(45.01, 0.0));
        assertFalse(FollowSteering.isSharpTurn(179.0, -179.0));
        assertTrue(FollowSteering.isSharpTurn(90.0, 0.0));
        Vec3 damped = FollowSteering.dampHorizontal(new Vec3(2.0, 3.0, -4.0));
        assertEquals(1.3, damped.x, 0.000001);
        assertEquals(3.0, damped.y, 0.000001);
        assertEquals(-2.6, damped.z, 0.000001);
    }

    @Test
    public void followJumpSprintPolicyIsOptOutOnly() {
        assertTrue(FollowJumpSprintPolicy.shouldBoost(true, 4.51, 14.99, 3, 3,
                true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(false, 4.51, 0.0, 3, 3,
                true, false, false));
        assertFalse(FollowJumpSprintPolicy.shouldBoost(true, 4.51, 15.0, 3, 3,
                true, false, false));
    }
}
