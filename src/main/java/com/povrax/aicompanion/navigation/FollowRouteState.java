package com.povrax.aicompanion.navigation;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Route progression policy and bounded stuck/recovery state for the follow module. */
final class FollowRouteState {
    static final int STUCK_THRESHOLD_TICKS = 20;
    static final int RECOVERY_DURATION_TICKS = 20;
    static final int RECOVERY_STUCK_THRESHOLD_TICKS = 10;
    static final double PASSED_NODE_DISTANCE = 2.0;
    static final double PASSED_RADIUS = 0.85;
    static final double CONTINUOUS_SPRINT_DISTANCE = 3.5, CONTINUOUS_SPRINT_RISE = 0.60;
    static final double UNDERWATER_NODE_APPROACH_DISTANCE = 0.35;
    static final double UNDERWATER_PASSED_NODE_DISTANCE = 0.85;
    static final double UNDERWATER_CENTERED_APPROACH_DISTANCE = 0.28;
    static final double HEIGHT_DIFFERENCE = 0.1;
    private static final double STUCK_DISTANCE_SQR = 0.04;
    private Vec3 stuckAnchor;
    private int stuckTicks;
    private int recoveryTicks;
    private Vec3 recoveryAnchor;
    private int recoveryStuckTicks;

    boolean isRecovering() {
        return recoveryTicks > 0;
    }

    void updateStuck(Vec3 position) {
        if (stuckAnchor == null || position.distanceToSqr(stuckAnchor) >= STUCK_DISTANCE_SQR) {
            stuckAnchor = position;
            stuckTicks = 0;
            return;
        }
        if (++stuckTicks >= STUCK_THRESHOLD_TICKS) {
            recoveryTicks = RECOVERY_DURATION_TICKS;
            stuckTicks = 0;
            recoveryAnchor = position;
            recoveryStuckTicks = 0;
        }
    }

    boolean tickRecovery() {
        if (!isRecovering()) {
            return false;
        }
        if (--recoveryTicks <= 0) {
            recoveryTicks = 0;
            recoveryAnchor = null;
            recoveryStuckTicks = 0;
            return true;
        }
        return false;
    }

    /** Returns true when ten stationary recovery ticks require a route progression decision. */
    boolean updateForwardRecoveryStuck(Vec3 position) {
        if (recoveryAnchor == null || position.distanceToSqr(recoveryAnchor) >= STUCK_DISTANCE_SQR) {
            recoveryAnchor = position;
            recoveryStuckTicks = 0;
            return false;
        }
        if (++recoveryStuckTicks < RECOVERY_STUCK_THRESHOLD_TICKS) {
            return false;
        }
        recoveryAnchor = null;
        recoveryStuckTicks = 0;
        recoveryTicks = 0;
        return true;
    }

    void clearRecovery() {
        recoveryTicks = 0;
        recoveryAnchor = null;
        recoveryStuckTicks = 0;
        resetStuck();
    }

    void resetStuck() {
        stuckAnchor = null;
        stuckTicks = 0;
    }

    void reset() {
        clearRecovery();
    }

