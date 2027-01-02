package com.povrax.aicompanion.combat;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatMobTacticsPolicyTest {
    @Test
    public void creeperBackstepAndRetreatSignalsAreBounded() {
        assertTrue(CombatMobTacticsPolicy.creeperInReach(2.85));
        assertFalse(CombatMobTacticsPolicy.creeperInReach(2.8501));
        assertEquals(-1.2, CombatMobTacticsPolicy.creeperBackstep(2.0), 0.000001);
        assertEquals(0.0, CombatMobTacticsPolicy.creeperBackstep(3.0), 0.000001);
        assertTrue(CombatMobTacticsPolicy.creeperRetreat(1, 0.89F));
        assertFalse(CombatMobTacticsPolicy.creeperRetreat(0, 0.5F));
        assertFalse(CombatMobTacticsPolicy.creeperRetreat(1, 0.90F));
        assertEquals(4.5, CombatMobTacticsPolicy.CREEPER_RETREAT, 0.0);
    }

    @Test
    public void rangedAndEndermanSignalsUseRequestedThresholds() {
        assertFalse(CombatMobTacticsPolicy.bowPreRaise(13));
        assertTrue(CombatMobTacticsPolicy.bowPreRaise(14));
        assertTrue(CombatMobTacticsPolicy.bowSprintCrit(true, 0.5F, 0.90F, true));
        assertFalse(CombatMobTacticsPolicy.bowSprintCrit(false, 0.5F, 0.90F, true));
        assertEquals(64.35, CombatMobTacticsPolicy.endermanAimY(64.0), 0.000001);
        assertTrue(Double.isNaN(CombatMobTacticsPolicy.endermanAimY(Double.NaN)));
        assertTrue(CombatMobTacticsPolicy.preferHeadroomCover(2));
        assertFalse(CombatMobTacticsPolicy.preferHeadroomCover(3));
    }

    @Test
    public void entitySignalGuardsRejectMissingContext() {
        assertFalse(CombatMobTacticsPolicy.chargingMob(null, null));
        assertFalse(CombatMobTacticsPolicy.preRaiseSignal(null, null));
    }

    @Test
    public void heavyWitchAndFunnelRulesRemainExplicit() {
        assertTrue(CombatMobTacticsPolicy.heavyStrike(2.9, true));
        assertFalse(CombatMobTacticsPolicy.heavyStrike(2.9, false));
        assertTrue(CombatMobTacticsPolicy.heavyKite(4.2, false));
        assertFalse(CombatMobTacticsPolicy.heavyKite(4.2, true));
        assertTrue(CombatMobTacticsPolicy.shieldChargingMob(true));
        assertTrue(CombatMobTacticsPolicy.witchDrinkingRush(true));
        assertFalse(CombatMobTacticsPolicy.sweepingEdgeFunnel(3));
        assertTrue(CombatMobTacticsPolicy.sweepingEdgeFunnel(4));
        assertTrue(CombatMobTacticsPolicy.oneBlockFunnel(1.0));
        assertFalse(CombatMobTacticsPolicy.oneBlockFunnel(1.1));
    }
}
