package com.povrax.aicompanion.combat;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatTargetPolicyTest {
    @Test
    public void lowestCurrentHealthHasPriorityBeforeDistance() {
        assertTrue(CombatModule.playerPriority(4.0F, 10.0, 6.0F, 1.0));
        assertFalse(CombatModule.playerPriority(6.0F, 1.0, 4.0F, 10.0));
        assertTrue(CombatModule.playerPriority(4.0F, 1.0, 4.0F, 2.0));
        assertFalse(CombatModule.playerPriority(4.0F, 2.0, 4.0F, 1.0));
        assertFalse(CombatModule.playerPriority(Float.NaN, 0.0, 4.0F, 1.0));
    }
}
