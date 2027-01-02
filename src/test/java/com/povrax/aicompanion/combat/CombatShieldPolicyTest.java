package com.povrax.aicompanion.combat;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.phys.Vec3;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatShieldPolicyTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void zeroTickWarmupAndCounterStrikeLoweringAreDistinct() {
        CombatShieldPolicy policy = new CombatShieldPolicy();
        UUID attacker = new UUID(1, 2);
        assertEquals(0, CombatShieldPolicy.WARMUP_TICKS);
        assertTrue(policy.tick(attacker, true, true, 0.5F, false));
        assertTrue(policy.isActive());
        assertEquals(0, policy.warmupTicks());
        assertTrue(policy.tick(attacker, true, true, 0.89F, true));
        assertFalse(policy.tick(attacker, true, true, 0.90F, true));
        assertFalse(policy.isActive());
    }

    @Test
    public void proximityAndViewAlignmentBoundariesAreInclusive() {
        assertTrue(CombatShieldPolicy.inProximity(4.2));
        assertFalse(CombatShieldPolicy.inProximity(4.2001));
        assertFalse(CombatShieldPolicy.inProximity(Double.NaN));
        assertFalse(CombatShieldPolicy.shouldPreRaise(0.849F, 4.2, false, false));
        assertFalse(CombatShieldPolicy.shouldPreRaise(0.85F, 4.2, false, false));
        assertTrue(CombatShieldPolicy.shouldPreRaise(0.95F, 4.2, true, false));
        assertFalse(CombatShieldPolicy.shouldPreRaise(0.95F, 4.2, false, true));
        assertFalse(CombatShieldPolicy.shouldPreRaise(0.5F, 4.21, true, false));
        assertTrue(CombatShieldPolicy.isAligned(new Vec3(1, 0, 0), new Vec3(0, 0, 1)));
        assertFalse(CombatShieldPolicy.isAligned(new Vec3(1, 0, 0), new Vec3(-1, 0, 0)));
        assertFalse(CombatShieldPolicy.isAligned(Vec3.ZERO, Vec3.ZERO));
        assertEquals(0, CombatShieldPolicy.MIN_HOLD_TICKS);
    }

    @Test
    public void sessionLowersImmediatelyOnBlockAndSuppressesMagic() {
        CombatShieldPolicy policy = new CombatShieldPolicy();
        UUID attacker = new UUID(3, 4);
        assertTrue(policy.tickSession(attacker, false, true, 0.5F, false, true, false, false, false));
        assertTrue(policy.isSessionActive());
        assertFalse(policy.tickSession(attacker, false, true, 0.5F, false, true, false, true, false));
        assertFalse(policy.isSessionActive());
        assertEquals(0, policy.sessionHoldTicks());
        assertFalse(policy.tickSession(attacker, true, true, 0.5F, false, false, true, false, false));
        assertFalse(policy.isSessionActive());
    }

    @Test
    public void cancellationImmediatelyEndsTheShieldSession() {
        CombatShieldPolicy policy = new CombatShieldPolicy();
        UUID attacker = new UUID(5, 6);
        assertTrue(policy.tickSession(attacker, true, true, 0.5F, false, false, false, false, false));
        assertTrue(policy.isSessionActive());
        assertFalse(policy.tickSession(attacker, true, true, 0.5F, false, false, false, false, true));
        assertFalse(policy.isSessionActive());
        assertEquals(0, policy.sessionHoldTicks());
    }
}