    static boolean shouldAdvanceNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext,
                                     double previousDistance, double approach) {
        return shouldAdvanceNode(nodeIndex, routeSize, toCurrent, toNext, previousDistance, approach, false);
    }

    static boolean shouldAdvanceNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext,
                                     double previousDistance, double approach, boolean fullThreeDimensional) {
        double distance = fullThreeDimensional ? toCurrent.length() : nodeDistance(toCurrent);
        boolean approached = distance <= approach;
        return approached || shouldAdvancePassedNode(nodeIndex, routeSize, toCurrent, toNext,
                fullThreeDimensional ? UNDERWATER_PASSED_NODE_DISTANCE : PASSED_NODE_DISTANCE);
    }

    static boolean shouldContinuousSprint(double targetDistance, double yawError, double rise,
                                          boolean grounded, boolean inWater, boolean horizontalCollision) {
        return shouldContinuousSprint(targetDistance, yawError, rise, grounded, inWater, horizontalCollision, false);
    }

    static boolean shouldContinuousSprint(double targetDistance, double yawError, double rise,
                                          boolean grounded, boolean inWater, boolean horizontalCollision,
                                          boolean stairOrSlab) {
        return grounded && !inWater && Double.isFinite(targetDistance) && Double.isFinite(yawError)
                && Double.isFinite(rise) && targetDistance > CONTINUOUS_SPRINT_DISTANCE
                && FollowSteering.yawError(yawError, 0.0) <= FollowSteering.SHARP_TURN_DEGREES
                && rise <= CONTINUOUS_SPRINT_RISE && (stairOrSlab || rise >= -CONTINUOUS_SPRINT_RISE)
                && (!horizontalCollision || stairOrSlab);
    }

    static boolean shouldContinueRouteEnd(double targetDistance, double followDistance) { return Double.isFinite(targetDistance) && Double.isFinite(followDistance) && targetDistance > followDistance + FollowTraversal.NEAR_TARGET_MARGIN; }

    static boolean shouldHoldRisingNode(double selfY, double nextY) {
        return selfY < nextY - 0.15;
    }

    static boolean shouldAdvanceLandNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext,
                                         double previousDistance, double approach, double selfY, double nextY) {
        if (isDownhillNode(selfY, nextY)) {
            return shouldAdvanceDownhillNode(nodeIndex, routeSize, toCurrent, toNext, previousDistance, approach);
        }
        boolean passedUpper = nextY > selfY + 0.25
                && shouldAdvancePassedNode(nodeIndex, routeSize, toCurrent, toNext);
        return (passedUpper || !shouldHoldRisingNode(selfY, nextY))
                && shouldAdvanceNode(nodeIndex, routeSize, toCurrent, toNext, previousDistance, approach);
    }

    static boolean isDownhillNode(double selfY, double currentY) {
        return currentY < selfY - HEIGHT_DIFFERENCE;
    }

    static boolean shouldAdvanceDownhillNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext,
                                             double previousDistance, double approach) {
        double distance = toCurrent.horizontalDistance();
        boolean approached = distance <= approach;
        return approached || shouldAdvancePassedDownhillNode(nodeIndex, routeSize, toCurrent, toNext);
    }

    static boolean shouldAdvancePassedDownhillNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext) {
        return nodeIndex >= 0 && nodeIndex + 1 < routeSize
                && new Vec3(toCurrent.x, 0.0, toCurrent.z)
                .dot(new Vec3(toNext.x, 0.0, toNext.z)) <= 0.0;
    }

    static double nodeDistance(Vec3 toCurrent) {
        return Math.abs(toCurrent.y) > 0.1 ? toCurrent.length() : toCurrent.horizontalDistance();
    }

    /** Immediate horizontal progress test used by the land follow path, including the final node. */
    static boolean shouldAdvancePassedNodeImmediate(int nodeIndex, int routeSize, Vec3 travelDir, Vec3 toCurrent) {
        if (nodeIndex < 0 || nodeIndex >= routeSize || travelDir == null || toCurrent == null) return false;
        double distance = toCurrent.horizontalDistance();
        if (distance <= PASSED_RADIUS) return true;
        if (travelDir.horizontalDistanceSqr() < 1.0E-6) return false;
        return new Vec3(travelDir.x, 0.0, travelDir.z).dot(new Vec3(toCurrent.x, 0.0, toCurrent.z)) <= 0.0;
    }

    static boolean shouldAdvancePassedNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext) {
        return shouldAdvancePassedNode(nodeIndex, routeSize, toCurrent, toNext, PASSED_NODE_DISTANCE);
    }

    static boolean shouldAdvancePassedNode(int nodeIndex, int routeSize, Vec3 toCurrent, Vec3 toNext,
                                           double maxDistance) {
        return nodeIndex >= 0 && nodeIndex + 1 < routeSize
                && toCurrent.dot(toNext) <= 0.0 && toCurrent.length() < maxDistance;
    }

    static boolean shouldRecoverForward(boolean nearDropEdge, boolean stairOrSlab) {
        return nearDropEdge || stairOrSlab;
    }

    static boolean shouldRecoverForward(boolean nearDropEdge, boolean stairOrSlab, boolean collisionJump) {
        return collisionJump || shouldRecoverForward(nearDropEdge, stairOrSlab);
    }

    static boolean hasHeightChangeInNextTwoNodes(List<BlockPos> route, int nodeIndex, double selfY) {
        if (nodeIndex < 0) {
            return false;
        }
        for (int index = nodeIndex + 1; index <= nodeIndex + 2 && index < route.size(); index++) {
            if (Math.abs(route.get(index).getY() - selfY) > HEIGHT_DIFFERENCE) {
                return true;
            }
        }
        return false;
    }
}
