package com.povrax.aicompanion.inventory;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionModule;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.FollowModule;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

/** Vanilla food, regeneration, eating, and inventory consolidation for one companion. */
public final class CompanionSurvivalModule implements CompanionModule {
    private static final int MAIN_SLOTS = 36;
    private static final int OFF_HAND = 40;
    private static final int EAT_COOLDOWN = 20;
    public static final int FOOD_SESSION_TICKS = 32;
    private float lastHealth = Float.NaN;
    private int eatingTicks;
    private int eatCooldown;
    private int pendingSlot = -1, previousSlot = -1;
    private boolean sittingBeforeEating, selectionLocked, offhandFood;

    @Override
    public int priority() {
        return 5;
    }

    @Override
    public void tick(CompanionBlackboard board, CompanionPlayer self) {
        tickFood(self);
        boolean usingFood = self.isUsingItem() && self.getUseItem().get(DataComponents.FOOD) != null;
        if (usingFood && eatingTicks <= 0 && self.getUsedItemHand() == InteractionHand.MAIN_HAND) beginExistingFood(board, self);
        if (eatingTicks <= 0 && !usingFood) consolidate(self.getInventory());
        float health = self.getHealth();
        boolean hurt = !Float.isNaN(lastHealth) && health < lastHealth;
        lastHealth = health;
        if (eatingTicks > 0) {
            pause(board, self);
            return;
        }
        if (eatCooldown > 0) eatCooldown--;
        if (eatCooldown == 0 && (hurt || self.getFoodData().getFoodLevel() <= 16)
                && !shouldDelayEating(health, self.fallDistance, self.isUsingItem())) beginEating(board, self);
    }

    public static boolean shouldDelayEating(float health, float fallDistance, boolean usingItem) {
        return usingItem || health <= 6.0F || Float.isFinite(fallDistance)
                && fallDistance >= Math.max(0.0F, health);
    }

    private void beginExistingFood(CompanionBlackboard board, CompanionPlayer self) {
        eatingTicks = FOOD_SESSION_TICKS;
        pendingSlot = previousSlot = self.getInventory().selected;
        selectionLocked = true;
        offhandFood = false;
        sittingBeforeEating = board.sitting;
    }

    private static void tickFood(CompanionPlayer self) {
        // The no-socket listener already calls ServerPlayer.doTick(), including vanilla food/regeneration.
        if (self.connection == null) self.getFoodData().tick(self);
    }

    private void beginEating(CompanionBlackboard board, CompanionPlayer self) {
        if (shouldDelayEating(self.getHealth(), self.fallDistance, self.isUsingItem())) return;
        int selected = bestFood(self.getInventory(), self.getFoodData());
        if (selected < 0) return;
        ItemStack food = self.getInventory().getItem(selected);
        int duration = food.getUseDuration(self);
        if (duration <= 0 || food.get(DataComponents.FOOD) == null) return;
        offhandFood = selected == OFF_HAND;
        previousSlot = self.getInventory().selected;
        pendingSlot = prepareMainHand(self.getInventory(), selected);
        selectionLocked = true;
        sittingBeforeEating = board.sitting;
        eatingTicks = Math.max(FOOD_SESSION_TICKS, duration);
        board.sitting = true;
        FollowModule.clearInputs(self);
        self.startUsingItem(InteractionHand.MAIN_HAND);
    }

    /** Food is always consumed from MAIN_HAND, including an off-hand selection. */
    static int prepareMainHand(Inventory inventory, int slot) {
        if (slot == OFF_HAND) {
            int selected = inventory.selected;
            ItemStack current = inventory.getItem(selected);
            inventory.setItem(selected, inventory.getItem(OFF_HAND));
            inventory.setItem(OFF_HAND, current);
            inventory.setChanged();
            return selected;
        }
        inventory.selected = slot;
        inventory.setChanged();
        return slot;
    }

