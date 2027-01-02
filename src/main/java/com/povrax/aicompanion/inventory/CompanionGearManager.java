package com.povrax.aicompanion.inventory;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionModule;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.FollowModule;
import com.povrax.aicompanion.spawn.CompanionEquipment;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Universal equipment scoring and safety-gated idle item collection. */
public final class CompanionGearManager implements CompanionModule {
    private static final int MAIN_SLOTS = 36, OFF_HAND = 40;
    private static final int ARMOR = 0, TOUGHNESS = 1, DAMAGE = 2, SPEED = 3, REACH = 4;
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD
    };
    private static final EquipmentSlot[] SYNC_SLOTS = {EquipmentSlot.FEET, EquipmentSlot.LEGS,
            EquipmentSlot.CHEST, EquipmentSlot.HEAD, EquipmentSlot.OFFHAND};
    private final Map<EquipmentSlot, ItemStack> equipmentChanges = new EnumMap<>(EquipmentSlot.class);
    private final Map<EquipmentSlot, ItemStack> lastEquipment = new EnumMap<>(EquipmentSlot.class);
    private final CombatEquipmentController combatEquipment = new CombatEquipmentController();

    @Override
    public int priority() {
        return 20;
    }

    @Override
    public void tick(CompanionBlackboard board, CompanionPlayer self) {
        tickEquipment(board, self);
        tickPickup(board, self);
    }

    private void tickEquipment(CompanionBlackboard board, CompanionPlayer self) {
        equipmentChanges.clear();
        Map<EquipmentSlot, ItemStack> before = snapshot(self);
        combatEquipment.tick(board, self);
        if (!lastEquipment.isEmpty()) recordChanges(lastEquipment, before);
        if (!self.isUsingItem() && !combatEquipment.active()) {
            Inventory inventory = self.getInventory();
            for (int i = 0; i < ARMOR_SLOTS.length; i++) {
                EquipmentSlot slot = ARMOR_SLOTS[i];
                int best = bestArmor(self, slot);
                if (best >= 0) swap(self, best, 36 + i, slot);
            }
            int weapon = bestMelee(board, self);
            if (weapon >= 0) swap(self, weapon, inventory.selected, EquipmentSlot.MAINHAND);
            int offhand = bestOffhand(self);
            if (offhand >= 0) swap(self, offhand, OFF_HAND, EquipmentSlot.OFFHAND);
        }
        Map<EquipmentSlot, ItemStack> after = snapshot(self);
        recordChanges(before, after);
        lastEquipment.clear();
        lastEquipment.putAll(after);
        if (!equipmentChanges.isEmpty()) {
            CompanionEquipment.broadcast(self, equipmentChanges);
            equipmentChanges.clear();
        }
    }

    private void recordChanges(Map<EquipmentSlot, ItemStack> previous, Map<EquipmentSlot, ItemStack> current) {
        for (EquipmentSlot slot : SYNC_SLOTS) {
            if (!sameStack(previous.get(slot), current.get(slot))) {
                equipmentChanges.put(slot, copyStack(current.get(slot)));
            }
        }
    }

    private static Map<EquipmentSlot, ItemStack> snapshot(CompanionPlayer self) {
        Map<EquipmentSlot, ItemStack> result = new EnumMap<>(EquipmentSlot.class);
        for (EquipmentSlot slot : SYNC_SLOTS) result.put(slot, copyStack(self.getItemBySlot(slot)));
        return result;
    }

    static boolean sameStack(ItemStack first, ItemStack second) {
        if (first == second) return true;
        if (first == null || second == null || first.isEmpty() != second.isEmpty()) return false;
        return first.isEmpty() || ItemStack.isSameItemSameComponents(first, second)
                && first.getCount() == second.getCount() && first.getDamageValue() == second.getDamageValue();
    }

    private static ItemStack copyStack(ItemStack stack) {
        return stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
    }

    private static int bestArmor(CompanionPlayer self, EquipmentSlot slot) {
        Inventory inventory = self.getInventory();
        int best = -1;
        double bestScore = armorScore(inventory.getItem(inventoryIndex(inventory, slot)), slot);
        for (int i = 0; i < MAIN_SLOTS; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getCount() != 1 || !armorMatches(self, stack, slot)) continue;
            double score = armorScore(stack, slot);
            if (score > bestScore + 0.001) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }

    private static int bestMelee(CompanionBlackboard board, CompanionPlayer self) {
        LivingEntity opponent = board.combatTarget;
        Inventory inventory = self.getInventory();
        ItemStack current = inventory.getItem(inventory.selected);
        double bestScore = meleeCandidate(current) ? meleeScore(current, opponent) : 0.0;
        int best = -1;
        for (int i = 0; i < MAIN_SLOTS; i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getCount() != 1 || !meleeCandidate(stack)) continue;
            double score = meleeScore(stack, opponent);
            if (score > bestScore + 0.001) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }

    private static double meleeScore(ItemStack stack, LivingEntity opponent) {
        double score = meleeScore(stack);
        if (opponent != null && (opponent.isBlocking() && stack.getItem() instanceof AxeItem
                || !opponent.isBlocking() && stack.getItem() instanceof SwordItem)) score += 10000.0;
        return score;
    }

    private static int bestOffhand(CompanionPlayer self) {
        Inventory inventory = self.getInventory();
        double bestScore = offhandScore(inventory.getItem(OFF_HAND));
        int best = -1;
        for (int i = 0; i < MAIN_SLOTS; i++) {
            ItemStack stack = inventory.getItem(i);
            double score = offhandScore(stack);
            if (stack.getCount() == 1 && score > bestScore + 0.001) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }

    private static boolean armorMatches(CompanionPlayer self, ItemStack stack, EquipmentSlot slot) {
        if (self.getEquipmentSlotForItem(stack) == slot) return true;
        return stack.getItem() instanceof ArmorItem armor && armor.getEquipmentSlot() == slot;
    }

    private static boolean meleeCandidate(ItemStack stack) {
        if (stack.isEmpty() || stack.getMaxStackSize() != 1) return false;
        double[] values = attributeScores(stack, EquipmentSlot.MAINHAND);
        return values[DAMAGE] != 0 || values[SPEED] != 0 || values[REACH] != 0
                || stack.get(DataComponents.TOOL) != null;
    }

    static double armorScore(ItemStack stack, EquipmentSlot slot) {
        double[] values = attributeScores(stack, slot);
        if (stack.getItem() instanceof ArmorItem armor) {
            values[ARMOR] += armor.getDefense();
            values[TOUGHNESS] += armor.getToughness();
        }
        return values[ARMOR] * 100 + values[TOUGHNESS] * 10 + durability(stack) * 10;
    }

    static double meleeScore(ItemStack stack) {
        double[] values = attributeScores(stack, EquipmentSlot.MAINHAND);
        return values[DAMAGE] * 100 + values[SPEED] * 10 + values[REACH] * 5 + durability(stack) * 10;
    }

    static double offhandScore(ItemStack stack) {
        if (stack.isEmpty()) return -1.0;
        if (stack.getItem() instanceof ShieldItem) return 100 + durability(stack) * 10;
        // 1.21.1 has no totem item class or death-protection component; this is its vanilla identity.
        return stack.is(Items.TOTEM_OF_UNDYING) ? 1000 + durability(stack) * 10 : -1.0;
    }

    private static double[] attributeScores(ItemStack stack, EquipmentSlot slot) {
        double[] values = new double[5];
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) return values;
        modifiers.forEach(slot, (attribute, modifier) -> {
            double amount = modifier.amount();
            if (attribute.is(Attributes.ARMOR)) values[ARMOR] += amount;
            if (attribute.is(Attributes.ARMOR_TOUGHNESS)) values[TOUGHNESS] += amount;
            if (attribute.is(Attributes.ATTACK_DAMAGE)) values[DAMAGE] += amount;
            if (attribute.is(Attributes.ATTACK_SPEED)) values[SPEED] += amount;
            if (attribute.is(Attributes.ENTITY_INTERACTION_RANGE)
                    || attribute.is(Attributes.BLOCK_INTERACTION_RANGE)) values[REACH] += amount;
        });
        return values;
    }

    private static double durability(ItemStack stack) {
        int maximum = stack.getMaxDamage();
        if (maximum <= 0) return 1.0;
        return Math.max(0, maximum - stack.getDamageValue()) / (double) maximum;
    }

    private static int inventoryIndex(Inventory inventory, EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return inventory.selected;
        if (slot == EquipmentSlot.OFFHAND) return OFF_HAND;
        return switch (slot) {
            case FEET -> 36;
            case LEGS -> 37;
            case CHEST -> 38;
            case HEAD -> 39;
            default -> throw new IllegalArgumentException("Not an armor slot: " + slot);
        };
    }

    private void swap(CompanionPlayer self, int source, int target, EquipmentSlot slot) {
        if (source == target) return;
        Inventory inventory = self.getInventory();
        ItemStack incoming = inventory.getItem(source), outgoing = inventory.getItem(target);
        inventory.setItem(target, incoming);
        inventory.setItem(source, outgoing);
        inventory.setChanged();
        equipmentChanges.put(slot, copyStack(inventory.getItem(target)));
        if (slot == EquipmentSlot.MAINHAND) CompanionPickupController.resetBareHandAttack(self);
    }

    private static void tickPickup(CompanionBlackboard board, CompanionPlayer self) {
        CompanionPickupController.tick(board, self);
    }

    /** Pure safety predicate kept separate for focused command/module tests. */
    public static boolean idleFlags(boolean combat, boolean sitting, boolean airSurfacing, boolean hostile) {
        return CompanionPickupController.idleFlags(combat, sitting, airSurfacing, hostile);
    }
}
