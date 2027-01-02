package com.povrax.aicompanion.combat;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Mob-specific combat thresholds and threat geometry shared by the combat loop. */
public final class CombatMobTacticsPolicy {
    public static final double CREEPER_REACH = 2.85, CREEPER_BACKSTEP = 1.2, CREEPER_RETREAT = 4.5;
    public static final double CREEPER_ESCAPE_DISTANCE = 6.5;
    public static final int BOW_DRAW_TICKS = 14;
    public static final double ENDERMAN_ANKLE_OFFSET = 0.35;
    public static final double HEAVY_STRIKE_RANGE = 2.9, HEAVY_KITE_RANGE = 4.2, RAVAGER_KITE_RANGE = 2.6;
    public static final int SWEEP_MOB_COUNT = 4;
    public static final double FUNNEL_GAP_WIDTH = 1.0;

    private CombatMobTacticsPolicy() {
    }

    public static boolean creeperInReach(double distance) {
        return Double.isFinite(distance) && distance >= 0.0 && distance <= CREEPER_REACH;
    }

    public static double creeperBackstep(double distance) {
        return creeperInReach(distance) ? -CREEPER_BACKSTEP : 0.0;
    }

    public static boolean creeperRetreat(int swellDirection, float cooldown) {
        return swellDirection > 0 && cooldown + 1.0E-6F < 0.90F;
    }

    public static boolean creeperEscape(double distance) {
        return Double.isFinite(distance) && distance >= 0.0 && distance <= CREEPER_ESCAPE_DISTANCE;
    }

    public static Vec3 creeperEscapeDirection(Vec3 selfPos, Vec3 creeperPos) {
        if (selfPos == null || creeperPos == null) return Vec3.ZERO;
        Vec3 away = selfPos.subtract(creeperPos);
        return away.horizontalDistanceSqr() < 1.0E-6 ? Vec3.ZERO : new Vec3(away.x, 0.0, away.z).normalize();
    }

    public static Vec3 projectileDodgeDirection(Vec3 projectilePos, Vec3 selfPos, Vec3 motion) {
        if (projectilePos == null || selfPos == null || motion == null) return Vec3.ZERO;
        Vec3 toward = selfPos.subtract(projectilePos);
        Vec3 flatMotion = new Vec3(motion.x, 0.0, motion.z);
        if (toward.horizontalDistanceSqr() < 1.0E-6 || flatMotion.lengthSqr() < 1.0E-6) return Vec3.ZERO;
        Vec3 incoming = flatMotion.normalize();
        if (toward.normalize().dot(incoming) <= 0.0) return Vec3.ZERO;
        Vec3 perpendicular = new Vec3(-incoming.z, 0.0, incoming.x);
        return perpendicular.dot(toward) >= 0.0 ? perpendicular : perpendicular.scale(-1.0);
    }

    /** Return the local strafe sign for an incoming arrow/firework, or a thrown potion. */
    public static int dodgeSide(LivingEntity self, LivingEntity target, boolean potion) {
        if (self == null || target == null) return 0;
        List<Projectile> shots = self.level().getEntitiesOfClass(Projectile.class,
                self.getBoundingBox().inflate(16.0), shot -> shot.isAlive() && shot.getOwner() == target
                        && (potion ? shot instanceof ThrownPotion
                        : shot instanceof AbstractArrow || shot instanceof FireworkRocketEntity));
        for (Projectile shot : shots) {
            Vec3 dodge = projectileDodgeDirection(shot.position(), self.position(), shot.getDeltaMovement());
            if (dodge.equals(Vec3.ZERO)) continue;
            Vec3 forward = target.position().subtract(self.position());
            Vec3 left = new Vec3(-forward.z, 0.0, forward.x);
            return dodge.dot(left) >= 0.0 ? 1 : -1;
        }
        return 0;
    }

    public static boolean rangedDrawing(LivingEntity target) {
        if (target == null || !target.isUsingItem()) return false;
        return target.getUseItem().getItem() instanceof BowItem
                || target.getUseItem().getItem() instanceof CrossbowItem;
    }

    public static boolean bowPreRaise(int drawTicks) {
        return drawTicks >= BOW_DRAW_TICKS;
    }

    public static boolean bowSprintCrit(boolean drawn, float fallDistance, float cooldown, boolean falling) {
        return drawn && CombatPvpPolicy.fallingCrit(fallDistance, cooldown, falling);
    }

    public static double endermanAimY(double minimumY) {
        return Double.isFinite(minimumY) ? minimumY + ENDERMAN_ANKLE_OFFSET : Double.NaN;
    }

    public static boolean preferHeadroomCover(int headroomBlocks) {
        return headroomBlocks == 2;
    }

    public static boolean heavyStrike(double distance, boolean cooldownReady) {
        return cooldownReady && Double.isFinite(distance) && distance >= 0.0 && distance <= HEAVY_STRIKE_RANGE;
    }

    /** Start kiting inside the boundary; the destination is outside HEAVY_KITE_RANGE. */
    public static boolean heavyKite(double distance, boolean cooldownReady) {
        return !cooldownReady && Double.isFinite(distance) && distance >= 0.0 && distance <= HEAVY_KITE_RANGE;
    }

    public static boolean ravagerKite(double distance, boolean cooldownReady) {
        return !cooldownReady && Double.isFinite(distance) && distance >= 0.0 && distance <= RAVAGER_KITE_RANGE;
    }

    public static boolean shieldChargingMob(boolean vexOrPhantomCharging) {
        return vexOrPhantomCharging;
    }

    public static boolean chargingMob(LivingEntity attacker, Vec3 selfPos) {
        if (attacker == null || selfPos == null) return false;
        boolean charging = attacker instanceof Vex vex ? vex.isCharging()
                : attacker instanceof Phantom && attacker.getDeltaMovement().dot(selfPos.subtract(attacker.position())) > 0.0;
        return shieldChargingMob(charging);
    }

    public static boolean preRaiseSignal(LivingEntity attacker, Vec3 selfPos) {
        if (attacker == null || selfPos == null) return false;
        if (CombatShieldPolicy.isEnemyWindup(attacker, selfPos)) return true;
        if (rangedDrawing(attacker) && bowPreRaise(attacker.getTicksUsingItem())) return true;
        return chargingMob(attacker, selfPos);
    }

    public static boolean witchDrinkingRush(boolean drinking) {
        return drinking;
    }

    public static boolean healingPotion(ItemStack stack) {
        return stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
                .potion().map(potion -> potion.is(Potions.HEALING)).orElse(false);
    }

    public static boolean sweepingEdgeFunnel(int meleeMobCount) {
        return meleeMobCount >= SWEEP_MOB_COUNT;
    }

    public static boolean oneBlockFunnel(double gapWidth) {
        return Double.isFinite(gapWidth) && Math.abs(gapWidth - FUNNEL_GAP_WIDTH) < 0.0001;
    }
}
