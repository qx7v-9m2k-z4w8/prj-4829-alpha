package com.povrax.aicompanion.core;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompanionStanceTest {
    @Test
    public void sitStandAndFollowFlagsAreIndependentAndStationary() {
        CompanionBlackboard board = new CompanionBlackboard();
        CompanionStance.sitState(board);
        assertTrue(board.sitting);
        assertFalse(board.standingHold);
        assertFalse(board.isFollowing());
        CompanionStance.standState(board);
        assertFalse(board.sitting);
        assertTrue(board.standingHold);
        assertFalse(board.isFollowing());
        board.busyWithCombat = true;
        CompanionStance.followState(board);
        assertFalse(board.sitting);
        assertFalse(board.standingHold);
        assertFalse(board.combatStand);
        assertFalse(board.busyWithCombat);
        assertTrue(CompanionBlackboard.followingState(true, board.sitting, board.standingHold,
                board.busyWithCombat, board.alive));
        assertFalse(CompanionBlackboard.followingState(false, board.sitting, board.standingHold,
                board.busyWithCombat, board.alive));
    }

    @Test
    public void spawnAttitudesAndOwnerProtectionUsePassiveBaseline() {
        CompanionBlackboard board = new CompanionBlackboard();
        assertTrue(board.state == CompanionBlackboard.Attitude.PASSIVE);
        assertTrue(board.playerState == CompanionBlackboard.Attitude.PASSIVE);
        assertFalse(board.friendlyFireAllowed(null, false));
    }
}
