package com.povrax.aicompanion.inventory;

import com.povrax.aicompanion.combat.CombatEquipmentPolicy;
import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;

/** Owns temporary axe/mace swaps without growing the at-cap gear manager. */
public final class CombatEquipmentController {
    private static final int RESTORE_HOLD_TICKS = 20;
    private int axeBreakTicks, source = -1, target = -1, restoreHoldTicks;
    private boolean macePending, axeBreakDone;

    public void tick(CompanionBlackboard board, CompanionPlayer self) {
        if (restoreHoldTicks > 0) restoreHoldTicks--;
        var combatTarget = board.combatTarget;
        boolean blocking = combatTarget != null && combatTarget.isBlocking();
        if (!blocking) axeBreakDone = false;
        if (axeBreakTicks > 0) {
            if (--axeBreakTicks == 0) {
                restoreWeapon(self);
                restoreSword(self);
                axeBreakDone = true;
            }
            return;
        }
        if (macePending) {
            if (self.onGround()) {
                restoreWeapon(self);
                macePending = false;
                restoreHoldTicks = RESTORE_HOLD_TICKS;
            }
            return;
        }
        if (axeBreakDone || restoreHoldTicks > 0 || self.isUsingItem() || source >= 0) return;
        Vec3 motion = self.getDeltaMovement();
        boolean impact = !self.onGround() && motion.y < 0.0
                && !self.serverLevel().noCollision(self.getBoundingBox().move(0.0, motion.y, 0.0));
        if (CombatEquipmentPolicy.shouldUseMace(self.fallDistance, impact)) {
            swapCombat(self, CombatEquipmentPolicy.Kind.MACE);
            macePending = source >= 0;
        } else if (blocking) {
            swapCombat(self, CombatEquipmentPolicy.Kind.AXE);
            if (source >= 0) axeBreakTicks = CombatEquipmentPolicy.SHIELD_BREAK_TICKS;
        }
    }

    public boolean active() {
        return axeBreakTicks > 0 || macePending || source >= 0 || axeBreakDone || restoreHoldTicks > 0;
    }

    private void swapCombat(CompanionPlayer self, CombatEquipmentPolicy.Kind kind) {
        int selected = self.getInventory().selected;
        int selectedSource = bestKind(self.getInventory(), kind);
        if (selectedSource < 0) return;
        source = selectedSource;
        target = selected;
        swap(self, source, target);
    }

    private void restoreWeapon(CompanionPlayer self) {
        if (source >= 0 && target >= 0) swap(self, source, target);
        source = target = -1;
    }

    private void restoreSword(CompanionPlayer self) {
        restoreWeapon(self);
        int selected = self.getInventory().selected;
        int sword = bestKind(self.getInventory(), CombatEquipmentPolicy.Kind.SWORD);
        if (sword >= 0 && sword != selected) swap(self, sword, selected);
    }

    public static int bestKind(Inventory inventory, CombatEquipmentPolicy.Kind kind) {
        int best = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int slot = 0; slot < 36; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!kindMatches(stack, kind)) continue;
            double score = CompanionGearManager.meleeScore(stack);
            if (score > bestScore) {
                best = slot;
                bestScore = score;
            }
        }
        return best;
    }

    public static boolean kindMatches(ItemStack stack, CombatEquipmentPolicy.Kind kind) {
        if (stack == null || stack.isEmpty() || kind == null) return false;
        return switch (kind) {
            case AXE -> stack.getItem() instanceof AxeItem;
            case SWORD -> stack.getItem() instanceof SwordItem;
            case MACE -> stack.getItem() instanceof MaceItem;
        };
    }

    private static void swap(CompanionPlayer self, int source, int target) {
        if (source == target) return;
        Inventory inventory = self.getInventory();
        ItemStack incoming = inventory.getItem(source), outgoing = inventory.getItem(target);
        inventory.setItem(target, incoming);
        inventory.setItem(source, outgoing);
        inventory.setChanged();
    }
}
