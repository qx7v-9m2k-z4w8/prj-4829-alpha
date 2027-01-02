package com.povrax.aicompanion.core;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompanionDamageControllerTest {
    @Test
    public void projectileHitAcceptsTenTickBoundaryAndRequiresSuccessfulHit() {
        assertTrue(CompanionDamageController.isRealProjectileHit(0, true));
        assertTrue(CompanionDamageController.isRealProjectileHit(10, true));
        assertFalse(CompanionDamageController.isRealProjectileHit(11, true));
        assertFalse(CompanionDamageController.isRealProjectileHit(20, true));
        assertFalse(CompanionDamageController.isRealProjectileHit(0, false));
    }

    @Test
    public void activeProjectileIFrameIsRejectedBeforeVanillaEffects() {
        assertFalse(CompanionDamageController.rejectProjectile(0));
        assertFalse(CompanionDamageController.rejectProjectile(10));
        assertTrue(CompanionDamageController.rejectProjectile(11));
        assertTrue(CompanionDamageController.rejectProjectile(20));
    }

    @Test
    public void projectileFullHitUsesTwentyTickCounter() {
        assertEquals(20, CompanionDamageController.PROJECTILE_IFRAME_TICKS);
    }

    @Test
    public void foodConsumptionBlocksTheLowLevelMeleeGate() {
        assertFalse(CompanionDamageController.attackAllowed(true));
        assertTrue(CompanionDamageController.attackAllowed(false));
    }

    @Test
    public void successfulAttackerHitCancelsShieldHold() {
        assertTrue(CompanionDamageController.shouldCancelShield(true, true));
        assertFalse(CompanionDamageController.shouldCancelShield(false, true));
        assertFalse(CompanionDamageController.shouldCancelShield(true, false));
    }

    @Test
    public void environmentalDamageSkipsKnockbackPolicy() {
        assertTrue(CompanionDamageController.isEnvironmentalDamage(true, false, false));
        assertTrue(CompanionDamageController.isEnvironmentalDamage(false, true, false));
        assertTrue(CompanionDamageController.isEnvironmentalDamage(false, false, true));
        assertFalse(CompanionDamageController.isEnvironmentalDamage(false, false, false));
    }
}
