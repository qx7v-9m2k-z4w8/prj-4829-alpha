package com.povrax.aicompanion.core;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CompanionDeathHandlerTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void deathDropsMainArmorAndOffHandAndClearsEverySlot() {
        Inventory inventory = new Inventory(null);
        int[] slots = {0, 35, 36, 37, 38, 39, 40};
        for (int slot : slots) inventory.setItem(slot, new ItemStack(Items.DIAMOND_CHESTPLATE));
        List<ItemStack> dropped = new ArrayList<>();
        CompanionDeathHandler.dropInventory(inventory, dropped::add);
        assertEquals(slots.length, dropped.size());
        for (int slot : slots) assertTrue(inventory.getItem(slot).isEmpty());
        assertEquals(60, CompanionDeathHandler.DEATH_SMOKE_EVENT);
    }
}
