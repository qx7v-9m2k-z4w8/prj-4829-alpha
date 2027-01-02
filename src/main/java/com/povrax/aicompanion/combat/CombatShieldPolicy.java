package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.FollowModule;
import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List; import java.util.Map; import java.util.UUID; import java.util.WeakHashMap;

/** Zero-tick, threat-only shield policy with immediate counter-strike lowering. */
public final class CombatShieldPolicy {
    public static final int WARMUP_TICKS = 0, WINDUP_PROXY_TICKS = 6, MIN_HOLD_TICKS = 0;
    public static final double PROXIMITY_RANGE = 4.2, PRE_RAISE_COOLDOWN = 0.85, COUNTER_COOLDOWN = 0.90;
    public static final double ALIGNMENT_COSINE = 0.0;
    public static final double STRIKE_RANGE = 2.8; public static final int PROJECTILE_TICKS = 15, SHIELD_LIMIT_TICKS = 10, INSTANT_PROJECTILE_TICKS = 3;

    private record ProjectileThreat(Projectile projectile, int impactTicks) { }
    private static final Map<CompanionPlayer, int[]> SHIELD_STATE = new WeakHashMap<>();

    private UUID attacker;
    private int warmupTicks;
    private boolean active;
    private UUID sessionAttacker;
    private int sessionHoldTicks;
    private boolean sessionActive;
    private boolean lowerLatch;

    public static boolean inProximity(double distance) {
        return Double.isFinite(distance) && distance <= PROXIMITY_RANGE;
    }

    public static boolean shouldPreRaise(float ownStrength, double distance, boolean enemySwinging,
                                         boolean enemyReadyWithinSix) {
        return inProximity(distance) && enemySwinging;
    }

    /** Melee swing/animation only; Witch and movement-only proxies never raise a shield. */
    public static boolean isEnemyWindup(LivingEntity attacker, Vec3 selfPos) {
        if (attacker == null || selfPos == null || attacker instanceof Witch) return false;
        return attacker.swinging || attacker.getAttackAnim(0.0F) > 0.0F;
    }

    /** Inclusive 90-degree view-vector test; zero-length vectors never align. */
    public static boolean isAligned(Vec3 view, Vec3 toAttacker) {
        if (view == null || toAttacker == null) return false;
        double lengths = view.length() * toAttacker.length();
        return Double.isFinite(lengths) && lengths > 1.0E-6
                && view.dot(toAttacker) / lengths >= ALIGNMENT_COSINE;
    }

