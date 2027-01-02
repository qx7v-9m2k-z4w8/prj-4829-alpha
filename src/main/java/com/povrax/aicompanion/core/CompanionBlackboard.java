package com.povrax.aicompanion.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Per-companion shared state. Every {@link CompanionModule} reads and writes this board
 * instead of calling sibling modules, which prevents behaviour collisions.
 *
 * <p>One instance is owned by each {@link CompanionPlayer}.
 */
public final class CompanionBlackboard {

    public static final int KNOCKBACK_DURATION = 8;

    /** Viewer- and mob-relative attitude. */
    public enum Attitude { PASSIVE, NEUTRAL, AGGRESSIVE }

    // ---- Movement / follow ----
    /** The real player (or null) this companion is following. */
    public ServerPlayer followTarget = null;
    /** Minimum distance kept to the target — closer than this is forbidden (no overlap). */
    public double followDistance = 3.0;
    /** Detection and follow range. */
    public double followRange = 32.0;
    /** AI-requested swimming state preserved across vanilla entity-tick updates. */
    public boolean aiSwimming = false;
    /** Underwater standing target pose must override vanilla automatic swimming. */
    public boolean aiStandingUnderwater = false;
    /** Keeps the swimming pose while crossing a dry one-block-high route tunnel. */
    public boolean aiTunnelSwimming = false;
    /** Surface follow pose selected by the 3.8/5.5 block distance hysteresis. */
    public boolean aiSurfaceSwimming = false;
    /** Remaining ticks during which the selected surface pose must not change. */
    public int aiSurfacePoseLockTicks = 0;
    /** Whether the surface pose state has been initialized for this water session. */
    public boolean aiSurfacePoseInitialized = false;
    /** Whether a dry grounded exit target has selected the standing shore-exit state. */
    public boolean aiShoreExitActive = false;
    /** Low-air or Water Breathing surfacing suspends target following. */
    public boolean airSurfacing = false;
    /** Distinguishes Water Breathing interruption from low-air recovery hysteresis. */
    public boolean waterBreathingSurfacing = false;
    /** Limits only the active upward ascent/deep-dive/vertical-sprint travel path. */
    public boolean aiControlledAscent = false;
    /** Keeps the crouching magma stand lock out of normal surface/underwater travel caps. */
    public boolean aiMagmaLock = false;
    /** Direction of the active ascent input, used for current-voxel horizontal centering. */
    public Vec3 aiAscentDirection = Vec3.ZERO;
    /** Next open water node used for ceiling slide-out steering. */
    public BlockPos aiAscentTarget = null;

    // ---- Knockback physics ----
    /** Delta vector captured when vanilla knockback was applied; never reapplied every tick. */
    public Vec3 knockbackVelocity = Vec3.ZERO;
    /** Remaining ticks during which AI movement input must yield to vanilla physics. */
    public int knockbackTicks = 0;
    /** Shared air-controller ownership: only this controller may write yaw and air braking. */
    public boolean airLocked = false;
    public float airLockedYaw = 0.0F;

