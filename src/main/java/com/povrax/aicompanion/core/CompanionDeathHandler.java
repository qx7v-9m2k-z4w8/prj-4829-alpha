package com.povrax.aicompanion.core;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Companion-only death drops and the vanilla death smoke event. */
public final class CompanionDeathHandler {
    public static final byte DEATH_SMOKE_EVENT = 60;

    private CompanionDeathHandler() {
    }

    public static void onDeath(CompanionPlayer player) {
        dropInventory(player.getInventory(), stack -> player.spawnAtLocation(stack));
        dropRemainingEquipment(player);
        player.serverLevel().broadcastEntityEvent(player, DEATH_SMOKE_EVENT);
    }

    /** Drop and clear every inventory slot, including armor and off-hand indices. */
    public static void dropInventory(Inventory inventory, Consumer<ItemStack> dropper) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            dropper.accept(stack.copy());
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        inventory.setChanged();
    }

    /** Covers equipment slots not exposed by a custom inventory implementation. */
    private static void dropRemainingEquipment(CompanionPlayer player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;
            player.spawnAtLocation(stack.copy());
            player.setItemSlot(slot, ItemStack.EMPTY);
        }
    }
}
