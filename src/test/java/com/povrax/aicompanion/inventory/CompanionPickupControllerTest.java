package com.povrax.aicompanion.inventory;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompanionPickupControllerTest {
    @Test
    public void committedPickupUsesDistanceGatedSprintJump() {
        assertEquals(1.0F, CompanionPickupController.throttleForDistance(0.0), 0.0F);
        assertEquals(1.0F, CompanionPickupController.throttleForDistance(4.0), 0.0F);
        assertFalse(CompanionPickupController.sprintForDistance(0.0));
        assertFalse(CompanionPickupController.sprintForDistance(3.5));
        assertTrue(CompanionPickupController.sprintForDistance(3.51));
        assertTrue(CompanionPickupController.sprintForDistance(4.01));
        assertEquals(35, CompanionPickupController.COMMITMENT_TICKS);
        assertEquals(5.0, CompanionPickupController.CHAIN_RADIUS, 0.0);
        assertEquals(14.0, CompanionPickupController.PLAYER_LEASH, 0.0);
    }

    @Test
    public void pickupRemainsIdleOnly() {
        assertTrue(CompanionPickupController.idleFlags(false, false, false, false));
        assertFalse(CompanionPickupController.idleFlags(true, false, false, false));
        assertFalse(CompanionPickupController.idleFlags(false, true, false, false));
        assertFalse(CompanionPickupController.idleFlags(false, false, true, false));
        assertFalse(CompanionPickupController.idleFlags(false, false, false, true));
    }
}
