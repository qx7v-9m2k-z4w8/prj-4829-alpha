package com.povrax.aicompanion.core;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CompanionAttitudeTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void defaultsAndPerPlayerResolutionAreIndependent() {
        CompanionBlackboard board = new CompanionBlackboard();
        UUID owner = UUID.randomUUID(), viewer = UUID.randomUUID(), other = UUID.randomUUID();
        board.ownerUuid = owner;
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.state);
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.playerState);
        board.playerState = CompanionBlackboard.Attitude.NEUTRAL;
        board.perPlayerAttitudes.put(viewer, CompanionBlackboard.Attitude.AGGRESSIVE);
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.attitudeToward(owner));
        assertEquals(CompanionBlackboard.Attitude.AGGRESSIVE, board.attitudeToward(viewer));
        assertEquals(CompanionBlackboard.Attitude.NEUTRAL, board.attitudeToward(other));
    }

    @Test
    public void forcedViewerOverridesOwnerOnlyWhileAttackIsActive() {
        CompanionBlackboard board = new CompanionBlackboard();
        UUID owner = UUID.randomUUID();
        board.ownerUuid = owner;
        board.forcedAttackViewer = owner;
        assertEquals(CompanionBlackboard.Attitude.AGGRESSIVE, board.attitudeToward(owner));
        board.tickAttitude();
        assertNull(board.forcedAttackViewer);
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.attitudeToward(owner));
    }

    @Test
    public void allyFriendlyFireRequiresExplicitTargetOrNonAllyAttitude() {
        CompanionBlackboard board = new CompanionBlackboard();
        UUID viewer = UUID.randomUUID();
        assertFalse(board.friendlyFireAllowed(viewer, false));
        assertTrue(board.friendlyFireAllowed(viewer, true));
        board.perPlayerAttitudes.put(viewer, CompanionBlackboard.Attitude.NEUTRAL);
        assertTrue(board.friendlyFireAllowed(viewer, false));
    }

    @Test
    public void stopRestoresAllyBaseline() {
        CompanionBlackboard board = new CompanionBlackboard();
        UUID viewer = UUID.randomUUID();
        board.state = CompanionBlackboard.Attitude.AGGRESSIVE;
        board.playerState = CompanionBlackboard.Attitude.AGGRESSIVE;
        board.perPlayerAttitudes.put(viewer, CompanionBlackboard.Attitude.AGGRESSIVE);
        board.busyWithCombat = true;
        board.stopCombat();
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.state);
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.playerState);
        assertTrue(board.perPlayerAttitudes.isEmpty());
        assertEquals(CompanionBlackboard.Attitude.PASSIVE, board.attitudeToward(viewer));
    }
}
