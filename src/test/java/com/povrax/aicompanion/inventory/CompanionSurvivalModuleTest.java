package com.povrax.aicompanion.inventory;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CompanionSurvivalModuleTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void bestFoodUsesNutritionAndHungerAvailability() {
        Inventory inventory = new Inventory(null);
        FoodData food = new FoodData();
        inventory.setItem(0, new ItemStack(Items.APPLE));
        inventory.setItem(1, new ItemStack(Items.COOKED_BEEF));
        food.setFoodLevel(20);
        assertEquals(-1, CompanionSurvivalModule.bestFood(inventory, food));
        food.setFoodLevel(16);
        assertEquals(1, CompanionSurvivalModule.bestFood(inventory, food));
    }

    @Test
    public void offhandFoodIsPreparedInMainHandForVanillaUse() {
        Inventory inventory = new Inventory(null);
        inventory.setItem(0, new ItemStack(Items.STICK));
        inventory.setItem(40, new ItemStack(Items.APPLE));
        int selected = CompanionSurvivalModule.prepareMainHand(inventory, 40);
        assertEquals(0, selected);
        assertTrue(inventory.getItem(0).is(Items.APPLE));
        assertTrue(inventory.getItem(40).is(Items.STICK));
    }

    @Test
    public void consolidationStacksEmptyBowlsWithoutLosingItems() {
        Inventory inventory = new Inventory(null);
        inventory.setItem(0, new ItemStack(Items.BOWL, 1));
        inventory.setItem(1, new ItemStack(Items.BOWL, 2));
        inventory.setItem(2, new ItemStack(Items.APPLE, 3));
        inventory.setItem(3, new ItemStack(Items.APPLE, 4));
        CompanionSurvivalModule.consolidate(inventory);
        assertEquals(3, inventory.getItem(0).getCount());
        assertEquals(7, inventory.getItem(1).getCount());
        assertTrue(inventory.getItem(0).is(Items.BOWL));
        assertTrue(inventory.getItem(1).is(Items.APPLE));
        for (int i = 2; i < 36; i++) assertTrue(inventory.getItem(i).isEmpty());
    }

    @Test
    public void nativeFoodComponentsRetainEffectsAndContainerReturn() {
        FoodProperties stew = new ItemStack(Items.MUSHROOM_STEW).get(net.minecraft.core.component.DataComponents.FOOD);
        FoodProperties goldenApple = new ItemStack(Items.GOLDEN_APPLE).get(net.minecraft.core.component.DataComponents.FOOD);
        assertNotNull(stew);
        assertNotNull(goldenApple);
        assertTrue(stew.usingConvertsTo().isPresent());
        assertTrue(stew.usingConvertsTo().get().is(Items.BOWL));
        assertFalse(goldenApple.effects().isEmpty());
        FoodData food = new FoodData();
        food.setFoodLevel(10);
        food.setSaturation(0);
        food.eat(stew);
        assertEquals(10 + stew.nutrition(), food.getFoodLevel());
        assertTrue(food.getSaturationLevel() > 0);
    }

    @Test
    public void vanillaFoodTickAndFinishContractsRemainAvailable() throws Exception {
        assertNotNull(FoodData.class.getMethod("tick", Player.class));
        assertNotNull(ItemStack.class.getMethod("finishUsingItem", Level.class, LivingEntity.class));
        assertNotNull(LivingEntity.class.getMethod("startUsingItem", InteractionHand.class));
        assertNotNull(LivingEntity.class.getMethod("getUseItemRemainingTicks"));
    }

    @Test
    public void foodSessionHasMinimumDurationAndSafetyGuards() {
        assertEquals(32, CompanionSurvivalModule.FOOD_SESSION_TICKS);
        assertTrue(CompanionSurvivalModule.shouldDelayEating(20.0F, 0.0F, true));
        assertTrue(CompanionSurvivalModule.shouldDelayEating(6.0F, 0.0F, false));
        assertTrue(CompanionSurvivalModule.shouldDelayEating(20.0F, 20.0F, false));
        assertFalse(CompanionSurvivalModule.shouldDelayEating(20.0F, 1.0F, false));
    }

    @Test
    public void offhandFoodPreparationCanRestoreTheOriginalWeapon() {
        Inventory inventory = new Inventory(null);
        inventory.setItem(0, new ItemStack(Items.STICK));
        inventory.setItem(40, new ItemStack(Items.APPLE));
        int slot = CompanionSurvivalModule.prepareMainHand(inventory, 40);
        assertTrue(inventory.getItem(slot).is(Items.APPLE));
        inventory.setItem(slot, ItemStack.EMPTY);
        CompanionSurvivalModule.restoreOffhandFood(inventory, slot);
        assertTrue(inventory.getItem(slot).is(Items.STICK));
        assertTrue(inventory.getItem(40).isEmpty());
    }
}
