package com.povrax.aicompanion.inventory;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.spawn.CompanionEquipment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
/** A vanilla two-row chest screen whose six visible rows are paged server-side. */
public final class CompanionInventoryMenu extends ChestMenu implements MenuProvider {
    private static final int SIZE = 54;
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private final ServerPlayer owner;
    private final CompanionPlayer companion;
    private final SimpleContainer controls;
    private final int[] xs = new int[SIZE], ys = new int[SIZE];
    private final int[] companionSlots = new int[SIZE], ownerSlots = new int[SIZE];
    private final Map<EquipmentSlot, ItemStack> equipmentSnapshot = new EnumMap<>(EquipmentSlot.class);
    private int page = 1;
    public CompanionInventoryMenu(ServerPlayer owner, CompanionPlayer companion) {
        this(0, owner, companion);
    }
    public CompanionInventoryMenu(int id, ServerPlayer owner, CompanionPlayer companion) {
        super(MenuType.GENERIC_9x2, id, owner.getInventory(), new SimpleContainer(18), 2);
        this.owner = owner;
        this.companion = companion;
        this.controls = (SimpleContainer) getContainer();
        for (int i = 0; i < SIZE; i++) {
            xs[i] = getSlot(i).x;
            ys[i] = getSlot(i).y;
        }
        rebuildSlots();
        for (EquipmentSlot slot : equipmentSlots()) {
            equipmentSnapshot.put(slot, companion.getItemBySlot(slot).copy());
        }
    }
    @Override
    public Component getDisplayName() {
        return Component.literal("Companion Inventory: " + companion.getName().getString());
    }
    @Override
    public CompanionInventoryMenu createMenu(int id, Inventory inventory, Player player) {
        return new CompanionInventoryMenu(id, owner, companion);
    }
    private void rebuildSlots() {
        Arrays.fill(companionSlots, -1);
        Arrays.fill(ownerSlots, -1);
        for (int i = 0; i < controls.getContainerSize(); i++) controls.setItem(i, ItemStack.EMPTY);
        updateStatus();
        if (page == 1) {
            control(0, 0);
            control(1, 1);
            for (int i = 0; i < 4; i++) equipment(2 + i, 36 + i, ARMOR[i]);
            equipment(6, 40, EquipmentSlot.OFFHAND);
            control(7, 7);
            control(8, 8);
            controls.setItem(7, label(Items.ARROW, "Page 2", "Open full inventory"));
            for (int i = 0; i < 9; i++) companion(9 + i, i);
            for (int i = 18; i < SIZE; i++) owner(i, i < 45 ? i - 9 : i - 45);
        } else {
            control(0, 0);
            control(1, 1);
            control(2, 2);
            controls.setItem(2, label(Items.BARRIER, "Page 1", "Return to equipment"));
            for (int i = 3; i < 9; i++) control(i, i);
            for (int i = 0; i < 9; i++) owner(9 + i, i);
            for (int i = 0; i < 36; i++) companion(18 + i, i);
        }
    }
    private void control(int menuIndex, int controlIndex) { slots.set(menuIndex, new ReadOnlySlot(controls, controlIndex, xs[menuIndex], ys[menuIndex])); }
    private void companion(int menuIndex, int inventoryIndex) { companionSlots[menuIndex] = inventoryIndex; slots.set(menuIndex, new Slot(companion.getInventory(), inventoryIndex, xs[menuIndex], ys[menuIndex])); }
    private void owner(int menuIndex, int inventoryIndex) { ownerSlots[menuIndex] = inventoryIndex; slots.set(menuIndex, new Slot(owner.getInventory(), inventoryIndex, xs[menuIndex], ys[menuIndex])); }
    private void equipment(int menuIndex, int inventoryIndex, EquipmentSlot slot) {
        companionSlots[menuIndex] = inventoryIndex;
        slots.set(menuIndex, new EquipmentSlotAccess(companion.getInventory(), inventoryIndex,
                xs[menuIndex], ys[menuIndex], slot, companion));
    }
    private void updateStatus() {
        int health = Math.round(companion.getHealth());
        int armor = companion.getArmorValue();
        setStatus(0, status(Items.APPLE, "Health " + health + "/20", health + "/20 hearts", health));
        setStatus(1, status(Items.SHIELD, "Armor " + armor + "/20", armor + "/20 armor points", armor));
    }
    private void setStatus(int index, ItemStack stack) {
        if (!ItemStack.matches(controls.getItem(index), stack)) controls.setItem(index, stack);
    }
    private static ItemStack status(Item item, String name, String detail, int value) {
        ItemStack stack = label(item, name, detail);
        stack.setCount(Math.max(1, value));
        return stack;
    }
    private static ItemStack label(Item item, String name, String detail) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name + " (" + detail + ")"));
        return stack;
    }
    private void setPage(int newPage) {
        if (newPage == page || !getCarried().isEmpty()) return;
        page = newPage;
        rebuildSlots();
        broadcastFullState();
    }
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < SIZE) {
            boolean next = page == 1 && slotId == 7, back = page == 2 && slotId == 2;
            if (next || back) {
                if (clickType == ClickType.PICKUP) setPage(page == 1 ? 2 : 1);
                return;
            }
            if (companionSlots[slotId] < 0 && ownerSlots[slotId] < 0) return;
        }
        super.clicked(slotId, button, clickType, player);
    }
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= SIZE || companionSlots[index] < 0 && ownerSlots[index] < 0) return ItemStack.EMPTY;
        Slot slot = getSlot(index);
        if (slot.getItem().isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = slot.getItem().copy();
        boolean moved;
        if (companionSlots[index] >= 0) {
            moved = page == 1 ? moveRange(slot, 18, SIZE) : moveRange(slot, 9, 18);
        } else if (page == 1) {
            moved = moveRange(slot, 9, 18) || moveRange(slot, 2, 7);
        } else {
            moved = moveRange(slot, 18, SIZE);
        }
        if (!moved) return ItemStack.EMPTY;
        ItemStack remaining = slot.getItem();
        if (remaining.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (remaining.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, remaining);
        return original;
    }
    private boolean moveRange(Slot source, int start, int end) {
        boolean moved = false;
        for (int i = start; i < end; i++) moved |= transfer(source, getSlot(i)) > 0;
        return moved;
    }
    /** Move only the available count; source and destination can never both retain a copy. */
    public static int transfer(Slot source, Slot destination) {
        if (source == destination) return 0;
        ItemStack incoming = source.getItem(), outgoing = destination.getItem();
        if (incoming.isEmpty() || !destination.mayPlace(incoming)) return 0;
        int maximum = Math.min(incoming.getMaxStackSize(), destination.getMaxStackSize());
        if (outgoing.isEmpty()) {
            int amount = Math.min(incoming.getCount(), maximum);
            if (amount <= 0) return 0;
            destination.set(incoming.split(amount));
            source.setChanged();
            return amount;
        }
        if (!ItemStack.isSameItemSameComponents(incoming, outgoing)) return 0;
        int amount = Math.min(incoming.getCount(), maximum - outgoing.getCount());
        if (amount <= 0) return 0;
        outgoing.grow(amount);
        incoming.shrink(amount);
        destination.set(outgoing);
        source.setChanged();
        return amount;
    }
    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof ReadOnlySlot) && slot.mayPlace(getCarried());
    }
    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) { return !(slot instanceof ReadOnlySlot) && super.canTakeItemForPickAll(stack, slot); }
    @Override
    public boolean stillValid(Player player) {
        return player == owner && companion.isAlive() && !companion.isRemoved()
                && (owner.getUUID().equals(companion.getOwner()) || owner.hasPermissions(2));
    }
    @Override
    public void removed(Player player) {
        ItemStack carried = getCarried();
        if (!carried.isEmpty()) {
            player.getInventory().placeItemBackInInventory(carried);
            setCarried(ItemStack.EMPTY);
        }
    }
    @Override
    public void broadcastChanges() {
        updateStatus();
        super.broadcastChanges();
        broadcastEquipment();
    }
    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        broadcastEquipment();
    }
    private void broadcastEquipment() {
        Map<EquipmentSlot, ItemStack> changes = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : equipmentSlots()) {
            ItemStack current = companion.getItemBySlot(slot);
            if (!ItemStack.matches(equipmentSnapshot.get(slot), current)) {
                changes.put(slot, current.copy());
                equipmentSnapshot.put(slot, current.copy());
            }
        }
        if (!changes.isEmpty()) CompanionEquipment.broadcast(companion, changes);
    }
    private static List<EquipmentSlot> equipmentSlots() { return List.of(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD); }
    private static final class ReadOnlySlot extends Slot {
        private ReadOnlySlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }
        @Override public boolean mayPickup(Player player) { return false; }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public void set(ItemStack stack) { }
        @Override public ItemStack remove(int amount) { return ItemStack.EMPTY; }
    }
    private static final class EquipmentSlotAccess extends Slot {
        private final LivingEntity entity;
        private final EquipmentSlot equipment;
        private EquipmentSlotAccess(Container container, int index, int x, int y, EquipmentSlot equipment,
                                    LivingEntity entity) {
            super(container, index, x, y);
            this.equipment = equipment;
            this.entity = entity;
        }
        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.isEmpty() || equipment == EquipmentSlot.OFFHAND
                    || entity.getEquipmentSlotForItem(stack) == equipment;
        }
    }
}
