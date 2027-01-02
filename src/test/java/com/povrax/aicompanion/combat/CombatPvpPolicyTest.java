package com.povrax.aicompanion.combat;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatPvpPolicyTest {
    @Test
    public void openingAndFollowUpWindowsAreInclusive() {
        assertTrue(CombatPvpPolicy.opening(3.1, true));
        assertFalse(CombatPvpPolicy.opening(3.1001, true));
        assertFalse(CombatPvpPolicy.opening(3.1, false));
        assertTrue(CombatPvpPolicy.followUp(3.0, false, false));
        assertTrue(CombatPvpPolicy.followUp(5.2, false, false));
        assertFalse(CombatPvpPolicy.followUp(2.99, false, false));
        assertFalse(CombatPvpPolicy.followUp(5.21, false, false));
        assertTrue(CombatPvpPolicy.followUp(1.0, true, false));
        assertTrue(CombatPvpPolicy.followUp(1.0, false, true));
    }

    @Test
    public void criticalFallAndHurtPulseUseExactBoundaries() {
        assertTrue(CombatPvpPolicy.fallingCrit(0.0801F, 0.90F, true));
        assertFalse(CombatPvpPolicy.fallingCrit(0.08F, 1.0F, true));
        assertFalse(CombatPvpPolicy.fallingCrit(1.0F, 0.89F, true));
        assertFalse(CombatPvpPolicy.fallingCrit(1.0F, 1.0F, false));
        assertTrue(CombatPvpPolicy.hurtJumpPulse(10, true));
        assertFalse(CombatPvpPolicy.hurtJumpPulse(10, false));
        assertFalse(CombatPvpPolicy.hurtJumpPulse(9, true));
    }

    @Test
    public void strafeAlternatesTwelveThroughSixteenTickSegments() {
        assertEquals(12, CombatPvpPolicy.strafeDuration(0));
        assertEquals(16, CombatPvpPolicy.strafeDuration(4));
        assertEquals(12, CombatPvpPolicy.strafeDuration(5));
        CombatPvpPolicy.Strafe strafe = new CombatPvpPolicy.Strafe();
        for (int tick = 0; tick < 12; tick++) assertEquals(0.85F, strafe.tick(), 0.0001F);
        for (int tick = 0; tick < 13; tick++) assertEquals(-0.85F, strafe.tick(), 0.0001F);
        for (int tick = 0; tick < 14; tick++) assertEquals(0.85F, strafe.tick(), 0.0001F);
        strafe.reset();
        assertEquals(0.85F, strafe.tick(), 0.0001F);
    }

    @Test
    public void equipmentWindowsCoverFiveSecondsAndMaceThreshold() {
        assertTrue(CombatPvpPolicy.shieldBreakWindow(0));
        assertTrue(CombatPvpPolicy.shieldBreakWindow(99));
        assertFalse(CombatPvpPolicy.shieldBreakWindow(100));
        assertTrue(CombatPvpPolicy.restoreWeapon(100));
        assertFalse(CombatPvpPolicy.maceSwap(2.5F));
        assertTrue(CombatPvpPolicy.maceSwap(2.5001F));
        assertTrue(CombatPvpPolicy.reverseComboBait(0, 2));
        assertTrue(CombatPvpPolicy.reverseComboBait(2, 3));
        assertFalse(CombatPvpPolicy.reverseComboBait(3, 3));
        assertFalse(CombatPvpPolicy.reverseComboBait(0, 4));
    }
}
