package com.povrax.aicompanion.navigation.aquatic;

import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.core.CompanionSwimmingPose;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/** Shared aquatic pose, input and final-speed policy. Route selection stays in the bridge. */
public final class AquaticPoseAndTravel {
    private static final double SURFACE_NUDGE_SPEED = 0.06, SURFACE_EYE_DEPTH = 0.4;
    private static final double SURFACE_STAND_DISTANCE = 3.8, SURFACE_SWIM_DISTANCE = 5.5;
    private static final double NEAR_DISTANCE_MARGIN = 1.5;
    private static final int SURFACE_POSE_LOCK_TICKS = 20;

    private AquaticPoseAndTravel() {}

    public static void clearInputs(CompanionPlayer self) {
        self.zza = 0.0F; self.xxa = 0.0F; self.yya = 0.0F;
        self.setJumping(false); self.setSprinting(false); self.setShiftKeyDown(false);
    }

    public static void resetSurfacePose(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        if (board.aiShoreExitActive) return;
        board.aiSurfaceSwimming = false; board.aiSurfacePoseLockTicks = 0; board.aiSurfacePoseInitialized = false;
    }

    public static boolean shouldRetainTunnel(boolean clearAbove) { return !clearAbove; }

    public static boolean retainTunnel(CompanionPlayer self, boolean clearAbove) {
        if (!shouldRetainTunnel(clearAbove)) return false;
        CompanionBlackboard board = self.getBlackboard();
        board.aiTunnelSwimming = true; board.aiSwimming = true; board.aiStandingUnderwater = false;
        self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setJumping(false);
        return true;
    }

    private static boolean clearAbove(CompanionPlayer self) {
        return new AquaticContext(self).access().clearAt(self.blockPosition().above());
    }

    public static void resetSwimming(CompanionPlayer self) { resetSwimming(self, clearAbove(self)); }

    public static void resetSwimming(CompanionPlayer self, boolean clearAbove) {
        CompanionBlackboard board = self.getBlackboard();
        if (retainTunnel(self, clearAbove)) return;
        if (board.aiShoreExitActive) return;
        if (self.hasPose(Pose.SWIMMING)) self.setJumping(false);
        board.aiSwimming = false; board.aiStandingUnderwater = false; board.aiTunnelSwimming = false;
        if (CompanionSwimmingPose.shouldRetainSwimming(self)) {
            self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setJumping(false); return;
        }
        self.setSwimming(false);
        if (self.hasPose(Pose.SWIMMING)) self.setPose(Pose.STANDING);
        board.aiStandingUnderwater = self.isInWater() && !self.hasPose(Pose.SWIMMING);
        if (!self.hasPose(Pose.SWIMMING) && AquaticContext.isAquatic(self)) self.setSprinting(false);
    }

    public static void lockSurfaceSwimming(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        if (retainTunnel(self, clearAbove(self))) return;
        if (board.aiShoreExitActive) return;
        board.aiSwimming = true; board.aiStandingUnderwater = false;
        self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setJumping(false);
    }

    /** Synchronizes either the deep-dive pose or the hysteretic surface pose once per tick. */
    public static void updateSurfacePose(CompanionPlayer self, double horizontalDistance) {
        CompanionBlackboard board = self.getBlackboard();
        if (board.aiShoreExitActive) return;
        if (!board.aiSurfacePoseInitialized) {
            board.aiSurfaceSwimming = self.hasPose(Pose.SWIMMING); board.aiSurfacePoseInitialized = true;
        }
        boolean locked = board.aiSurfacePoseLockTicks > 0;
        boolean next = nextSurfacePose(board.aiSurfaceSwimming, horizontalDistance, board.aiSurfacePoseLockTicks);
        boolean changed = !locked && next != board.aiSurfaceSwimming;
        board.aiSurfacePoseLockTicks = nextPoseLock(board.aiSurfacePoseLockTicks, changed);
        if (changed) board.aiSurfaceSwimming = next;
        if (board.aiSurfaceSwimming) lockSurfaceSwimming(self); else resetSwimming(self);
    }

    public static Pose nodeGuidedUnderwaterPose() { return Pose.SWIMMING; }
    /** Underwater pose is node-guided; the target's pose and jump state are deliberately ignored. */
    public static void syncUnderwaterPose(CompanionPlayer self, LivingEntity target) {
        CompanionBlackboard board = self.getBlackboard();
        if (board.aiShoreExitActive || !AquaticContext.isAquatic(self)) return;
        if (retainTunnel(self, clearAbove(self))) return;
        board.aiSwimming = true; board.aiStandingUnderwater = false; board.aiTunnelSwimming = false;
        self.setSwimming(true); self.setPose(nodeGuidedUnderwaterPose()); self.setJumping(false);
    }

