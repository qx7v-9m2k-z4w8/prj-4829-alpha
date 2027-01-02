package com.povrax.aicompanion.inventory;

import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.Bootstrap;
import com.povrax.aicompanion.combat.CombatEquipmentPolicy;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompanionGearManagerTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void universalAttributeComponentsScoreCustomItems() {
        ItemStack customWeapon = new ItemStack(Items.STICK);
        customWeapon.set(DataComponents.ATTRIBUTE_MODIFIERS,
                new ItemStack(Items.DIAMOND_SWORD).get(DataComponents.ATTRIBUTE_MODIFIERS));
        ItemStack customArmor = new ItemStack(Items.STICK);
        customArmor.set(DataComponents.ATTRIBUTE_MODIFIERS,
                ((net.minecraft.world.item.ArmorItem) Items.DIAMOND_CHESTPLATE).getDefaultAttributeModifiers());
        assertTrue(CompanionGearManager.meleeScore(customWeapon)
                > CompanionGearManager.meleeScore(new ItemStack(Items.STICK)));
        assertTrue(CompanionGearManager.armorScore(customArmor, EquipmentSlot.CHEST)
                > CompanionGearManager.armorScore(new ItemStack(Items.STICK), EquipmentSlot.CHEST));
    }

    @Test
    public void durabilityAndOffhandChoicesAffectScores() {
        ItemStack fresh = new ItemStack(Items.IRON_SWORD);
        ItemStack damaged = fresh.copy();
        damaged.set(DataComponents.DAMAGE, fresh.getMaxDamage() - 1);
        assertTrue(CompanionGearManager.meleeScore(fresh) > CompanionGearManager.meleeScore(damaged));
        assertTrue(CompanionGearManager.offhandScore(new ItemStack(Items.SHIELD))
                > CompanionGearManager.offhandScore(new ItemStack(Items.STICK)));
        assertTrue(CompanionGearManager.offhandScore(new ItemStack(Items.TOTEM_OF_UNDYING))
                > CompanionGearManager.offhandScore(new ItemStack(Items.SHIELD)));
    }

    @Test
    public void equipmentComparisonDetectsDurabilityLossAndBrokenEmptyStacks() {
        ItemStack fresh = new ItemStack(Items.IRON_CHESTPLATE);
        ItemStack damaged = fresh.copy();
        damaged.set(DataComponents.DAMAGE, 1);
        assertFalse(CompanionGearManager.sameStack(fresh, damaged));
        assertFalse(CompanionGearManager.sameStack(damaged, ItemStack.EMPTY));
        assertTrue(CompanionGearManager.sameStack(ItemStack.EMPTY, ItemStack.EMPTY));
    }

    @Test
    public void pickupRequiresEveryIdleSafetyFlag() {
        assertTrue(CompanionGearManager.idleFlags(false, false, false, false));
        assertFalse(CompanionGearManager.idleFlags(true, false, false, false));
        assertFalse(CompanionGearManager.idleFlags(false, true, false, false));
        assertFalse(CompanionGearManager.idleFlags(false, false, true, false));
        assertFalse(CompanionGearManager.idleFlags(false, false, false, true));
    }

    @Test
    public void combatEquipmentSelectsBestAxeSwordAndMace() {
        Inventory inventory = new Inventory(null);
        inventory.setItem(0, new ItemStack(Items.IRON_SWORD));
        inventory.setItem(1, new ItemStack(Items.DIAMOND_AXE));
        inventory.setItem(2, new ItemStack(Items.MACE));
        assertEquals(1, CombatEquipmentController.bestKind(inventory, CombatEquipmentPolicy.Kind.AXE));
        assertEquals(0, CombatEquipmentController.bestKind(inventory, CombatEquipmentPolicy.Kind.SWORD));
        assertEquals(2, CombatEquipmentController.bestKind(inventory, CombatEquipmentPolicy.Kind.MACE));
        assertTrue(CombatEquipmentController.kindMatches(inventory.getItem(2), CombatEquipmentPolicy.Kind.MACE));
        assertFalse(CombatEquipmentController.kindMatches(new ItemStack(Items.STICK), CombatEquipmentPolicy.Kind.AXE));
        assertFalse(new CombatEquipmentController().active());
    }
}
