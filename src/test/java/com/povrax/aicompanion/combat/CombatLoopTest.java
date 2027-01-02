package com.povrax.aicompanion.combat;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatLoopTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void spamHitAndCloseRangeDoNotSuppressReadyCounterAttack() {
        assertTrue(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 0.0F, true, false));
        assertTrue(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 0.5, 3.0, 35.0F, true, false));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 0.0F, true, true));
    }

    @Test
    public void reactiveSpacingUsesReachMinusPointTwoInsideFiveBlocks() {
        assertEquals(2.8, CombatMovementPlanner.reactiveSpacing(3.0), 0.000001);
        assertTrue(CombatMovementPlanner.shouldReactiveKite(2.7, 2.8, false));
        assertTrue(CombatMovementPlanner.shouldReactWithin(5.0));
        assertFalse(CombatMovementPlanner.shouldReactWithin(5.01));
        assertFalse(CombatMovementPlanner.shouldReactiveKite(2.7, 2.8, true));
    }

    @Test
    public void rearProbesUseCenterAndFortyFiveDegreeSides() {
        Vec3[] probes = CombatMovementPlanner.rearProbeDirections(new Vec3(0, 0, 1));
        assertEquals(3, probes.length);
        assertEquals(1.0, probes[0].length(), 0.000001);
        assertEquals(Math.sqrt(0.5), probes[0].dot(probes[1]) / (probes[0].length() * probes[1].length()), 0.000001);
        assertEquals(Math.sqrt(0.5), probes[0].dot(probes[2]) / (probes[0].length() * probes[2].length()), 0.000001);
    }
}
