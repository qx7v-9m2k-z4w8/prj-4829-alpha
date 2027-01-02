package com.povrax.aicompanion.inventory;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class CompanionInventoryMenuTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void partialTransferPreservesEveryItem() {
        SimpleContainer sourceContainer = new SimpleContainer(1), destinationContainer = new SimpleContainer(1);
        sourceContainer.setItem(0, new ItemStack(Items.APPLE, 60));
        destinationContainer.setItem(0, new ItemStack(Items.APPLE, 50));
        Slot source = new Slot(sourceContainer, 0, 0, 0), destination = new Slot(destinationContainer, 0, 0, 0);
        assertEquals(14, CompanionInventoryMenu.transfer(source, destination));
        assertEquals(46, sourceContainer.getItem(0).getCount());
        assertEquals(64, destinationContainer.getItem(0).getCount());
        assertEquals(110, sourceContainer.getItem(0).getCount() + destinationContainer.getItem(0).getCount());
        assertEquals(0, CompanionInventoryMenu.transfer(source, destination));
        assertEquals(110, sourceContainer.getItem(0).getCount() + destinationContainer.getItem(0).getCount());
    }

    @Test
    public void repeatedTransferCannotDuplicateEmptySource() {
        SimpleContainer sourceContainer = new SimpleContainer(1), destinationContainer = new SimpleContainer(1);
        sourceContainer.setItem(0, new ItemStack(Items.BOWL, 10));
        Slot source = new Slot(sourceContainer, 0, 0, 0), destination = new Slot(destinationContainer, 0, 0, 0);
        assertEquals(10, CompanionInventoryMenu.transfer(source, destination));
        assertEquals(0, sourceContainer.getItem(0).getCount());
        assertEquals(10, destinationContainer.getItem(0).getCount());
        assertEquals(0, CompanionInventoryMenu.transfer(source, destination));
        assertEquals(10, destinationContainer.getItem(0).getCount());
    }

    @Test
    public void differentItemsAreNotMerged() {
        SimpleContainer sourceContainer = new SimpleContainer(1), destinationContainer = new SimpleContainer(1);
        sourceContainer.setItem(0, new ItemStack(Items.APPLE, 3));
        destinationContainer.setItem(0, new ItemStack(Items.STONE, 4));
        Slot source = new Slot(sourceContainer, 0, 0, 0), destination = new Slot(destinationContainer, 0, 0, 0);
        assertEquals(0, CompanionInventoryMenu.transfer(source, destination));
        assertEquals(3, sourceContainer.getItem(0).getCount());
        assertEquals(4, destinationContainer.getItem(0).getCount());
    }
}
