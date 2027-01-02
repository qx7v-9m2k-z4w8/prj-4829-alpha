package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Read-only terrain-aware sector selection for combat movement. */
public final class CombatMovementPlanner {
    public static final int SECTORS = 8;
    public static final double SCAN_RADIUS = 16.0;
    public static final float LOW_HEALTH = 7.0F;
    public static final double KITE_DISTANCE = 2.4, SPRINT_JUMP_MIN_DISTANCE = 3.0, SPRINT_JUMP_MAX_DISTANCE = 5.5;
    public static final double CRITICAL_APPROACH_MIN_DISTANCE = 2.7;
    public static final double REACTIVE_RANGE = 5.0, REACTIVE_MARGIN = 0.2, REAR_PROBE_DISTANCE = 1.2, REPATH_DISTANCE = 7.0;
    public static final double COVER_PEEK_DISTANCE = 1.5, ESCAPE_PROBE_DISTANCE = 2.5;

    /** Full 3D distance keeps vertical movement inside the universal reach calculation. */
    public static double distance3D(Vec3 from, Vec3 to) {
        if (from == null || to == null) return Double.NaN;
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static boolean shouldKite(double distance, boolean cooldownReady) {
        return Double.isFinite(distance) && distance <= KITE_DISTANCE && !cooldownReady;
    }

    public static double reactiveSpacing(double reach) {
        return Double.isFinite(reach) ? Math.max(0.5, reach - REACTIVE_MARGIN) : Double.NaN;
    }

    public static boolean shouldReactWithin(double distance) {
        return Double.isFinite(distance) && distance <= REACTIVE_RANGE;
    }

    public static boolean shouldReactiveKite(double distance, double desired, boolean cooldownReady) {
        return shouldReactWithin(distance) && Double.isFinite(desired) && distance < desired && !cooldownReady;
    }

    public static boolean shouldSprintJump(double distance, boolean grounded) {
        return grounded && Double.isFinite(distance) && distance >= SPRINT_JUMP_MIN_DISTANCE && distance <= SPRINT_JUMP_MAX_DISTANCE;
    }

    public static boolean shouldCriticalApproach(double distance, boolean grounded) {
        return grounded && Double.isFinite(distance) && distance > CRITICAL_APPROACH_MIN_DISTANCE;
    }

    /** Preserve tactics decisions while making PvP approach, strafe and backpedal inputs full amplitude. */
    public static void normalizePvpInputs(CompanionPlayer self, LivingEntity target, double distance, double desired) {
        if (self == null || !(target instanceof Player)) return;
        if (self.xxa != 0.0F) self.xxa = Math.copySign(1.0F, self.xxa);
        if (self.zza > 0.0F && shouldCriticalApproach(distance, self.onGround())) { self.setJumping(true); self.setSprinting(true); }
        if (distance < desired && self.zza == 0.0F) self.zza = -0.85F;
    }

    public static boolean jumpingAirborne(boolean onGround, double verticalVelocity) {
        return !onGround && Double.isFinite(verticalVelocity) && verticalVelocity >= 0.0;
    }

    /** Select the safest open sector; if all are unsafe, choose the lowest threat density. */
    public static int selectSector(double[] threat, int[] openness) {
        if (threat.length != SECTORS || openness.length != SECTORS) {
            throw new IllegalArgumentException("Exactly eight sectors are required");
        }
        int best = 0;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < SECTORS; i++) {
            double score = openness[i] * 20.0 - threat[i] * 10.0 - (openness[i] == 0 ? 1000.0 : 0.0);
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        return best;
    }

    public static int sector(Vec3 delta) {
        double angle = Math.atan2(delta.z, delta.x);
        if (angle < 0) angle += Math.PI * 2;
        return (int) ((angle + Math.PI / SECTORS) / (Math.PI * 2 / SECTORS)) % SECTORS;
    }

    public static Vec3 direction(int sector) {
        double angle = sector * Math.PI * 2 / SECTORS;
        return new Vec3(Math.cos(angle), 0, Math.sin(angle));
    }

    public static boolean lowHealth(float health) {
        return health > 0 && health <= LOW_HEALTH;
    }

    /** Complex targets use the same terrain/aquatic router as ordinary following. */
    public static boolean needs3D(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return false;
        boolean gap = gapBetween(self, target);
        return needs3D(self.distanceTo(target), target.getY() - self.getY(),
                self.isInWater() || target.isInWater(), self.horizontalCollision,
                self.hasLineOfSight(target), gap);
    }

    public static boolean needs3D(double distance, double dy, boolean water, boolean collision,
                                  boolean lineOfSight, boolean gap) {
        return distance > 4.5 || dy >= 1.0 || water || collision || !lineOfSight || gap;
    }

    private static boolean gapBetween(CompanionPlayer self, LivingEntity target) {
        if (!self.onGround() || !target.onGround()) return false;
        double dx = target.getX() - self.getX(), dz = target.getZ() - self.getZ();
        int steps = (int) Math.ceil(Math.hypot(dx, dz));
        for (int i = 1; i < steps; i++) {
            double t = i / (double) steps;
            BlockPos pos = BlockPos.containing(self.getX() + dx * t, self.getY(), self.getZ() + dz * t);
            BlockPos below = pos.below();
            if (self.level().getBlockState(below).getCollisionShape(self.level(), below).isEmpty()) return true;
        }
        return false;
    }

    /** Choose a nonzero perpendicular strafe when only one side has cover. */
    public static Vec3 coverPeekDirection(Vec3 forward, boolean leftOpen, boolean rightOpen) {
        if (forward == null || forward.horizontalDistanceSqr() < 1.0E-6) return Vec3.ZERO;
        Vec3 flat = new Vec3(forward.x, 0.0, forward.z).normalize();
        Vec3 left = rotateHorizontal(flat, 90.0), right = rotateHorizontal(flat, -90.0);
        if (leftOpen == rightOpen) return leftOpen ? left : Vec3.ZERO;
        return leftOpen ? left : right;
    }

    /** Rank eight 2.5-block probes by safe clearance first and attacker distance second. */
    public static Vec3 flankEscape(TerrainContext.Access access, Vec3 selfPos, Vec3 threatPos) {
        if (access == null || selfPos == null || threatPos == null) return Vec3.ZERO;
        double[] distances = new double[SECTORS];
        int[] clearance = new int[SECTORS];
        for (int sector = 0; sector < SECTORS; sector++) {
            Vec3 candidate = direction(sector);
            Vec3 probe = selfPos.add(candidate.scale(ESCAPE_PROBE_DISTANCE));
            if (!safePosition(access, BlockPos.containing(probe))) continue;
            distances[sector] = probe.distanceTo(threatPos);
            for (double step = 1.0; step <= ESCAPE_PROBE_DISTANCE; step++) {
                if (!safePosition(access, BlockPos.containing(selfPos.add(candidate.scale(step))))) break;
                clearance[sector]++;
            }
        }
        double[] threat = new double[SECTORS];
        for (int i = 0; i < SECTORS; i++) threat[i] = -distances[i];
        int best = selectSector(threat, clearance);
        return clearance[best] == 0 ? Vec3.ZERO : direction(best);
    }

    /** A safe probe needs support and two body-clear columns, rejecting pits and low dead-ends. */
    public static boolean safePosition(TerrainContext.Access access, BlockPos pos) {
        return TerrainContext.bodyClear(access, pos) && TerrainContext.canWalkOn(access, pos.below())
                && TerrainContext.bodyClear(access, pos.above());
    }

    /** Two or more zombies produce a seven-block retreat opposite their centroid. */
    public Vec3 centroidRepath(CompanionPlayer self, List<? extends LivingEntity> threats) {
        if (self == null || threats == null) return null;
        Vec3 centroid = Vec3.ZERO; int count = 0;
        for (LivingEntity mob : threats) if (mob instanceof Zombie && mob.isAlive() && self.distanceTo(mob) <= SCAN_RADIUS) {
            centroid = centroid.add(mob.position()); count++;
        }
        if (count < 2) return null;
        centroid = centroid.scale(1.0 / count);
        Vec3 away = self.position().subtract(centroid); away = new Vec3(away.x, 0.0, away.z);
        if (away.horizontalDistanceSqr() < 1.0E-6) return direction(0).scale(REPATH_DISTANCE);
        return away.normalize().scale(REPATH_DISTANCE);
    }

    public boolean hasMultipleZombies(List<? extends LivingEntity> threats) {
        return threats != null && threats.stream().filter(mob -> mob instanceof Zombie).count() >= 2;
    }

    /** Center rear, rear-left and rear-right probes, all at the same horizontal radius. */
    public static Vec3[] rearProbeDirections(Vec3 forward) {
        if (forward == null || forward.horizontalDistanceSqr() < 1.0E-6) return new Vec3[]{Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
        Vec3 behind = new Vec3(forward.x, 0.0, forward.z).normalize().scale(-1.0);
        return new Vec3[]{behind, rotateHorizontal(behind, 45.0), rotateHorizontal(behind, -45.0)};
    }

    public static Vec3 rotateHorizontal(Vec3 direction, double degrees) {
        double angle = Math.toRadians(degrees), cosine = Math.cos(angle), sine = Math.sin(angle);
        return new Vec3(direction.x * cosine - direction.z * sine, 0.0, direction.x * sine + direction.z * cosine);
    }

    public static boolean probeRear(CompanionPlayer self, TerrainContext.Access access, Vec3 direction) {
        return probeRear(self == null ? null : self.position(), access, direction);
    }

    public static boolean probeRear(Vec3 selfPos, TerrainContext.Access access, Vec3 direction) {
        return selfPos != null && access != null && direction != null
                && safePosition(access, BlockPos.containing(selfPos.add(direction.scale(REAR_PROBE_DISTANCE))));
    }

    /** Pure rear probe selection shared by combat loop tests and entity movement. */
    public static Vec3 chooseRearEscape(TerrainContext.Access access, Vec3 selfPos, Vec3 forward) {
        Vec3[] probes = rearProbeDirections(forward);
        if (access == null || selfPos == null || probes[0].equals(Vec3.ZERO)) return Vec3.ZERO;
        if (probeRear(selfPos, access, probes[0])) return Vec3.ZERO;
        boolean left = probeRear(selfPos, access, probes[1]), right = probeRear(selfPos, access, probes[2]);
        if (left == right) return left ? probes[1] : Vec3.ZERO;
        return left ? probes[1] : probes[2];
    }

    /** A blocked center rear triggers a sprinting move toward an open rear-side probe. */
    public Vec3 chooseRearEscape(CompanionPlayer self, LivingEntity target) {
        if (self == null || target == null) return Vec3.ZERO;
        return chooseRearEscape(new TerrainContext(self).access(), self.position(), target.position().subtract(self.position()));
    }

    /** Scan all radial sectors and return a unit escape direction, or ZERO when none is safe. */
    public Vec3 chooseEscape(CompanionPlayer self, List<? extends LivingEntity> threats) {
        Vec3 repath = centroidRepath(self, threats); if (repath != null) return repath;
        TerrainContext terrain = new TerrainContext(self);
        double[] threat = new double[SECTORS];
        int[] openness = new int[SECTORS];
        for (LivingEntity mob : threats) {
            if (mob == null || !mob.isAlive() || self.distanceTo(mob) > SCAN_RADIUS) continue;
            int sector = sector(mob.position().subtract(self.position()));
            threat[sector] += Math.max(0.1, SCAN_RADIUS - self.distanceTo(mob));
        }
        for (int i = 0; i < SECTORS; i++) openness[i] = openness(self, terrain.access(), i);
        int best = selectSector(threat, openness);
        return openness[best] == 0 ? Vec3.ZERO : direction(best);
    }

    private static int openness(CompanionPlayer self, TerrainContext.Access access, int sector) {
        int result = 0;
        Vec3 direction = direction(sector);
        for (int distance = 1; distance <= 3; distance++) {
            BlockPos pos = BlockPos.containing(self.position().add(direction.scale(distance)));
            if (!safePosition(access, pos)) break;
            result++;
        }
        return result;
    }
}
