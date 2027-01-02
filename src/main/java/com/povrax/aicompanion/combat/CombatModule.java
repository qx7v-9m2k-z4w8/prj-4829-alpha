package com.povrax.aicompanion.combat;
import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionModule;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.core.CompanionStance;
import com.povrax.aicompanion.navigation.FollowModule;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
/** Priority-8 combat controller; navigation classes remain read-only dependencies. */
public final class CombatModule implements CompanionModule {
    private final CombatDefenseAndWeapon defense = new CombatDefenseAndWeapon();
    private final CombatMovementPlanner planner = new CombatMovementPlanner();
    private final CombatTacticsController tactics = new CombatTacticsController();
    private final FollowModule navigation = new FollowModule();
    private int wTapTicks;
    @Override
    public int priority() { return 8; }
    @Override
    public void tick(CompanionBlackboard board, CompanionPlayer self) {
        if (!board.alive) return;
        LivingEntity target = selectTarget(board, self);
        if (target == null || !validTarget(board, self, target)) {
            if (self.hurtTime > 0 && self.getLastHurtByMob() != null) lookAt(self, self.getLastHurtByMob()); if (CombatShieldPolicy.tickCombat(self, null)) return;
            if (board.busyWithCombat || board.combatTarget != null) {
                CompanionStance.endCombat(board, self);
                FollowModule.clearInputs(self);
            }
            CombatDebugLogger.scan(self, board, "no-valid-target", CombatShieldPolicy.activeHoldTicks(self));
            return;
        }
        CompanionStance.combat(board, self, target);
        board.combatTarget = target;
        board.busyWithCombat = true;
        LivingEntity attacker = nearestAttacker(self, target);
        lookAt(self, self.hurtTime > 0 && attacker != null ? attacker : target);
        double distance = CombatDefenseAndWeapon.attackDistance(self, target);
        double desired = planner.reactiveSpacing(CombatDefenseAndWeapon.inspect(self).reach());
        float ownStrength = self.getAttackStrengthScale(0.5F);
        boolean criticalFall = !self.onGround() && self.getDeltaMovement().y < 0.0 && self.fallDistance > 0.0;
        boolean attackNow = !CombatDefenseAndWeapon.isConsumingFood(self) && CombatDefenseAndWeapon.canAttack(self, target);
        if (!attackNow && attacker != null && CombatShieldPolicy.inProximity(CombatDefenseAndWeapon.attackDistance(self, attacker))) lookAt(self, attacker);
        if (CombatShieldPolicy.tickCombat(self, attacker == null ? target : attacker)) { wTapTicks = 0; return; }
        if (wTap(self, target)) { log(self, target, board, "W_TAP", "two-tick-post-hit-sprint-reset"); return; }
        if (attackNow) {
            self.attack(target); self.swing(InteractionHand.MAIN_HAND, true); wTapTicks = 2; self.setSprinting(false);
            log(self, target, board, criticalFall ? "AIR_CRITICAL_STRIKE" : "MAX_REACH_STRIKE",
                    criticalFall ? "downward-airborne-fall" : "0.90-cooldown-facing-LOS-reach");
            return;
        }
        Vec3 repath = planner.centroidRepath(self, threats(self, target));
        if (repath != null) {
            sectorEscape(self, repath); self.setSprinting(true);
            log(self, target, board, "MULTI_ZOMBIE_REPATH", "seven-blocks-opposite-centroid");
            return;
        }
        if (CombatMovementPlanner.lowHealth(self.getHealth())) {
            retreatOrKite(board, self, target, distance, desired);
            return;
        }
        if (attacker != null && defense.shouldRaiseShield(self, attacker)) {
            FollowModule.clearInputs(self);
            log(self, target, board, "SHIELD_BLOCK", "shield-ready-and-in-range");
            return;
        }
        boolean cooldownReady = CombatDefenseAndWeapon.attackCooldownReady(ownStrength);
        if (CombatMovementPlanner.shouldReactiveKite(distance, desired, cooldownReady)) {
            kite(board, self, target);
            log(self, target, board, "KITE_COOLDOWN", "within-2.4-blocks-during-cooldown");
            return;
        }
        if (distance > CombatMovementPlanner.REACTIVE_RANGE && CombatMovementPlanner.needs3D(self, target)
                && !CombatMovementPlanner.jumpingAirborne(target.onGround(), target.getDeltaMovement().y)) {
            navigation.tickCombat(board, self, target);
            log(self, target, board, "3D_CHASE_NAV", "route-combatTarget-through-terrain-or-aquatic");
            return;
        }
        if (tactics.tick(self, target)) {
            CombatMovementPlanner.normalizePvpInputs(self, target, distance, desired);
            log(self, target, board, "TACTICS_DELEGATE", "pvp-or-mob-specific-movement");
            return;
        }
        if (distance > desired) {
            approach(self, target);
            log(self, target, board, "ENGAGE_APPROACH", "advance-to-reach-minus-0.15");
        } else {
            strafe(self, target);
            log(self, target, board, "ENGAGE_STRAFE", "continuous-active-strafe");
        }
    }
    private void retreatOrKite(CompanionBlackboard board, CompanionPlayer self, LivingEntity target,
                               double distance, double desired) {
        if (distance < desired) {
            Vec3 rearEscape = planner.chooseRearEscape(self, target);
            if (!rearEscape.equals(Vec3.ZERO)) {
                sectorEscape(self, rearEscape); self.setSprinting(true);
                log(self, target, board, "REAR_WALL_STRAFE", "center-rear-blocked-use-open-45-degree-side");
                return;
            }
            FollowModule.face(self, target.position().subtract(self.position()));
            FollowModule.walk(self, false, false);
            self.zza = target instanceof Player ? -0.85F : -0.65F; self.setSprinting(false);
            log(self, target, board, "KITE_BACKPEDAL", "low-HP-close-range-backpedal");
            return;
        }
        Vec3 escape = planner.chooseEscape(self, threats(self, target));
        if (!escape.equals(Vec3.ZERO)) {
            sectorEscape(self, escape);
            log(self, target, board, "LOW_HP_RETREAT", "health-at-or-below-7.0-safe-sector");
        } else {
            FollowModule.clearInputs(self);
            log(self, target, board, "LOW_HP_RETREAT", "health-at-or-below-7.0-no-safe-sector");
        }
    }
    private static LivingEntity selectTarget(CompanionBlackboard board, CompanionPlayer self) {
        LivingEntity forced = board.forcedAttackTarget;
        if (forced != null) {
            if (forced.isAlive() && !forced.isRemoved() && forced.level() == self.level()) return forced;
            board.stopCombat();
            return null;
        }
        LivingEntity current = board.combatTarget;
        if (current != null && validTarget(board, self, current)
                && (board.state != CompanionBlackboard.Attitude.PASSIVE
                || board.playerState != CompanionBlackboard.Attitude.PASSIVE)
                && !(board.playerState == CompanionBlackboard.Attitude.AGGRESSIVE && current instanceof Player)) return current;
        if (board.playerState == CompanionBlackboard.Attitude.AGGRESSIVE) {
            LivingEntity player = nearestPlayer(self, 16);
            if (player != null) return player;
        }
        if (board.state == CompanionBlackboard.Attitude.AGGRESSIVE) {
            LivingEntity hostile = nearestHostile(self, 16);
            if (hostile != null) return hostile;
        }
        if (board.state == CompanionBlackboard.Attitude.NEUTRAL) {
            LivingEntity attacker = self.getLastHurtByMob();
            if (validTarget(board, self, attacker) && attacker.distanceTo(self) <= 16) return attacker;
        }
        if (board.playerState == CompanionBlackboard.Attitude.AGGRESSIVE) return nearestPlayer(self, 16);
        return null;
    }
    private static boolean validTarget(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) {
        if (target == null || target == self || !target.isAlive() || target.isRemoved()
                || target.level() != self.level()) return false;
        if (target instanceof Player player && player.getUUID().equals(board.ownerUuid)
                && board.forcedAttackTarget != target) return false;
        return true;
    }
    private static LivingEntity nearestAttacker(CompanionPlayer self, LivingEntity target) {
        LivingEntity nearest = nearestMobThreat(self, CombatShieldPolicy.PROXIMITY_RANGE);
        LivingEntity last = self.getLastHurtByMob();
        if (nearest == null && validTarget(self.getBlackboard(), self, last)) nearest = last;
        if (nearest == null && target != null && CombatDefenseAndWeapon.attackDistance(self, target) <= CombatShieldPolicy.PROXIMITY_RANGE) return target;
        return nearest;
    }
    private static Monster nearestHostile(CompanionPlayer self, double radius) {
        Monster nearest = null;
        double best = radius * radius;
        for (Mob mob : hostileMobs(self, radius)) {
            if (!(mob instanceof Monster monster)) continue;
            double distance = mob.distanceToSqr(self);
            if (distance < best) {
                nearest = monster;
                best = distance;
            }
        }
        return nearest;
    }
    private static Mob nearestMobThreat(CompanionPlayer self, double radius) {
        Mob nearest = null;
        double best = radius * radius;
        for (Mob mob : hostileMobs(self, radius)) {
            double distance = mob.distanceToSqr(self);
            if (distance < best) {
                nearest = mob;
                best = distance;
            }
        }
        return nearest;
    }
    private static ServerPlayer nearestPlayer(CompanionPlayer self, double radius) {
        ServerPlayer selected = null;
        float lowestHealth = Float.MAX_VALUE;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : self.getServer().getPlayerList().getPlayers()) {
            if (player == self || player instanceof CompanionPlayer
                    || player.getUUID().equals(self.getBlackboard().ownerUuid)
                    || self.getBlackboard().attitudeToward(player) != CompanionBlackboard.Attitude.AGGRESSIVE) continue;
            double distance = player.distanceToSqr(self);
            if (distance >= radius * radius || !validTarget(self.getBlackboard(), self, player)) continue;
            float health = player.getHealth();
            if (selected == null || playerPriority(health, distance, lowestHealth, best)) {
                selected = player;
                lowestHealth = health;
                best = distance;
            }
        }
        return selected;
    }
    static boolean playerPriority(float health, double distance, float otherHealth, double otherDistance) { int comparison = Float.compare(health, otherHealth); return comparison < 0 || comparison == 0 && distance < otherDistance; }
    private static List<Mob> hostileMobs(CompanionPlayer self, double radius) {
        double radiusSquared = radius * radius;
        return self.level().getEntitiesOfClass(Mob.class, self.getBoundingBox().inflate(radius),
                mob -> mob.isAlive() && mob.distanceToSqr(self) <= radiusSquared);
    }
    private static List<LivingEntity> threats(CompanionPlayer self, LivingEntity target) {
        List<LivingEntity> result = new ArrayList<>(hostileMobs(self, CombatMovementPlanner.SCAN_RADIUS));
        if (target != null && target.isAlive()) result.add(target);
        return result;
    }
    private static void approach(CompanionPlayer self, LivingEntity target) {
        FollowModule.face(self, target.position().subtract(self.position()));
        double distance = CombatDefenseAndWeapon.attackDistance(self, target);
        boolean critical = target instanceof Player && CombatMovementPlanner.shouldCriticalApproach(distance, self.onGround());
        FollowModule.walk(self, target instanceof Player ? critical : CombatMovementPlanner.shouldSprintJump(distance, self.onGround()), target instanceof Player ? critical : true);
    }
    private void kite(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) {
        Vec3 rearEscape = planner.chooseRearEscape(self, target);
        if (!rearEscape.equals(Vec3.ZERO)) {
            sectorEscape(self, rearEscape); self.setSprinting(true);
            log(self, target, board, "REAR_WALL_STRAFE", "center-rear-blocked-use-open-45-degree-side");
            return;
        }
        FollowModule.face(self, target.position().subtract(self.position()));
        FollowModule.clearInputs(self);
        self.zza = target instanceof Player ? -0.85F : -0.65F; self.setSprinting(false);
    }
    private boolean wTap(CompanionPlayer self, LivingEntity target) { if (wTapTicks <= 0) return false; wTapTicks--; if (target instanceof Player && CombatMovementPlanner.shouldCriticalApproach(CombatDefenseAndWeapon.attackDistance(self, target), self.onGround())) approach(self, target); else { FollowModule.clearInputs(self); self.zza = 1.0F; self.setSprinting(false); } return true; }
    private void strafe(CompanionPlayer self, LivingEntity target) { Vec3 escape = planner.chooseEscape(self, threats(self, target)); FollowModule.face(self, target.position().subtract(self.position())); FollowModule.walk(self, false, false); if (target instanceof Player) { self.xxa = escape.x >= 0.0 ? 1.0F : -1.0F; self.zza = -0.85F; } else { self.xxa = escape.x >= 0.0 ? 0.85F : -0.85F; self.zza = 0.0F; } }
    private static void sectorEscape(CompanionPlayer self, Vec3 direction) { move(self, direction); self.setJumping(true); }
    private static void move(CompanionPlayer self, Vec3 direction) {
        FollowModule.face(self, direction);
        FollowModule.walk(self, false, true);
    }
    private static void lookAt(CompanionPlayer self, LivingEntity target) {
        Vec3 delta = CombatHitboxAim.aimPoint(self, target).subtract(self.getEyePosition());
        float yaw = CombatShieldPolicy.aimYaw(delta); self.setYRot(yaw); self.yBodyRot = yaw; self.yHeadRot = yaw;
        self.setXRot(CombatShieldPolicy.aimPitch(delta));
    }
    private void log(CompanionPlayer self, LivingEntity target, CompanionBlackboard board,
                     String branch, String reason) {
        CombatDebugLogger.tick(self, target, board, branch, reason, CombatShieldPolicy.activeHoldTicks(self));
    }
}
