package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionDebugEvents;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.DebugLogger;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

/** Dedicated file telemetry plus the common server-to-HUD debug event stream. */
public final class CombatDebugLogger {
    private static final double SCAN_RADIUS = 16.0;
    private static String lastBranch = "", lastTarget = "", lastReason = "";

    static {
        DebugLogger.initializeXray();
    }

    private CombatDebugLogger() {
    }

    /** Emit an X-ray sample every combat/scan tick and a decision on a branch/target change. */
    public static synchronized void tick(CompanionPlayer self, LivingEntity target,
                                         CompanionBlackboard board, String branch, String reason) {
        tick(self, target, board, branch, reason, 0);
    }

    public static synchronized void tick(CompanionPlayer self, LivingEntity target,
                                         CompanionBlackboard board, String branch, String reason,
                                         int shieldHoldTicks) {
        String targetId = target == null ? "none" : target.getUUID().toString();
        String message = format(self, target, board, branch, reason, shieldHoldTicks);
        emit("COMBAT_XRAY", "[COMBAT_XRAY]", message);
        if (!branch.equals(lastBranch) || !targetId.equals(lastTarget) || !reason.equals(lastReason)) {
            emit("COMBAT_DECISION", "[COMBAT_DECISION]", message);
            lastBranch = branch;
            lastTarget = targetId;
            lastReason = reason;
        }
        if (self != null) {
            targetScan(self, board, target);
            emit("COMBAT_STEP_XRAY", "[COMBAT_STEP_XRAY]", combatStep(self, shieldHoldTicks));
            tactic(self);
        }
    }

    public static synchronized void scan(CompanionPlayer self, CompanionBlackboard board, String reason) {
        scan(self, board, reason, 0);
    }

    public static synchronized void scan(CompanionPlayer self, CompanionBlackboard board, String reason,
                                         int shieldHoldTicks) {
        tick(self, null, board, "SCAN_TARGETS", reason, shieldHoldTicks);
    }

    public static String format(CompanionPlayer self, LivingEntity target, CompanionBlackboard board,
                                String branch, String reason) {
        return format(self, target, board, branch, reason, 0);
    }

    public static String format(CompanionPlayer self, LivingEntity target, CompanionBlackboard board,
                                String branch, String reason, int shieldHoldTicks) {
        double distance = target == null || self == null ? Double.NaN : CombatDefenseAndWeapon.attackDistance(self, target);
        float health = target == null ? Float.NaN : target.getHealth();
        float cooldown = self == null ? Float.NaN : self.getAttackStrengthScale(0.5F);
        float yawDelta = self == null || target == null ? Float.NaN : CombatDefenseAndWeapon.yawDelta(self, target);
        String attitude = board == null ? "none" : board.state + "/" + board.playerState;
        String stance = stance(board);
        String block = self == null ? "unknown" : self.horizontalCollision ? "horizontal-collision" : "none";
        String inputs = self == null ? "zza=NaN,xxa=NaN,yya=NaN,jump=false,sprint=false,shift=false"
                : "zza=" + self.zza + ",xxa=" + self.xxa + ",yya=" + self.yya + ",jump=" + self.companionJumping()
                + ",sprint=" + self.isSprinting() + ",shift=" + self.isShiftKeyDown();
        return String.format(Locale.ROOT,
                "xyz=%.3f,%.3f,%.3f yaw=%.2f pitch=%.2f target=%s hp=%.2f health=%.2f distance=%.3f "
                        + "attitude=%s stance=%s decision=%s branch=%s stall=%s block=%s cooldown=%.3f "
                        + "cooldownPct=%.1f%% shieldHoldTicks=%d yawDelta=%.2f %s reason=%s",
                self == null ? Double.NaN : self.getX(), self == null ? Double.NaN : self.getY(),
                self == null ? Double.NaN : self.getZ(), self == null ? Float.NaN : self.getYRot(),
                self == null ? Float.NaN : self.getXRot(), target == null ? "none" : target.getName().getString(),
                health, health, distance, attitude, stance, branch, branch, reason, block, cooldown,
                cooldown * 100.0F, shieldHoldTicks, yawDelta, inputs, reason);
    }

    /** Record the combat values observable from the player without adding another attack path. */
    public static String combatStep(CompanionPlayer self, int shieldHoldTicks) {
        if (self == null) return "weapon=none cooldownPct=NaN% critReady=false wTapTicks=0 strafeDir=0 "
                + "shieldActive=false shieldHoldTicks=" + shieldHoldTicks + " swingSent=false";
        float cooldown = self.getAttackStrengthScale(0.5F);
        boolean shield = self.isUsingItem() && self.getUseItem().getItem() instanceof ShieldItem;
        int wTap = self.zza == 1.0F && !self.isSprinting() ? 1 : 0;
        int strafe = self.xxa > 0.0F ? 1 : self.xxa < 0.0F ? -1 : 0;
        boolean swing = self.getAttackAnim(0.0F) > 0.0F;
        return String.format(Locale.ROOT,
                "weapon=%s cooldownPct=%.1f%% critReady=%s wTapTicks=%d strafeDir=%d shieldActive=%s "
                        + "shieldHoldTicks=%d swingSent=%s", self.getMainHandItem().getItem(), cooldown * 100.0F,
                cooldown >= 0.99F, wTap, strafe, shield, shieldHoldTicks, swing);
    }

