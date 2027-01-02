package com.povrax.aicompanion.combat;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatDefenseAndWeaponTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void itemAttributesDriveUniversalWeaponStats() {
        ItemStack custom = new ItemStack(Items.STICK);
        custom.set(DataComponents.ATTRIBUTE_MODIFIERS,
                new ItemStack(Items.DIAMOND_SWORD).get(DataComponents.ATTRIBUTE_MODIFIERS));
        CombatDefenseAndWeapon.WeaponStats stats = CombatDefenseAndWeapon.fromItem(custom, 1.0, 4.0, 3.0);
        assertTrue(stats.damage() > 1.0);
        assertTrue(stats.speed() < 4.0);
    }

    @Test
    public void fullCooldownAndReachMinusPointOneFiveAreEnforced() {
        assertTrue(CombatDefenseAndWeapon.cooldownReady(1.0F));
        assertFalse(CombatDefenseAndWeapon.cooldownReady(0.99F));
        assertEquals(2.85, CombatDefenseAndWeapon.attackReach(3.0), 0.0001);
        assertTrue(CombatDefenseAndWeapon.inAttackRange(2.85, 3.0));
        assertFalse(CombatDefenseAndWeapon.inAttackRange(2.86, 3.0));
    }

    @Test
    public void facingAngleUsesShortestArcAcrossWrapBoundary() {
        double radians = Math.toRadians(10.0);
        float delta = CombatDefenseAndWeapon.yawDelta(350.0F, -Math.sin(radians), Math.cos(radians));
        assertEquals(20.0F, delta, 0.001F);
        assertEquals(0.0F, CombatDefenseAndWeapon.yawDelta(0.0F, 0.0, 1.0), 0.001F);
    }

    @Test
    public void shieldHoldLastsTenTicksAndCanBeCancelled() {
        assertTrue(CombatDefenseAndWeapon.shouldHoldShield(0, false, false));
        assertTrue(CombatDefenseAndWeapon.shouldHoldShield(9, false, false));
        assertFalse(CombatDefenseAndWeapon.shouldHoldShield(10, false, false));
        assertTrue(CombatDefenseAndWeapon.shouldHoldShield(10, false, true));
        assertFalse(CombatDefenseAndWeapon.shouldHoldShield(0, true, true));
    }

    @Test
    public void attackDetectionSupportsMobsAndRealPlayers() {
        assertTrue(CombatDefenseAndWeapon.attackReady(false, 0.0F, 0.0F));
        assertFalse(CombatDefenseAndWeapon.attackReady(false, 0.0F, 0.1F));
        assertTrue(CombatDefenseAndWeapon.attackReady(true, 1.0F, 1.0F));
        assertFalse(CombatDefenseAndWeapon.attackReady(true, 0.99F, 0.0F));
        assertTrue(CombatDefenseAndWeapon.meleeAllowed(false));
        assertFalse(CombatDefenseAndWeapon.meleeAllowed(true));
    }

    @Test
    public void spamHitAndCloseRangeDoNotSuppressReadyAttack() {
        assertTrue(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 0.0F, true, false));
        assertTrue(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 35.0F, true, false));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.899F, true, 1.0, 3.0, 0.0F, true, false));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 35.01F, true, false));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 0.0F, false, false));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.90F, true, 1.0, 3.0, 0.0F, true, true));
        assertFalse(CombatDefenseAndWeapon.attackAllowed(0.90F, false, 1.0, 3.0, 0.0F, true, false));
    }

    @Test
    public void counterCooldownThresholdDoesNotChangeLegacyFullBarHelper() {
        assertTrue(CombatDefenseAndWeapon.attackCooldownReady(0.90F));
        assertFalse(CombatDefenseAndWeapon.attackCooldownReady(0.899F));
        assertFalse(CombatDefenseAndWeapon.cooldownReady(0.99F));
    }

    @Test
    public void shieldTimingUsesStrikeRangeAndReadyTransition() {
        assertTrue(CombatDefenseAndWeapon.shieldStrikeInRange(1.65, true, true));
        assertFalse(CombatDefenseAndWeapon.shieldStrikeInRange(1.66, true, true));
        assertFalse(CombatDefenseAndWeapon.shieldStrikeInRange(1.65, false, true));
        assertFalse(CombatDefenseAndWeapon.shieldStrikeInRange(1.65, true, false));
        assertEquals(20, CombatDefenseAndWeapon.nextCounterTicks(true, false, 0));
        assertEquals(7, CombatDefenseAndWeapon.nextCounterTicks(true, true, 7));
        assertEquals(0, CombatDefenseAndWeapon.nextCounterTicks(false, false, -3));
    }

    @Test
    public void criticalFallRequiresFreshDownwardFallDistance() {
        assertFalse(CombatDefenseAndWeapon.criticalFall(0.08F, false));
        assertTrue(CombatDefenseAndWeapon.criticalFall(0.0801F, false));
        assertFalse(CombatDefenseAndWeapon.criticalFall(1.0F, true));
        assertFalse(CombatDefenseAndWeapon.criticalFall(Float.NaN, false));
    }

    @Test
    public void shieldStartRequiresIdleHandAndNoFoodUse() {
        assertTrue(CombatDefenseAndWeapon.shouldStartShieldUse(false, true, true, false));
        assertFalse(CombatDefenseAndWeapon.shouldStartShieldUse(true, true, true, false));
        assertFalse(CombatDefenseAndWeapon.shouldStartShieldUse(false, false, true, false));
        assertFalse(CombatDefenseAndWeapon.shouldStartShieldUse(false, true, false, false));
        assertFalse(CombatDefenseAndWeapon.shouldStartShieldUse(false, true, true, true));
    }
}
