package com.povrax.aicompanion.combat;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatEquipmentPolicyTest {
    @Test
    public void bestCandidateUsesCombatScoreAndDeterministicTieBreak() {
        List<CombatEquipmentPolicy.Candidate> candidates = List.of(
                new CombatEquipmentPolicy.Candidate(4, CombatEquipmentPolicy.Kind.AXE, 4.0, 1.0, 3.0, 1.0),
                new CombatEquipmentPolicy.Candidate(2, CombatEquipmentPolicy.Kind.AXE, 6.0, 1.0, 3.0, 1.0),
                new CombatEquipmentPolicy.Candidate(7, CombatEquipmentPolicy.Kind.SWORD, 8.0, 1.6, 3.0, 1.0),
                new CombatEquipmentPolicy.Candidate(3, CombatEquipmentPolicy.Kind.AXE, 6.0, 1.0, 3.0, 1.0));
        assertEquals(2, CombatEquipmentPolicy.best(candidates, CombatEquipmentPolicy.Kind.AXE));
        assertEquals(7, CombatEquipmentPolicy.best(candidates, CombatEquipmentPolicy.Kind.SWORD));
        assertEquals(-1, CombatEquipmentPolicy.best(candidates, CombatEquipmentPolicy.Kind.MACE));
        assertEquals(-1, CombatEquipmentPolicy.best(null, CombatEquipmentPolicy.Kind.AXE));
    }

    @Test
    public void axeWindowMaceImpactAndRestoreTimingAreExplicit() {
        assertTrue(CombatEquipmentPolicy.shouldUseAxe(true, 0));
        assertTrue(CombatEquipmentPolicy.shouldUseAxe(true, 99));
        assertFalse(CombatEquipmentPolicy.shouldUseAxe(true, 100));
        assertFalse(CombatEquipmentPolicy.shouldUseAxe(false, 0));
        assertTrue(CombatEquipmentPolicy.shouldRestoreSword(100));
        assertFalse(CombatEquipmentPolicy.shouldUseMace(3.0F, false));
        assertTrue(CombatEquipmentPolicy.shouldUseMace(2.5001F, true));
        assertFalse(CombatEquipmentPolicy.shouldUseMace(2.5F, true));
        assertTrue(CombatEquipmentPolicy.shouldRestoreAfterMace(true));
        assertFalse(CombatEquipmentPolicy.shouldRestoreAfterMace(false));
        assertTrue(CombatEquipmentPolicy.canSwap(false));
        assertFalse(CombatEquipmentPolicy.canSwap(true));
    }
}
