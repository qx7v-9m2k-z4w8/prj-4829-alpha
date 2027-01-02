package com.povrax.aicompanion.inventory;

import com.povrax.aicompanion.core.CompanionBehaviorState;
import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.FollowModule;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Committed, safety-leashed dropped-item pursuit with greedy item chaining. */
public final class CompanionPickupController {
    public static final double TOUCH_DISTANCE = 1.5;
    public static final int COMMITMENT_TICKS = 35;
    public static final double CHAIN_RADIUS = 5.0;
    public static final double PLAYER_LEASH = 14.0;
    public static final double OWNER_PICKUP_RADIUS = 5.5;
    public static final double OWNER_ABORT_DISTANCE = 6.0;
    public static final double LOOT_SPRINT_DISTANCE = 3.5;

    private CompanionPickupController() {
    }

    public static void tick(CompanionBlackboard board, CompanionPlayer self) {
        CompanionBehaviorState state = board.behavior;
        boolean looting = state.isLootSweepActive();
        ServerPlayer owner = owner(self);
        if (!withinPlayerLeash(self, owner)) {
            abortPickup(board, state, self, owner, looting);
            return;
        }
        if (!idle(board, self)) {
            state.lootSweepTicks = 0;
            state.lootTargetId = null;
            return;
        }
        state.tickLootSweep();
        ItemEntity drop = currentDrop(self, state);
        if (drop == null) {
            drop = nearestDrop(self, OWNER_PICKUP_RADIUS);
            if (drop != null) state.startLootSweep(drop.getUUID(), COMMITMENT_TICKS);
        }
        if (drop == null) {
            if (looting) FollowModule.clearInputs(self);
            return;
        }
        double distance = self.distanceTo(drop);
        lookAt(self, drop);
        if (distance <= TOUCH_DISTANCE) {
            FollowModule.clearInputs(self);
            if (drop.isAlive()) { drop.playerTouch(self); resetBareHandAttack(self); }
            state.lootSweepTicks = 0;
            state.lootTargetId = null;
            return;
        }
        boolean sprint = sprintForDistance(distance);
        FollowModule.walk(self, sprint, sprint, throttleForDistance(distance));
    }

    /** Full throttle is retained; sprint and jump are distance-gated. */
    public static float throttleForDistance(double distance) {
        return 1.0F;
    }

    public static boolean sprintForDistance(double distance) {
        return distance > LOOT_SPRINT_DISTANCE;
    }

    static void resetBareHandAttack(CompanionPlayer self) {
        if (self.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            var attackSpeed = self.getAttribute(Attributes.ATTACK_SPEED);
            if (attackSpeed != null) attackSpeed.setBaseValue(4.0);
        }
        self.resetAttackStrengthTicker();
    }

    public static boolean idleFlags(boolean combat, boolean sitting, boolean airSurfacing, boolean hostile) {
        return !combat && !sitting && !airSurfacing && !hostile;
    }

    private static boolean idle(CompanionBlackboard board, CompanionPlayer self) {
        return !board.standingHold && !board.isKnockbackActive()
                && idleFlags(board.busyWithCombat || board.combatTarget != null, board.sitting,
                board.airSurfacing, hostileNearby(self, 8));
    }

    private static ItemEntity currentDrop(CompanionPlayer self, CompanionBehaviorState state) {
        if (!state.isLootSweepActive()) return null;
        for (ItemEntity drop : drops(self, OWNER_PICKUP_RADIUS)) {
            if (drop.getUUID().equals(state.lootTargetId)) return drop;
        }
        state.lootSweepTicks = 0;
        state.lootTargetId = null;
        return null;
    }

    private static ItemEntity nearestDrop(CompanionPlayer self, double radius) {
        ItemEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ItemEntity drop : drops(self, radius)) {
            double distance = drop.distanceToSqr(self);
            if (distance < best) {
                nearest = drop;
                best = distance;
            }
        }
        return nearest;
    }

    private static List<ItemEntity> drops(CompanionPlayer self, double radius) {
        return self.level().getEntitiesOfClass(ItemEntity.class, self.getBoundingBox().inflate(radius),
                item -> item.isAlive() && !item.getItem().isEmpty() && item.distanceToSqr(self) <= radius * radius);
    }

    private static ServerPlayer owner(CompanionPlayer self) {
        UUID ownerId = self.getOwner();
        if (ownerId == null || self.getServer() == null) return null;
        return self.getServer().getPlayerList().getPlayer(ownerId);
    }

    private static boolean withinPlayerLeash(CompanionPlayer self, ServerPlayer owner) {
        UUID ownerId = self.getOwner();
        if (ownerId == null || self.getServer() == null) return true;
        return owner != null && self.distanceTo(owner) <= OWNER_ABORT_DISTANCE;
    }

    private static void abortPickup(CompanionBlackboard board, CompanionBehaviorState state,
                                    CompanionPlayer self, ServerPlayer owner, boolean clearMovement) {
        state.lootSweepTicks = 0;
        state.lootTargetId = null;
        if (owner != null) board.followTarget = owner;
        if (clearMovement) FollowModule.clearInputs(self);
    }

    private static boolean hostileNearby(CompanionPlayer self, double radius) {
        double radiusSquared = radius * radius;
        return !self.level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(radius),
                mob -> mob instanceof Monster && mob.isAlive() && mob.distanceToSqr(self) <= radiusSquared).isEmpty();
    }

    private static void lookAt(CompanionPlayer self, ItemEntity drop) {
        Vec3 delta = drop.position().add(0.0, 0.25, 0.0).subtract(self.getEyePosition());
        double horizontal = Math.max(1.0E-6, Math.hypot(delta.x, delta.z));
        float desiredYaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float yaw = self.getYRot() + Mth.clamp(Mth.wrapDegrees(desiredYaw - self.getYRot()), -18.0F, 18.0F);
        self.setYRot(yaw);
        self.yBodyRot = yaw;
        self.yHeadRot = yaw;
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        self.setXRot(self.getXRot() + Mth.clamp(desiredPitch - self.getXRot(), -12.0F, 12.0F));
    }
}