    public static void updateTunnelSwimming(CompanionPlayer self, boolean active) {
        if (!active) { resetSwimming(self); return; }
        CompanionBlackboard board = self.getBlackboard();
        board.aiTunnelSwimming = true; board.aiSwimming = true; board.aiStandingUnderwater = false;
        self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setJumping(false);
    }

    private static LivingEntity navigationTarget(CompanionPlayer self) {
        CompanionBlackboard board = self.getBlackboard();
        return board.busyWithCombat && board.combatTarget != null ? board.combatTarget : board.followTarget;
    }

    public static void capIfNotSprinting(CompanionPlayer self) {
        LivingEntity target = navigationTarget(self);
        double distance = target == null ? Double.POSITIVE_INFINITY : self.position().distanceTo(target.position());
        capIfNotSprinting(self, distance);
    }

    public static void capIfNotSprinting(CompanionPlayer self, double distance) {
        CompanionBlackboard board = self.getBlackboard();
        if (board.isKnockbackActive()) return;
        if (board.aiMagmaLock) {
            self.setDeltaMovement(AquaticMotionController.magmaLockVelocity(self.getDeltaMovement().y));
            return;
        }
        if (shouldApplyBobbingCap(AquaticMotionController.shouldSurfaceBob(self, navigationTarget(self)),
                board.aiSwimming, board.aiShoreExitActive, self.isShiftKeyDown(), self.hasPose(Pose.STANDING))) {
            self.setDeltaMovement(capBobbing(self.getDeltaMovement(),
                    AquaticMotionController.horizontalSpeedLimit(distance, board.followDistance)));
            return;
        }
        if ((!AquaticContext.isAquatic(self) && !board.aiShoreExitActive) || self.isSprinting() && !self.isInWater()) return;
        if (self.isSprinting()) {
            if (self.isInWater()) self.setDeltaMovement(AquaticMotionController.cap3D(
                    self.getDeltaMovement(), AquaticContext.SPRINT_SWIM_MAX_SPEED));
            return;
        }
        if (!board.aiShoreExitActive && shouldCapUnderwater3D(self.isUnderWater(), distance, board.followDistance)) {
            LivingEntity target = navigationTarget(self);
            double targetSpeed = target == null ? 0.0 : target.getDeltaMovement().length();
            Vec3 capped = AquaticMotionController.cap3D(self.getDeltaMovement(), nearUnderwaterSpeed(targetSpeed));
            self.setDeltaMovement(AquaticMotionController.capHorizontal(capped,
                    AquaticMotionController.horizontalSpeedLimit(distance, board.followDistance)));
            return;
        }
        Vec3 velocity = AquaticMotionController.capHorizontal(self.getDeltaMovement(),
                AquaticMotionController.horizontalSpeedLimit(distance, board.followDistance));
        if (!board.aiShoreExitActive && velocity.y > 0.0) velocity = new Vec3(velocity.x,
                AquaticMotionController.upwardAscentCap(velocity.y), velocity.z);
        self.setDeltaMovement(velocity);
    }

    public static boolean shouldApplyBobbingCap(boolean surfaceBob, boolean swimming, boolean shoreExit, boolean shift, boolean standing) {
        return surfaceBob && !swimming && !shoreExit && !shift && standing;
    }

    public static Vec3 capBobbing(Vec3 velocity, double maxSpeed) {
        Vec3 capped = AquaticMotionController.capHorizontal(velocity, maxSpeed);
        return new Vec3(capped.x, velocity.y, capped.z);
    }

    public static boolean hold(CompanionPlayer self, boolean underwater) {
        return hold(self, navigationTarget(self), underwater);
    }

    public static boolean hold(CompanionPlayer self, LivingEntity target, boolean underwater) {
        clearInputs(self);
        if (AquaticMotionController.shouldSurfaceBob(self, target)) {
            CompanionBlackboard board = self.getBlackboard();
            board.aiSwimming = false; board.aiStandingUnderwater = true; board.aiTunnelSwimming = false;
            self.setSwimming(false); self.setPose(Pose.STANDING);
            self.setJumping(true);
            return true;
        }
        Vec3 direction = target == null ? Vec3.ZERO : target.position().subtract(self.position());
        if (underwater && target != null && AquaticMotionController.isVerticalColumn(direction)) {
            syncUnderwaterPose(self, target);
            self.setDeltaMovement(new Vec3(0.0, AquaticMotionController.verticalColumnSpeed(direction), 0.0));
            return true;
        }
        Vec3 velocity = self.getDeltaMovement();
        self.setDeltaMovement(new Vec3(velocity.x * 0.2, underwater ? 0.0 : velocity.y, velocity.z * 0.2));
        if (!underwater) {
            resetSwimming(self);
            self.setJumping(allowWaterJump(self, shouldSurfaceJump(self)));
        } else {
            CompanionBlackboard board = self.getBlackboard();
            board.aiSwimming = true; board.aiStandingUnderwater = false; board.aiTunnelSwimming = false;
            self.setSwimming(true); self.setPose(nodeGuidedUnderwaterPose()); self.setJumping(false);
        }
        capIfNotSprinting(self); return true;
    }

