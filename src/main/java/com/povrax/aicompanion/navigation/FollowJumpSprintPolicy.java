package com.povrax.aicompanion.navigation;

/** Pure, Follow-only open-corridor sprint-jump policy. */
final class FollowJumpSprintPolicy {
    static final double MIN_TARGET_DISTANCE = 4.5;
    static final double MAX_YAW_ERROR = 15.0;
    static final int MIN_FLAT_BLOCKS = 3;
    static final int MIN_HEADROOM_BLOCKS = 3;

    private FollowJumpSprintPolicy() {
    }

    static boolean shouldBoost(boolean enabled, double targetDistance, double yawError,
                               int flatBlocksAhead, int headroomBlocks, boolean grounded,
                               boolean inWater, boolean horizontalCollision) {
        return enabled && grounded && !inWater && !horizontalCollision
                && Double.isFinite(targetDistance) && targetDistance > MIN_TARGET_DISTANCE
                && Double.isFinite(yawError) && Math.abs(yawError) < MAX_YAW_ERROR
                && flatBlocksAhead >= MIN_FLAT_BLOCKS && headroomBlocks >= MIN_HEADROOM_BLOCKS;
    }
}