    public CompanionBehaviorState behavior = new CompanionBehaviorState(); // Follow/loot state
    /** Owner used for the unconditional passive exception. */
    public UUID ownerUuid;
    /** Attitude toward mobs; passive is the spawn default. */
    public Attitude state = Attitude.PASSIVE;
    /** Default attitude toward real players (kept separate from {@link #state}). */
    public Attitude playerState = Attitude.PASSIVE;
    /** Explicit viewer overrides; keys are player UUIDs. */
    public Map<UUID, Attitude> perPlayerAttitudes = new HashMap<>();
    /** Explicit attack order; ownership is never changed by this field. */
    public LivingEntity forcedAttackTarget = null;
    /** Active combat target, including automatically acquired threats. */
    public LivingEntity combatTarget = null;
    /** Player target whose viewer must see AGGRESSIVE while the forced attack is active. */
    public UUID forcedAttackViewer = null;
    /** When true the companion sits and the follow module pauses. */
    public boolean sitting = false;
    /** Upright stationary hold requested by /companion stand. */
    public boolean standingHold = false;
    /** Temporary upright combat pose; sitting remains latched for automatic re-sit. */
    public boolean combatStand = false;
    /** When true a combat module is engaged; follow must yield. */
    public boolean busyWithCombat = false;
    // ---- Lifecycle ----
    /** AI pipeline stops the instant this becomes false (death / removal). */
    public boolean alive = true;
    /** Immutable values of the fourteen state fields captured around each module tick. */
    public record Snapshot(ServerPlayer followTarget, boolean aiSwimming, boolean aiStandingUnderwater,
                           boolean aiTunnelSwimming, boolean aiSurfaceSwimming, int aiSurfacePoseLockTicks,
                           boolean aiSurfacePoseInitialized, boolean aiShoreExitActive, boolean airSurfacing,
                           boolean waterBreathingSurfacing, boolean aiControlledAscent, boolean aiMagmaLock,
                           Vec3 aiAscentDirection, BlockPos aiAscentTarget) {
    }
    public Snapshot snapshot() {
        return new Snapshot(followTarget, aiSwimming, aiStandingUnderwater, aiTunnelSwimming,
                aiSurfaceSwimming, aiSurfacePoseLockTicks, aiSurfacePoseInitialized, aiShoreExitActive,
                airSurfacing, waterBreathingSurfacing, aiControlledAscent, aiMagmaLock,
                aiAscentDirection, aiAscentTarget);
    }

    /** Return one stable record for each changed field, in declaration order. */
    public List<String> diff(Snapshot before, Snapshot after, String module) {
        List<String> changes = new ArrayList<>();
        compare(changes, module, "followTarget", before.followTarget, after.followTarget);
        compare(changes, module, "aiSwimming", before.aiSwimming, after.aiSwimming);
        compare(changes, module, "aiStandingUnderwater", before.aiStandingUnderwater, after.aiStandingUnderwater);
        compare(changes, module, "aiTunnelSwimming", before.aiTunnelSwimming, after.aiTunnelSwimming);
        compare(changes, module, "aiSurfaceSwimming", before.aiSurfaceSwimming, after.aiSurfaceSwimming);
        compare(changes, module, "aiSurfacePoseLockTicks", before.aiSurfacePoseLockTicks, after.aiSurfacePoseLockTicks);
        compare(changes, module, "aiSurfacePoseInitialized", before.aiSurfacePoseInitialized, after.aiSurfacePoseInitialized);
        compare(changes, module, "aiShoreExitActive", before.aiShoreExitActive, after.aiShoreExitActive);
        compare(changes, module, "airSurfacing", before.airSurfacing, after.airSurfacing);
        compare(changes, module, "waterBreathingSurfacing", before.waterBreathingSurfacing, after.waterBreathingSurfacing);
        compare(changes, module, "aiControlledAscent", before.aiControlledAscent, after.aiControlledAscent);
        compare(changes, module, "aiMagmaLock", before.aiMagmaLock, after.aiMagmaLock);
        compare(changes, module, "aiAscentDirection", before.aiAscentDirection, after.aiAscentDirection);
        compare(changes, module, "aiAscentTarget", before.aiAscentTarget, after.aiAscentTarget);
        return changes;
    }

    private static void compare(List<String> changes, String module, String field, Object oldValue, Object newValue) {
        if (!Objects.equals(oldValue, newValue)) {
            changes.add("[BLACKBOARD_DIFF] module=" + module + " " + field + ": "
                    + oldValue + " -> " + newValue);
        }
    }

    /** Resolve the viewer-relative attitude, including an active forced player target. */
    public Attitude attitudeToward(Player viewer) {
        if (viewer == null) return playerState;
        if (forcedAttackTarget != null && forcedAttackTarget.isAlive()
                && viewer.getUUID().equals(forcedAttackTarget.getUUID())) return Attitude.AGGRESSIVE;
        if (forcedAttackTarget != null && (!forcedAttackTarget.isAlive() || forcedAttackTarget.isRemoved())) tickAttitude();
        return attitudeToward(viewer.getUUID());
    }