    public static float forwardThrottle(boolean sprinting) { return sprinting ? 1.0F : 0.55F; }
    public static boolean allowSprint(CompanionPlayer self, boolean requested) {
        return allowSprint(requested, AquaticContext.isAquatic(self), self.hasPose(Pose.SWIMMING),
                self.onGround(), self.isInWater(), self.isEyeInFluid(FluidTags.WATER));
    }

    /** Grounded dry land keeps land sprint even when a nearby shore makes the entity aquatic. */
    public static boolean allowSprint(boolean requested, boolean aquatic, boolean swimming,
                                      boolean grounded, boolean inWater, boolean eyeInWater) {
        return requested && (!aquatic || swimming || grounded && !inWater && !eyeInWater);
    }
    public static boolean allowWaterJump(CompanionPlayer self, boolean requested) {
        return requested && !self.hasPose(Pose.SWIMMING);
    }
    public static boolean allowWaterJump(boolean swimming, boolean requested) { return requested && !swimming; }
    public static boolean shouldSurfaceJump(CompanionPlayer self) {
        return shouldSurfaceJump(self.getFluidHeight(FluidTags.WATER));
    }
    public static boolean shouldSurfaceJump(double fluidHeight) { return fluidHeight >= 0.15; }
    public static boolean shouldSurfaceBobJump(CompanionPlayer self) {
        return shouldSurfaceBobJump(self.isUnderWater(), self.getFluidHeight(FluidTags.WATER));
    }
    public static boolean shouldSurfaceBobJump(boolean underwater, double fluidHeight) {
        return underwater || shouldSurfaceJump(fluidHeight);
    }

    public static boolean nextSurfaceSwim(boolean swimming, double horizontalDistance) {
        if (!Double.isFinite(horizontalDistance)) return swimming;
        return swimming ? horizontalDistance > SURFACE_STAND_DISTANCE : horizontalDistance > SURFACE_SWIM_DISTANCE;
    }
    public static boolean nextSurfacePose(boolean swimming, double horizontalDistance, int lockTicks) {
        return lockTicks > 0 ? swimming : nextSurfaceSwim(swimming, horizontalDistance);
    }
    public static int nextPoseLock(int lockTicks, boolean poseChanged) {
        return lockTicks > 0 ? lockTicks - 1 : poseChanged ? SURFACE_POSE_LOCK_TICKS : 0;
    }
    public static boolean shouldLockSurfaceSwimming(boolean companionInWater, boolean targetInWater) {
        return shouldLockSurfaceSwimming(companionInWater, targetInWater, true, false);
    }
    public static boolean shouldLockSurfaceSwimming(boolean companionInWater, boolean targetInWater,
                                                     boolean targetOnGround, boolean targetFlying) {
        return companionInWater && !targetInWater && (targetOnGround || targetFlying);
    }
    public static boolean shouldLockSurfaceSwimming(boolean companionInWater, boolean targetInWater,
                                                     boolean targetOnGround, boolean targetFlying, boolean shoreExitActive) {
        return !shoreExitActive && shouldLockSurfaceSwimming(companionInWater, targetInWater, targetOnGround, targetFlying);
    }
    public static boolean shouldCapUnderwater3D(boolean underwater, double distance, double followDistance) {
        return underwater && distance <= followDistance + NEAR_DISTANCE_MARGIN;
    }
    public static double nearUnderwaterSpeed(double targetSpeed) { return Math.max(0.05, Math.min(0.09, targetSpeed)); }
    public static boolean needsSurfaceNudge(double eyeY, double waterSurfaceY) { return eyeY <= waterSurfaceY - SURFACE_EYE_DEPTH; }
    public static double surfaceVerticalSpeed(CompanionPlayer self, double currentVy) {
        double surfaceY = self.blockPosition().getY() + self.getFluidHeight(FluidTags.WATER);
        return needsSurfaceNudge(self.getEyeY(), surfaceY) ? SURFACE_NUDGE_SPEED : currentVy;
    }
    public static double dryTargetVerticalSpeed(boolean belowSurface, double currentVy) {
        return belowSurface ? Math.max(0.08, currentVy) : AquaticMotionController.clampSurfaceVy(currentVy);
    }
}