    private static void targetScan(CompanionPlayer self, CompanionBlackboard board, LivingEntity selected) {
        boolean found = false;
        List<LivingEntity> candidates = self.level().getEntitiesOfClass(LivingEntity.class,
                self.getBoundingBox().inflate(SCAN_RADIUS));
        for (LivingEntity candidate : candidates) {
            double distance = self.distanceTo(candidate);
            boolean los = self.hasLineOfSight(candidate);
            String message = String.format(Locale.ROOT,
                    "target=%s distance=%.3f attitude=%s los=%s stance=%s REJECT_REASON=%s",
                    candidate.getName().getString(), distance, attitude(board, candidate), los, stance(board),
                    rejection(self, board, candidate, selected, distance, los));
            emit("TARGET_SCAN_XRAY", "[TARGET_SCAN_XRAY]", message);
            found = true;
        }
        if (!found) emit("TARGET_SCAN_XRAY", "[TARGET_SCAN_XRAY]",
                "target=none distance=NaN attitude=none los=false stance=" + stance(board)
                        + " REJECT_REASON=NO_CANDIDATES");
    }

    private static String attitude(CompanionBlackboard board, LivingEntity candidate) {
        if (board == null) return "none";
        return candidate instanceof Player player ? board.attitudeToward(player).toString() : board.state.toString();
    }

    private static String rejection(CompanionPlayer self, CompanionBlackboard board, LivingEntity candidate,
                                    LivingEntity selected, double distance, boolean los) {
        if (candidate == self) return "SELF";
        if (!candidate.isAlive()) return "DEAD";
        if (board != null && (candidate == board.followTarget || board.ownerUuid != null
                && candidate.getUUID().equals(board.ownerUuid))) return "OWNER";
        if (!(candidate instanceof Monster) && !(candidate instanceof Player)) return "NOT_HOSTILE";
        if (distance > SCAN_RADIUS) return "OUT_OF_RANGE";
        if (!los) return "NO_LOS";
        return candidate == selected ? "NONE" : "NOT_SELECTED";
    }

    private static String stance(CompanionBlackboard board) {
        if (board == null) return "none";
        return board.combatStand ? "COMBAT" : board.sitting ? "SIT" : board.standingHold ? "STAND" : "FOLLOW";
    }

    /** Log every nearby projectile trajectory and every swelling Creeper on each combat tick. */
    private static void tactic(CompanionPlayer self) {
        boolean found = false;
        List<Projectile> projectiles = self.level().getEntitiesOfClass(Projectile.class,
                self.getBoundingBox().inflate(SCAN_RADIUS), projectile -> projectile.isAlive()
                        && projectile.getOwner() != self && (projectile instanceof AbstractArrow
                        || projectile instanceof ThrownPotion || projectile instanceof FireworkRocketEntity));
        for (Projectile projectile : projectiles) {
            Vec3 dodge = dodge(projectile, self);
            emit("TACTIC_XRAY", "[TACTIC_XRAY]", String.format(Locale.ROOT,
                    "kind=%s impactTicks=%d dodgeVec=%.3f,%.3f,%.3f pos=%.3f,%.3f,%.3f velocity=%.3f,%.3f,%.3f",
                    projectile.getType(), impactTicks(self, projectile), dodge.x, dodge.y, dodge.z,
                    projectile.getX(), projectile.getY(), projectile.getZ(), projectile.getDeltaMovement().x,
                    projectile.getDeltaMovement().y, projectile.getDeltaMovement().z));
            found = true;
        }
        for (Creeper creeper : self.level().getEntitiesOfClass(Creeper.class,
                self.getBoundingBox().inflate(SCAN_RADIUS))) {
            if (!creeper.isAlive() || creeper.getSwellDir() <= 0) continue;
            Vec3 away = self.position().subtract(creeper.position());
            Vec3 dodge = away.horizontalDistanceSqr() < 1.0E-6 ? Vec3.ZERO
                    : new Vec3(away.x, 0.0, away.z).normalize();
            emit("TACTIC_XRAY", "[TACTIC_XRAY]", String.format(Locale.ROOT,
                    "kind=creeper swellDir=%d impactTicks=-1 dodgeVec=%.3f,%.3f,%.3f",
                    creeper.getSwellDir(), dodge.x, dodge.y, dodge.z));
            found = true;
        }
        if (!found) emit("TACTIC_XRAY", "[TACTIC_XRAY]",
                "kind=none incoming=none creeperSwell=0 impactTicks=-1 dodgeVec=0.000,0.000,0.000");
    }

    private static int impactTicks(CompanionPlayer self, Projectile projectile) {
        Vec3 start = projectile.position(), velocity = projectile.getDeltaMovement();
        for (int tick = 1; tick <= 15; tick++) {
            if (self.getBoundingBox().contains(start.add(velocity.scale(tick)))) return tick;
        }
        return -1;
    }

    private static Vec3 dodge(Projectile projectile, CompanionPlayer self) {
        Vec3 motion = projectile.getDeltaMovement();
        Vec3 flat = new Vec3(motion.x, 0.0, motion.z);
        if (flat.lengthSqr() < 1.0E-6) return Vec3.ZERO;
        Vec3 side = new Vec3(-flat.z, 0.0, flat.x).normalize();
        Vec3 away = self.position().subtract(projectile.position());
        return side.dot(away) >= 0.0 ? side : side.scale(-1.0);
    }

    private static void emit(String source, String tag, String message) {
        try {
            CompanionDebugEvents.log(source, message);
        } catch (RuntimeException ignored) {
            // A HUD listener must not interrupt combat or the dedicated file path.
        }
        DebugLogger.writeXray(tag, message);
    }

    public static synchronized void reset() {
        DebugLogger.resetXray();
        lastBranch = "";
        lastTarget = "";
        lastReason = "";
    }
}