    public static float aimYaw(Vec3 delta) {
        return delta == null ? Float.NaN : (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
    }

    public static float aimPitch(Vec3 delta) {
        if (delta == null) return Float.NaN;
        return (float) -Math.toDegrees(Math.atan2(delta.y, Math.max(1.0E-6, Math.hypot(delta.x, delta.z))));
    }

    public static boolean warmupReady(int ticks) {
        return ticks >= WARMUP_TICKS;
    }

    /** Counter-strike lowering remains available at or above 0.90 cooldown. */
    public static boolean shouldLower(float ownStrength, boolean counterStrike) {
        return counterStrike && ownStrength + 1.0E-6 >= COUNTER_COOLDOWN;
    }

    /** Returns true while a raise is requested; active remains true until the counter-strike rule fires. */
    public boolean tick(UUID id, boolean preRaise, boolean aligned, float ownStrength, boolean counterStrike) {
        if (id == null) { reset(); return false; }
        if (!id.equals(attacker)) { attacker = id; warmupTicks = 0; active = false; }
        if (shouldLower(ownStrength, counterStrike)) { active = false; warmupTicks = 0; return false; }
        if (!preRaise || !aligned) { warmupTicks = 0; active = false; return false; }
        if (active) return true;
        warmupTicks = Math.min(WARMUP_TICKS, warmupTicks + 1);
        if (!warmupReady(warmupTicks)) return false;
        active = true;
        return true;
    }

    /** Zero-tick melee/projectile session; hurt/magic, block and counter-strike lower immediately. */
    public boolean tickSession(UUID id, boolean preRaise, boolean aligned, float ownStrength,
                               boolean counterStrike, boolean incoming, boolean hurt,
                               boolean blocked, boolean cancelled) {
        if (cancelled || id == null) { resetSession(); lowerLatch = false; return false; }
        if (!id.equals(sessionAttacker)) {
            if (sessionAttacker != null) lowerLatch = false;
            resetSession();
            sessionAttacker = id;
        }
        if (hurt || blocked || shouldLower(ownStrength, counterStrike)) {
            lowerLatch = true;
            resetSession();
            return false;
        }
        if (lowerLatch) {
            if (!preRaise && !incoming) lowerLatch = false;
            else return false;
        }
        if (sessionActive) {
            if (!(preRaise || incoming) || !aligned) { resetSession(); return false; }
            sessionHoldTicks++;
            return true;
        }
        if ((!preRaise && !incoming) || !aligned) { warmupTicks = 0; return false; }
        warmupTicks = Math.min(WARMUP_TICKS, warmupTicks + 1);
        if (warmupTicks < WARMUP_TICKS) return false;
        sessionActive = true;
        active = true;
        sessionHoldTicks = 1;
        return true;
    }

    public boolean isSessionActive() { return sessionActive; }
    public int sessionHoldTicks() { return sessionHoldTicks; }

    private void resetSession() {
        sessionAttacker = null;
        sessionHoldTicks = 0;
        sessionActive = false;
        warmupTicks = 0;
        active = false;
    }

    public boolean isActive() { return active; }
    public int warmupTicks() { return warmupTicks; }
    public void reset() { attacker = null; warmupTicks = 0; active = false; lowerLatch = false; resetSession(); }

    /** Runtime hook: true means shield/dodge owns this tick and combat movement must yield. */
    public static boolean tickCombat(CompanionPlayer self, LivingEntity attacker) {
        if (self == null || !self.isAlive()) return false;
        if (self.getBlackboard().state == CompanionBlackboard.Attitude.PASSIVE || self.getBlackboard().playerState == CompanionBlackboard.Attitude.PASSIVE) {
            lowerShield(self); return false;
        }
        boolean shielding = isShield(self); if (!shielding) SHIELD_STATE.remove(self);
        if (self.isUsingItem() && !shielding) return false;
        int damage = shielding ? self.getUseItem().getDamageValue() : -1, ticks = shielding ? self.getTicksUsingItem() : -1;
        int[] previous = shielding ? SHIELD_STATE.put(self, new int[]{damage, ticks, self.invulnerableTime}) : null;
        boolean impact = shielding && previous != null && (damage > previous[0] || ticks < previous[1] || self.invulnerableTime > previous[2]);
        if (shielding && (self.hurtTime > 0 || impact || ticks >= SHIELD_LIMIT_TICKS)) { lowerShield(self); return false; }
        boolean melee = meleeThreat(self, attacker);
        ProjectileThreat projectile = projectileThreat(self);
        if (shielding && (melee || projectile != null)) return true; if (shielding) { lowerShield(self); return false; }
        if (melee && startShield(self)) { FollowModule.clearInputs(self); return true; }
        if (projectile == null) return false;
        int side = dodgeSide(self, projectile.projectile);
        if (projectile.impactTicks > INSTANT_PROJECTILE_TICKS && side != 0) { dodge(self, projectile.projectile, side); return true; }
        if (startShield(self)) { FollowModule.clearInputs(self); return true; }
        if (side != 0) { dodge(self, projectile.projectile, side); return true; }
        return false;
    }
    private static boolean meleeThreat(CompanionPlayer self, LivingEntity attacker) {
        if (attacker == null || !attacker.isAlive() || attacker instanceof Witch) return false;
        double distance = CombatDefenseAndWeapon.attackDistance(self, attacker);
        return distance <= STRIKE_RANGE && isAligned(self.getLookAngle(), attacker.getEyePosition().subtract(self.getEyePosition()))
                && (attacker.swinging || attacker.getAttackAnim(0.0F) > 0.0F
                || CombatMobTacticsPolicy.chargingMob(attacker, self.position()));
    }

    private static boolean startShield(CompanionPlayer self) {
        InteractionHand hand = CombatDefenseAndWeapon.shieldHand(self);
        if (hand == null || self.isUsingItem()) return false;
        if (hand == InteractionHand.OFF_HAND) self.startUsingItem(InteractionHand.OFF_HAND);
        else self.startUsingItem(hand);
        return self.isUsingItem();
    }

    private static boolean isShield(CompanionPlayer self) {
        return self != null && self.isUsingItem() && self.getUseItem().getItem() instanceof ShieldItem;
    }

    private static void lowerShield(CompanionPlayer self) { if (isShield(self)) self.stopUsingItem(); SHIELD_STATE.remove(self); }
    public static int activeHoldTicks(CompanionPlayer self) { return isShield(self) ? self.getTicksUsingItem() : 0; }

    private static ProjectileThreat projectileThreat(CompanionPlayer self) {
        List<Projectile> shots = self.level().getEntitiesOfClass(Projectile.class, self.getBoundingBox().inflate(16.0),
                shot -> shot.isAlive() && shot.getOwner() != self
                        && (shot instanceof AbstractArrow || shot instanceof FireworkRocketEntity));
        ProjectileThreat best = null;
        for (Projectile shot : shots) {
            int impact = impactTicks(self.getBoundingBox(), shot.position(), shot.getDeltaMovement());
            if (impact > 0 && (best == null || impact < best.impactTicks)) best = new ProjectileThreat(shot, impact);
        }
        return best;
    }

    /** Tests each tick's complete flight segment, not just its endpoint, against the companion AABB. */
    public static int impactTicks(AABB box, Vec3 start, Vec3 velocity) {
        if (box == null || start == null || velocity == null || velocity.lengthSqr() < 1.0E-6) return -1;
        for (int tick = 1; tick <= PROJECTILE_TICKS; tick++) {
            if (segmentIntersectsAabb(start.add(velocity.scale(tick - 1)), start.add(velocity.scale(tick)), box)) return tick;
        }
        return -1;
    }

    /** Slab intersection keeps fast arrows from skipping through the AABB between ticks. */
    public static boolean segmentIntersectsAabb(Vec3 from, Vec3 to, AABB box) {
        if (from == null || to == null || box == null) return false;
        double[] p = {from.x, from.y, from.z}, d = {to.x - from.x, to.y - from.y, to.z - from.z};
        double[] min = {box.minX, box.minY, box.minZ}, max = {box.maxX, box.maxY, box.maxZ};
        double enter = 0.0, exit = 1.0;
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(d[axis]) < 1.0E-9) {
                if (p[axis] < min[axis] || p[axis] > max[axis]) return false;
                continue;
            }
            double a = (min[axis] - p[axis]) / d[axis], b = (max[axis] - p[axis]) / d[axis];
            if (a > b) { double swap = a; a = b; b = swap; }
            enter = Math.max(enter, a); exit = Math.min(exit, b);
            if (enter > exit) return false;
        }
        return true;
    }

    private static int dodgeSide(CompanionPlayer self, Projectile shot) {
        Vec3 motion = shot.getDeltaMovement(), flat = new Vec3(motion.x, 0.0, motion.z);
        if (flat.lengthSqr() < 1.0E-6) return 0;
        Vec3 left = new Vec3(-flat.z, 0.0, flat.x).normalize();
        int preferred = left.dot(self.position().subtract(shot.position())) >= 0.0 ? 1 : -1;
        if (sideOpen(self, left.scale(preferred))) return preferred;
        return sideOpen(self, left.scale(-preferred)) ? -preferred : 0;
    }

    private static boolean sideOpen(CompanionPlayer self, Vec3 direction) {
        TerrainContext.Access access = new TerrainContext(self).access();
        for (int step = 1; step <= 2; step++) {
            if (!CombatMovementPlanner.safePosition(access, BlockPos.containing(self.position().add(direction.scale(step))))) return false;
        }
        return true;
    }

    private static void dodge(CompanionPlayer self, Projectile shot, int side) {
        FollowModule.face(self, shot.getDeltaMovement());
        FollowModule.clearInputs(self);
        self.xxa = side * 1.0F; self.zza = 0.0F; self.setSprinting(true);
    }
}
