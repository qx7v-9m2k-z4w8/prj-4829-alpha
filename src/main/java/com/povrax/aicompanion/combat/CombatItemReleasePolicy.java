package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;

/** Owns item-use release, emergency totem and food-selection state for one player. */
public final class CombatItemReleasePolicy {
    public static final float TOTEM_HEALTH = 6.0F;
    public static final int FOOD_LOCK_TICKS = 32, SHIELD_MIN_HOLD_TICKS = 10;
    private boolean shieldBeforeHurt, totemBeforeHurt, blocked, foodLocked;
    private InteractionHand shieldHand;
    private int foodLockTicks, foodLockSlot = -1, savedWeaponSlot = -1;

    public static boolean needsTotem(float health, float fallDistance, boolean burstThreat) {
        return health <= TOTEM_HEALTH || burstThreat
                || Float.isFinite(fallDistance) && fallDistance >= Math.max(0.0F, health);
    }

    public static boolean shouldRestoreShield(boolean shieldBeforeHurt, boolean hurt, boolean blocked) {
        return shieldBeforeHurt && hurt && !blocked;
    }

    public static boolean isTotem(ItemStack stack) {
        return stack != null && stack.is(Items.TOTEM_OF_UNDYING);
    }

    public void beforeHurt(CompanionPlayer self, DamageSource source) {
        if (self == null) return;
        shieldBeforeHurt = self.isUsingItem() && isShield(self.getUseItem());
        shieldHand = self.getUsedItemHand();
        totemBeforeHurt = isTotem(self.getOffhandItem());
        blocked = source != null && self.isDamageSourceBlocked(source);
    }

    /** Refill a popped totem before attempting to restore the previous shield hand. */
    public void afterHurt(CompanionPlayer self, boolean hurt) {
        if (self == null) return;
        if (shouldRestoreShield(shieldBeforeHurt, hurt, blocked) && shieldHand != null) {
            if (totemBeforeHurt && !isTotem(self.getOffhandItem())) {
                equipTotem(self);
                if (!isTotem(self.getOffhandItem())) {
                    clearHurtState();
                    return;
                }
            }
            if (!self.isUsingItem() && self.getItemInHand(shieldHand).getItem() instanceof ShieldItem) {
                self.startUsingItem(shieldHand);
            }
        }
        clearHurtState();
    }

    public void onShieldBlock(CompanionPlayer self) {
        blocked = true;
        shieldBeforeHurt = false;
    }

    /** Stop immediately for /companion stop and other explicit motion stops. */
    public void stop(CompanionPlayer self) {
        if (self == null) return;
        if (self.isUsingItem()) self.stopUsingItem();
        if (foodLocked && foodLockSlot >= 0) self.getInventory().selected = savedWeaponSlot >= 0 ? savedWeaponSlot : foodLockSlot;
        foodLocked = false;
        foodLockTicks = 0;
        foodLockSlot = -1;
        savedWeaponSlot = -1;
        blocked = false;
        clearHurtState();
    }

    public void tick(CompanionPlayer self) {
        if (self == null || !self.isAlive()) return;
        boolean burst = self.hurtTime > 0 && self.getHealth() <= self.getMaxHealth() * 0.5F;
        if (needsTotem(self.getHealth(), self.fallDistance, burst)) equipTotem(self);
        tickFoodLock(self);
        if (blocked && self.isUsingItem() && self.getTicksUsingItem() >= SHIELD_MIN_HOLD_TICKS) {
            self.stopUsingItem();
            blocked = false;
        }
    }

    private void tickFoodLock(CompanionPlayer self) {
        boolean usingFood = self.isUsingItem() && self.getUseItem().get(DataComponents.FOOD) != null;
        Inventory inventory = self.getInventory();
        if (usingFood) {
            if (!foodLocked) {
                foodLocked = true;
                foodLockTicks = FOOD_LOCK_TICKS;
                foodLockSlot = inventory.selected;
                savedWeaponSlot = self.getUseItem().get(DataComponents.FOOD) != null && inventory.selected >= 0
                        && !isFood(inventory.getItem(inventory.selected)) ? inventory.selected : -1;
            }
            if (foodLockTicks > 0) foodLockTicks--;
            if (inventory.selected != foodLockSlot) {
                inventory.selected = foodLockSlot;
                inventory.setChanged();
            }
            return;
        }
        if (!foodLocked) return;
        foodLocked = false;
        foodLockTicks = 0;
        if (savedWeaponSlot >= 0) inventory.selected = savedWeaponSlot;
        foodLockSlot = -1;
        savedWeaponSlot = -1;
        inventory.setChanged();
    }

    /** Put a spare off-hand totem in place immediately, without disturbing main-hand food. */
    public boolean equipTotem(CompanionPlayer self) {
        if (self == null) return false;
        if (isTotem(self.getOffhandItem())) return true;
        if (self.isUsingItem() && self.getUsedItemHand() == InteractionHand.OFF_HAND) self.stopUsingItem();
        Inventory inventory = self.getInventory();
        for (int slot = 0; slot < 36; slot++) {
            if (!isTotem(inventory.getItem(slot))) continue;
            ItemStack previous = inventory.getItem(40);
            inventory.setItem(40, inventory.getItem(slot));
            inventory.setItem(slot, previous);
            inventory.setChanged();
            return true;
        }
        return false;
    }

    private static boolean isShield(ItemStack stack) {
        return stack != null && stack.getItem() instanceof ShieldItem;
    }

    private static boolean isFood(ItemStack stack) {
        return stack != null && stack.get(DataComponents.FOOD) != null;
    }

    private void clearHurtState() {
        shieldBeforeHurt = false;
        totemBeforeHurt = false;
        shieldHand = null;
    }
}