    /** UUID form keeps attitude resolution deterministic and independently testable. */
    public Attitude attitudeToward(UUID viewer) {
        if (viewer == null) return playerState;
        if (viewer.equals(forcedAttackViewer)) return Attitude.AGGRESSIVE;
        if (viewer.equals(ownerUuid)) return Attitude.PASSIVE;
        Attitude override = perPlayerAttitudes.get(viewer);
        return override == null ? playerState : override;
    }

    /** The owner is never an automatic target; only an explicit attack order permits it. */
    public boolean friendlyFireAllowed(UUID viewer, boolean forced) {
        if (viewer == null) return false;
        if (viewer.equals(ownerUuid) && !forced) return false;
        return forced || attitudeToward(viewer) != Attitude.PASSIVE;
    }

    public boolean isForcedAttackTarget(LivingEntity target) {
        return target != null && forcedAttackTarget == target && target.isAlive();
    }

    public void setForcedAttack(LivingEntity target) {
        forcedAttackTarget = target;
        combatTarget = target;
        forcedAttackViewer = target instanceof Player player ? player.getUUID() : null;
        busyWithCombat = target != null;
    }

    /** Stop combat and restore the PASSIVE baseline without changing ownership. */
    public void stopCombat() {
        forcedAttackTarget = null;
        combatTarget = null;
        forcedAttackViewer = null;
        busyWithCombat = false;
        combatStand = false;
        state = Attitude.PASSIVE;
        playerState = Attitude.PASSIVE;
        perPlayerAttitudes.clear();
    }

    /** Clear a dead or removed forced target instead of leaving a permanent hostile viewer. */
    public void tickAttitude() {
        if (forcedAttackTarget != null && (!forcedAttackTarget.isAlive() || forcedAttackTarget.isRemoved())
                || forcedAttackTarget == null && forcedAttackViewer != null) stopCombat();
    }

    public void recordKnockback(Vec3 velocity) {
        knockbackVelocity = velocity == null ? Vec3.ZERO : velocity;
        knockbackTicks = KNOCKBACK_DURATION;
    }

    public void tickKnockback() {
        if (knockbackTicks <= 0) {
            return;
        }
        knockbackTicks--;
        if (knockbackTicks == 0) {
            knockbackVelocity = Vec3.ZERO;
        }
    }

    public boolean isKnockbackActive() {
        return knockbackTicks > 0;
    }

    static boolean followingState(boolean hasTarget, boolean sitting, boolean standingHold, boolean busyWithCombat, boolean alive) {
        return hasTarget && !sitting && !standingHold && !busyWithCombat && alive;
    }
    public boolean isFollowing() {
        return followingState(followTarget != null, sitting, standingHold, busyWithCombat, alive);
    }
    /** Restore sensible defaults (used on (re)spawn). */
    public void reset() {
        followTarget = null;
        aiSwimming = false;
        aiStandingUnderwater = false;
        aiTunnelSwimming = false;
        aiSurfaceSwimming = false;
        aiSurfacePoseLockTicks = 0;
        aiSurfacePoseInitialized = false;
        aiShoreExitActive = false;
        airSurfacing = false;
        waterBreathingSurfacing = false;
        aiControlledAscent = false;
        aiMagmaLock = false;
        aiAscentDirection = Vec3.ZERO;
        aiAscentTarget = null;
        knockbackVelocity = Vec3.ZERO;
        knockbackTicks = 0;
        airLocked = false;
        airLockedYaw = 0.0F;
        state = Attitude.PASSIVE;
        playerState = Attitude.PASSIVE;
        perPlayerAttitudes.clear();
        forcedAttackTarget = null;
        combatTarget = null;
        forcedAttackViewer = null;
        sitting = false;
        standingHold = false;
        combatStand = false;
        busyWithCombat = false;
        alive = true; behavior.reset();
    }
}