    private void pause(CompanionBlackboard board, CompanionPlayer self) {
        board.sitting = true;
        FollowModule.clearInputs(self);
        if (selectionLocked && pendingSlot >= 0) self.getInventory().selected = pendingSlot;
        if (eatingTicks > 0) eatingTicks--;
        if (eatingTicks > 0) return;
        if (self.isUsingItem() && self.getUseItemRemainingTicks() > 0) {
            eatingTicks = 1;
            return;
        }
        finishEating(board, self);
    }

    private void finishEating(CompanionBlackboard board, CompanionPlayer self) {
        // Vanilla may already have finished the stack; never finish it a second time.
        if (pendingSlot >= 0 && self.isUsingItem()) consume(self, pendingSlot);
        if (offhandFood && pendingSlot >= 0) restoreOffhandFood(self.getInventory(), pendingSlot);
        if (previousSlot >= 0) self.getInventory().selected = previousSlot;
        pendingSlot = -1;
        previousSlot = -1;
        selectionLocked = false;
        offhandFood = false;
        eatingTicks = 0;
        eatCooldown = EAT_COOLDOWN;
        board.sitting = sittingBeforeEating;
        lastHealth = self.getHealth();
    }

    /** Undo the temporary off-hand food swap after the main-hand session completes. */
    public static void restoreOffhandFood(Inventory inventory, int slot) {
        ItemStack main = inventory.getItem(slot);
        inventory.setItem(slot, inventory.getItem(OFF_HAND));
        inventory.setItem(OFF_HAND, main);
        inventory.setChanged();
    }

    /** Select the most nutritious edible stack, using saturation as the tie breaker. */
    public static int bestFood(Inventory inventory, FoodData foodData) {
        int best = -1, bestNutrition = -1;
        float bestSaturation = -1.0F;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i >= MAIN_SLOTS && i != OFF_HAND) continue;
            ItemStack stack = inventory.getItem(i);
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null || !food.canAlwaysEat() && foodData.getFoodLevel() >= 20) continue;
            if (food.nutrition() > bestNutrition || food.nutrition() == bestNutrition
                    && food.saturation() > bestSaturation) {
                best = i;
                bestNutrition = food.nutrition();
                bestSaturation = food.saturation();
            }
        }
        return best;
    }

    /** Finish through vanilla only after the complete use duration has elapsed. */
    public static boolean consume(CompanionPlayer self, int slot) {
        Inventory inventory = self.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) return false;
        ItemStack stack = self.isUsingItem() ? self.getUseItem() : inventory.getItem(slot);
        if (stack.isEmpty() || stack.get(DataComponents.FOOD) == null) return false;
        ItemStack result = stack.finishUsingItem(self.level(), self);
        inventory.setItem(slot, result);
        inventory.setChanged();
        return true;
    }

    /** Compact and merge only the 36 main slots; armor and off-hand are never consolidated. */
    public static void consolidate(Inventory inventory) {
        boolean changed = false;
        for (int i = 0; i < MAIN_SLOTS; i++) {
            ItemStack source = inventory.getItem(i);
            if (source.isEmpty()) continue;
            for (int j = 0; j < i && !source.isEmpty(); j++) {
                ItemStack destination = inventory.getItem(j);
                if (destination.isEmpty()) {
                    inventory.setItem(j, source);
                    inventory.setItem(i, ItemStack.EMPTY);
                    source = ItemStack.EMPTY;
                    changed = true;
                    break;
                }
                if (!ItemStack.isSameItemSameComponents(destination, source)) continue;
                int amount = Math.min(source.getCount(), destination.getMaxStackSize() - destination.getCount());
                if (amount > 0) {
                    destination.grow(amount);
                    source.shrink(amount);
                    changed = true;
                }
                inventory.setItem(j, destination);
                if (source.isEmpty()) {
                    inventory.setItem(i, ItemStack.EMPTY);
                    break;
                }
            }
            if (!source.isEmpty()) inventory.setItem(i, source);
        }
        if (changed) inventory.setChanged();
    }
}
