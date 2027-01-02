package com.povrax.aicompanion.navigation.aquatic;
import com.povrax.aicompanion.core.CompanionBlackboard; import com.povrax.aicompanion.core.CompanionPlayer; import com.povrax.aicompanion.core.CompanionSystemLog; import com.povrax.aicompanion.navigation.aquatic.AquaticHazardAndAir.EmergencyIntent; import com.povrax.aicompanion.navigation.aquatic.AquaticHazardAndAir.Kind; import net.minecraft.core.BlockPos; import net.minecraft.core.Direction; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer; import net.minecraft.tags.FluidTags; import net.minecraft.world.level.block.Blocks; import net.minecraft.world.level.block.state.BlockState; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.Pose; import net.minecraft.world.phys.Vec3;
public final class AquaticMotionController {
    private static final double ASCENT_CAP = AquaticContext.VERTICAL_SWIM_SPEED;
    public static final double MAGMA_CENTER_DISTANCE = 0.55;
    public static final double SURFACE_BOB_DISTANCE = 6.0, TARGET_BOB_BAND = 0.55, SHALLOW_WATER_DEPTH = 2.0;
    private static final double SURFACE_VY = 0.02, SHORE_HOP = 0.42, SHORE_RISING = 0.15, LATERAL_DAMPING = 0.2, SURFACE_BREATH_VY = 0.14, SHORE_CARRY = 0.16;
    private static final double CENTER_PULL = 0.15; private static final int LOW_AIR_SUPPLY = 140;
    public static final int TARGET_DRY = 0, TARGET_SURFACE = 1, TARGET_UNDERWATER = 2, TARGET_STATE_CONFIRM_TICKS = 3, TARGET_DRY_HYSTERESIS_TICKS = 10, SURFACE_AIR_SUPPLY = 260, MAX_AIR_SUPPLY = 300;
    private final AquaticContext context;
    private boolean shoreExitActive, emergencyActive, magmaActive;
    private LivingEntity trackedTarget; private int trackedTargetState, trackedRawState, trackedRawTicks; private double trackedY;
    public AquaticMotionController() { this(null); }
    public AquaticMotionController(AquaticContext context) { this.context = context; }
    public boolean isShoreExitActive() { return shoreExitActive; }
    public boolean isEmergencyActive() { return emergencyActive; }
    public void armShoreExit() { shoreExitActive = true; }
    public void reset() { shoreExitActive = false; emergencyActive = false; magmaActive = false; trackedTarget = null; trackedTargetState = TARGET_DRY; trackedRawState = TARGET_DRY; trackedRawTicks = 0; trackedY = 0.0; }
    private AquaticContext context(CompanionPlayer self) { return context != null ? context : new AquaticContext(self); }
    public boolean tick(CompanionPlayer self, LivingEntity target, Vec3 targetPos, double followDistance) { return tick(self, target, targetPos, followDistance, null); }
    public boolean tick(CompanionPlayer self, LivingEntity target, Vec3 targetPos, double followDistance, EmergencyIntent emergency) { return tick(self, target, targetPos, followDistance, emergency, targetPos); }
    public boolean tick(CompanionPlayer self, LivingEntity target, Vec3 targetPos, double followDistance, EmergencyIntent emergency, Vec3 movementTarget) {
        boolean releasedMagma = shouldReleaseMagma(magmaActive, emergency); magmaActive = isMagmaIntent(emergency == null ? null : emergency.kind()); CompanionSystemLog.aquatic(self, releasedMagma ? "MAGMA_RELEASE" : "MAGMA_STATE", "released=" + releasedMagma + " active=" + magmaActive);
        self.getBlackboard().aiMagmaLock = false; if (emergency != null) { emergencyActive = true; return emergency(self, target, targetPos, emergency, followDistance, movementTarget); }
        emergencyActive = false; if (releasedMagma) releaseMagma(self, target);
        if (target == null && targetPos == null) { trackedTarget = null; shoreExitActive = false; AquaticPoseAndTravel.clearInputs(self); return false; } if (releasedMagma) { shoreExitActive = false; self.getBlackboard().aiShoreExitActive = false; return normal(self, target, targetPos, movementTarget, followDistance, true); }
        prepareShoreExit(self, target); if (shoreExitActive) return shore(self, target, targetPos);
        return normal(self, target, targetPos, movementTarget, followDistance); }
    public boolean prepareShoreExit(CompanionPlayer self, LivingEntity target) {
        emergencyActive = false; self.getBlackboard().aiMagmaLock = false; if (magmaActive) releaseMagma(self, target); if (shoreExitActive && shouldClearShore(self, target)) shoreExitActive = false;
        if (!shoreExitActive && shouldArmShore(self, target)) shoreExitActive = true; self.getBlackboard().aiShoreExitActive = shoreExitActive; CompanionSystemLog.aquatic(self, "SHORE_EXIT", "active=" + shoreExitActive); return shoreExitActive; }
    private void releaseMagma(CompanionPlayer self, LivingEntity target) {
        CompanionBlackboard board = self.getBlackboard(); board.aiMagmaLock = false; board.aiShoreExitActive = false; AquaticPoseAndTravel.clearInputs(self); AquaticPoseAndTravel.syncUnderwaterPose(self, target); CompanionSystemLog.aquatic(self, "MAGMA_RELEASE", "reason=explicit"); }
    private boolean normal(CompanionPlayer self, LivingEntity target, Vec3 targetPos, Vec3 movementTarget, double followDistance) { return normal(self, target, targetPos, movementTarget, followDistance, false); }
    private boolean normal(CompanionPlayer self, LivingEntity target, Vec3 targetPos, Vec3 movementTarget, double followDistance, boolean releasedMagma) {
        Vec3 destination = targetPos != null ? targetPos : target == null ? self.position() : target.position(); AquaticContext.Access access = context(self).access();
        int targetState = trackedTargetState(self, target, access); boolean surfaceTarget = targetState == TARGET_SURFACE; boolean dry = !releasedMagma && isDryTarget(self, target); boolean targetUnderwater = !releasedMagma && target != null && targetState == TARGET_UNDERWATER; boolean submergedTarget = targetState == TARGET_UNDERWATER && target != null && target.isUnderWater();
        Vec3 steering = movementTarget != null ? movementTarget : destination; Vec3 direction = steering.subtract(self.position()); boolean aquatic = isAquatic(self); boolean breathing = shouldSurfaceBreath(releasedMagma, dry, self.getAirSupply(), aquatic); boolean diving = !breathing && target != null && shouldDive(self.getY(), target.getY(), submergedTarget, dry);
        boolean headAboveWater = !self.isEyeInFluid(FluidTags.WATER); double selfDepth = aquatic && !dry && headAboveWater ? AquaticEmergencyPolicy.depth(self, access) : Double.NaN; boolean deepWater = !dry && isDeepWater(selfDepth); boolean underwater = !breathing && (deepWater || releasedMagma || isUnderwaterMotion(targetUnderwater, self.isUnderWater(), dry) || diving); boolean surfaceStand = aquatic && !dry && headAboveWater && (self.isInWater() || hasShoreWater(access, self.blockPosition())) && !underwater && shouldStandAtSurface(selfDepth, self.getAirSupply(), headAboveWater, breathing);
        boolean bobbing = aquatic && !releasedMagma && !emergencyActive && !diving && !underwater && !surfaceStand && shouldSurfaceBob(self, target, access, surfaceTarget); CompanionSystemLog.aquatic(self, "SURFACE_BOB", "active=" + bobbing + " destination=" + destination); if (bobbing) { boolean handled = surfaceBob(self, target, destination, followDistance); if (breathing) ensureSurfaceBreath(self); return handled; }
        if (!aquatic) return false; boolean shallowBlocked = !dry && !releasedMagma && isShallowShore(access, self.blockPosition()) && !canHorizontalSwim(access, self.blockPosition()); double distance = self.position().distanceTo(destination); AquaticPoseAndTravel.clearInputs(self);
        if (dry) AquaticPoseAndTravel.lockSurfaceSwimming(self); else if (shallowBlocked) { self.setSwimming(false); self.setPose(Pose.STANDING); self.getBlackboard().aiSwimming = false; self.getBlackboard().aiStandingUnderwater = true; } else if (surfaceStand) standAtSurface(self); else if (underwater) AquaticPoseAndTravel.syncUnderwaterPose(self, target); else AquaticPoseAndTravel.updateSurfacePose(self, Math.hypot(destination.x - self.getX(), destination.z - self.getZ())); double vertical = breathing ? Math.max(SURFACE_BREATH_VY, verticalColumnSpeed(direction)) : dry ? AquaticPoseAndTravel.dryTargetVerticalSpeed(self.isUnderWater(), self.getDeltaMovement().y) : underwater ? verticalColumnSpeed(direction) : AquaticPoseAndTravel.surfaceVerticalSpeed(self, self.getDeltaMovement().y);
        boolean surface = !shallowBlocked && (surfaceStand || (dry && !self.isUnderWater()) || breathing); face(self, direction, underwater);
        writeVelocity(self, direction, vertical, shouldSprintSwim(distance, followDistance), horizontalSpeedLimit(distance, followDistance), surface);
        if (breathing) ensureSurfaceBreath(self); markAscent(self, direction, underwater || breathing); return true;
    }
    private static void standAtSurface(CompanionPlayer self) { CompanionBlackboard board = self.getBlackboard(); board.aiSwimming = false; board.aiStandingUnderwater = true; board.aiTunnelSwimming = false; board.aiSurfaceSwimming = false; board.aiSurfacePoseLockTicks = 0; board.aiSurfacePoseInitialized = true; self.setSwimming(false); self.setPose(Pose.STANDING); self.setJumping(false); self.setSprinting(false); }
    private boolean surfaceBob(CompanionPlayer self, LivingEntity target, Vec3 destination, double followDistance) {
        CompanionBlackboard board = self.getBlackboard(); board.aiSwimming = false; board.aiStandingUnderwater = true; board.aiTunnelSwimming = false; board.aiControlledAscent = false; board.aiAscentDirection = Vec3.ZERO; board.aiAscentTarget = null; AquaticPoseAndTravel.clearInputs(self); standAtSurface(self);
        if (target != null) face(self, target.getEyePosition().subtract(self.getEyePosition()), false); Vec3 direction = destination.subtract(self.position()); double vertical = AquaticPoseAndTravel.surfaceVerticalSpeed(self, self.getDeltaMovement().y); double maxSpeed = horizontalSpeedLimit(self.position().distanceTo(destination), followDistance);
        Vec3 desired = capHorizontal(pullToWaypoint(self, steeringVelocity(self.getDeltaMovement(), direction, vertical, maxSpeed, false), direction), maxSpeed);
        self.zza = !isVerticalColumn(direction) && direction.horizontalDistanceSqr() > 1.0E-6 ? 0.55F : 0.0F; self.xxa = 0.0F; self.yya = 0.0F; self.setSprinting(false);
        self.setDeltaMovement(bobbingVelocity(desired, vertical)); self.setJumping(false); CompanionSystemLog.aquatic(self, "SURFACE_BOB_ACTIVE", "destination=" + destination); return true;
    }
    private boolean shore(CompanionPlayer self, LivingEntity target, Vec3 targetPos) {
        shoreExitActive = true; AquaticPoseAndTravel.clearInputs(self); CompanionBlackboard board = self.getBlackboard();
        if (isTunnelHandoff(context(self).access(), self.blockPosition()) && AquaticPoseAndTravel.retainTunnel(self, context(self).access().clearAt(self.blockPosition().above()))) { shoreExitActive = false; board.aiShoreExitActive = false; return normal(self, target, targetPos, targetPos, board.followDistance); }
        board.aiShoreExitActive = true; board.aiSwimming = false; board.aiStandingUnderwater = true; board.aiTunnelSwimming = false;
        Vec3 velocity = self.getDeltaMovement(); boolean hop = shouldShoreHop(velocity, self.horizontalCollision);
        self.setSwimming(false); self.setPose(Pose.STANDING); self.setXRot(0.0F); self.setJumping(!hop && velocity.y <= SHORE_RISING); self.zza = 1.0F;
        Vec3 destination = targetPos != null ? targetPos : target == null ? self.position() : target.position();
        Vec3 shoreDirection = destination.subtract(self.position()); if (shoreDirection.horizontalDistanceSqr() <= 1.0E-6) shoreDirection = self.getLookAngle(); face(self, destination.subtract(self.position()), false);
        Vec3 carried = shoreHopVelocity(velocity, shoreDirection), capped = capShoreExitVelocity(velocity); self.setDeltaMovement(hop ? carried : new Vec3(carried.x, capped.y, carried.z)); CompanionSystemLog.aquatic(self, "SHORE_ACTIVE", "destination=" + destination);
        return true;
    }
    private boolean emergency(CompanionPlayer self, LivingEntity target, Vec3 targetPos, EmergencyIntent intent, double followDistance, Vec3 movementTarget) {
        CompanionSystemLog.aquatic(self, "EMERGENCY", "intent=" + intent); if (intent.kind() == Kind.LIFE_VEST) return lifeVest(self, target, targetPos, followDistance, movementTarget);
        if (intent.kind() == Kind.MAGMA_OXYGEN || intent.kind() == Kind.MAGMA_COOP) return magma(self, target, intent, followDistance);
        BlockPos escape = intent.escape(); Vec3 direction = escape == null ? Vec3.ZERO : escape.getCenter().subtract(self.position());
        boolean swimming = intent.kind() == Kind.AIR || intent.swimming(); AquaticPoseAndTravel.clearInputs(self);
        self.setSwimming(swimming); self.setPose(swimming ? Pose.SWIMMING : intent.crouch() ? Pose.CROUCHING : Pose.STANDING);
        self.setJumping(false); self.setShiftKeyDown(intent.shift());
        if (escape == null) {
            Vec3 velocity = self.getDeltaMovement(); self.setDeltaMovement(new Vec3(velocity.x * 0.2, intent.kind() == Kind.HAZARD ? Math.min(velocity.y, -0.08) : 0.0, velocity.z * 0.2)); return true;
        }
        double distance = self.position().distanceTo(escape.getCenter()); double vertical = swimming ? (isVerticalColumn(direction) ? verticalColumnSpeed(direction) : upwardAscentCap(divingVerticalSpeed(direction.y))) : 0.0;
        face(self, direction, swimming); writeVelocity(self, direction, vertical, false, horizontalSpeedLimit(distance, followDistance), false);
        markAscent(self, direction, swimming);
        return true;
    }
    private boolean magma(CompanionPlayer self, LivingEntity target, EmergencyIntent intent, double followDistance) {
        BlockPos stand = intent.escape(); if (stand == null) return false;
        Vec3 center = magmaDestination(stand);
        AquaticPoseAndTravel.clearInputs(self); CompanionBlackboard board = self.getBlackboard();
        board.aiMagmaLock = false; board.aiControlledAscent = false; board.aiAscentDirection = Vec3.ZERO; board.aiAscentTarget = null;
        boolean locked = shouldLockMagma(self.position(), stand), approach = shouldApproachMagmaOxygen(intent.kind(), locked);
        self.setJumping(false); self.setShiftKeyDown(!approach); self.setSprinting(false);
        face(self, approach ? center.subtract(self.position()) : target == null ? null : target.getEyePosition().subtract(self.getEyePosition()), !approach);
        if (locked) { CompanionSystemLog.aquatic(self, "MAGMA_LOCK", "stand=" + stand);
            self.moveTo(center.x, self.getY(), center.z, self.getYRot(), self.getXRot()); self.setDeltaMovement(magmaLockVelocity(self.getDeltaMovement().y));
            self.zza = 0.0F; self.xxa = 0.0F; self.yya = 0.0F;
            self.setSwimming(false); self.setPose(Pose.CROUCHING); self.setShiftKeyDown(true); self.setJumping(false); self.setSprinting(false);
            board.aiMagmaLock = true; board.aiSwimming = false; board.aiStandingUnderwater = true; board.aiTunnelSwimming = false;
            if (shouldRefillMagmaAir(intent.kind(), self.position(), stand)) self.setAirSupply(refillMagmaAir(self.getAirSupply(), self.getMaxAirSupply()));
            return true;
        }
        self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setShiftKeyDown(!approach); self.setSprinting(approach);
        board.aiSwimming = true; board.aiStandingUnderwater = false; board.aiTunnelSwimming = false;
        Vec3 direction = center.subtract(self.position()); double horizontal = direction.horizontalDistance();
        if (approach) { writeVelocity(self, direction, verticalColumnSpeed(direction), true, AquaticContext.SPRINT_SWIM_MAX_SPEED, false); return true; }
        double speed = horizontalSpeedLimit(self.position().distanceTo(center), followDistance), scale = horizontal > 1.0E-6 ? speed / horizontal : 0.0;
        self.setDeltaMovement(new Vec3(direction.x * scale, verticalColumnSpeed(direction), direction.z * scale));
        self.zza = !isVerticalColumn(direction) && horizontal > 1.0E-6 ? 0.55F : 0.0F; self.xxa = 0.0F; self.yya = 0.0F;
        return true;
    }
    private boolean lifeVest(CompanionPlayer self, LivingEntity target, Vec3 targetPos, double followDistance, Vec3 movementTarget) {
        if (!normal(self, target, targetPos, movementTarget, followDistance)) return false;
        CompanionBlackboard board = self.getBlackboard(); if (isShallowShore(context(self).access(), self.blockPosition()) && !canHorizontalSwim(context(self).access(), self.blockPosition())) { self.setSwimming(false); self.setPose(Pose.STANDING); board.aiSwimming = false; board.aiStandingUnderwater = true; return true; }
        board.aiSwimming = true; board.aiStandingUnderwater = false; board.aiTunnelSwimming = false;
        self.setSwimming(true); self.setPose(Pose.SWIMMING); self.setJumping(true); self.setSprinting(false);
        return true;
    }
    private boolean shouldArmShore(CompanionPlayer self, LivingEntity target) {
        if (target == null || !isDryTarget(self, target)) return false;
        AquaticContext.Access access = context(self).access(); BlockPos feet = self.blockPosition();
        boolean inWater = self.isInWater() || hasShoreWater(access, feet); if (!inWater) return false;
        if (isShallowShore(access, feet)) return true; if (!target.onGround()) return false;
        boolean supported = isSupportedShoreExit(access, feet, target.blockPosition());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos side = feet.relative(direction); supported |= isSupportedShoreExit(access, feet, side) || isSupportedShoreExit(access, feet, side.above());
        }
        double distance = Math.hypot(target.getX() - self.getX(), target.getZ() - self.getZ()); return shouldArmDryCaveShore(inWater, target.isInWater(), target.onGround(), distance, supported);
    }
    public static boolean shouldArmDryCaveShore(boolean selfInWater, boolean targetInWater, boolean targetOnGround, double horizontalDistance, boolean supportedExit) { return selfInWater && !targetInWater && targetOnGround && supportedExit && Double.isFinite(horizontalDistance) && horizontalDistance >= 0.0; }
    private static boolean isShallowShore(AquaticContext.Access access, BlockPos feet) { if (access == null || feet == null) return false; BlockPos water = access.waterAt(feet) ? feet : feet.below(); return access.waterAt(water) && !access.waterAt(feet.above()) && access.solidAt(water.below()); }
    private static boolean isSupportedShoreExit(AquaticContext.Access access, BlockPos from, BlockPos to) { return AquaticContext.isSupportedShoreExit(access, from, to) || isVegetatedShoreExit(access, from, to); }
    public static boolean canHorizontalSwim(AquaticContext.Access access, BlockPos feet) { if (access == null || feet == null || !access.isLoaded(feet) || !access.isLoaded(feet.above()) || access.solidAt(feet) || access.solidAt(feet.above())) return false; if (!(access.waterAt(feet) || access.clearAt(feet)) || !(access.waterAt(feet.above()) || access.clearAt(feet.above()))) return false; for (Direction direction : Direction.Plane.HORIZONTAL) { BlockPos side = feet.relative(direction); if (!access.isLoaded(side) || !access.isLoaded(side.above()) || access.solidAt(side) || !access.clearAt(side) && !access.waterAt(side) || access.solidAt(side.above()) || !access.clearAt(side.above()) && !access.waterAt(side.above())) return false; } return true; }
    static boolean isVegetatedShoreExit(AquaticContext.Access access, BlockPos from, BlockPos to) { if (access == null || from == null || to == null) return false; int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ(); return Math.abs(dx) + Math.abs(dz) == 1 && (dy == 0 || dy == 1) && access.isLoaded(to.below()) && access.solidAt(to.below()) && isReplaceableShorePlant(access.stateAt(to)) && AquaticContext.isSwimmable(access, from) && shoreOpen(access, to) && shoreOpen(access, to.above()); }
    public static boolean isReplaceableShorePlant(BlockState state) { return state != null && (state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS)); } private static boolean shoreOpen(AquaticContext.Access access, BlockPos pos) { BlockState state = access.stateAt(pos); return access.isLoaded(pos) && !access.waterAt(pos) && !AquaticContext.isMagmaHazard(state) && (access.clearAt(pos) || isReplaceableShorePlant(state)); }
    private boolean shouldClearShore(CompanionPlayer self, LivingEntity target) {
        AquaticContext.Access access = context(self).access();
        return shouldClearShore(self.isInWater(), self.onGround(), AquaticContext.isTargetInWater(self.serverLevel(), target), target == null, hasShoreWater(access, self.blockPosition()));
    }
    private static boolean hasShoreWater(AquaticContext.Access access, BlockPos feet) { return access.waterAt(feet) || access.waterAt(feet.below()); }
    private boolean isDryTarget(CompanionPlayer self, LivingEntity target) { return target != null && !isTargetInWater(self.serverLevel(), target); }
    public static boolean isTargetInWater(ServerLevel level, LivingEntity target) { return AquaticEntityTarget.inWater(level, target); }
    public static boolean hasTargetWater(AquaticContext.Access access, BlockPos feet, double y, boolean inWater, boolean underWater) { if (access == null || feet == null) return false; BlockPos below = BlockPos.containing(feet.getX(), y - 0.6, feet.getZ()); return inWater || underWater || access.waterAt(feet) || access.waterAt(feet.below()) || access.waterAt(below); }
    public static boolean targetInWaterWithHysteresis(boolean previous, boolean raw, int dryTicks) { return raw || previous && dryTicks < TARGET_DRY_HYSTERESIS_TICKS; }
    public static int targetStateWithDryHysteresis(int previous, int current, int rawTicks, double previousY, double currentY) { return previous != TARGET_DRY && current == TARGET_DRY ? rawTicks >= TARGET_DRY_HYSTERESIS_TICKS ? current : previous : targetStateWithHysteresis(previous, current, rawTicks, previousY, currentY); }
    public static boolean isTopWater(AquaticContext.Access access, BlockPos feet) { return access.waterAt(feet) && !access.waterAt(feet.above()); }
    public static boolean isAquatic(CompanionPlayer self) { return AquaticContext.isAquatic(self); }
    public static boolean isUnderwaterMotion(boolean targetUnderwater, boolean selfUnderwater, boolean dry) { return targetUnderwater || selfUnderwater && !dry; }
    public static boolean shouldDive(double selfY, double targetY, boolean targetUnderwater, boolean dry) { return !dry && targetUnderwater && Double.isFinite(selfY) && Double.isFinite(targetY) && targetY < selfY - 1.8; } public static boolean shouldDive(Vec3 direction, boolean targetUnderwater, boolean dry) { return false; }
    public static boolean needsSurfaceBreath(int airSupply) { return airSupply < LOW_AIR_SUPPLY; } public static boolean shouldSurfaceBreath(boolean releasedMagma, boolean dry, int airSupply, boolean aquatic) { return !releasedMagma && !dry && aquatic && needsSurfaceBreath(airSupply); } public static boolean shouldSurfaceBob(CompanionPlayer self, LivingEntity target) { return shouldSurfaceBob(self, target, new AquaticContext(self).access()); }
    public static boolean isDeepWater(double depth) { return Double.isFinite(depth) && depth >= SHALLOW_WATER_DEPTH; }
    public static boolean shouldStandAtSurface(double depth, int airSupply, boolean headAboveWater, boolean breathing) { boolean known = Double.isFinite(depth) && depth >= 0.0, unknown = Double.isNaN(depth); return headAboveWater && !breathing && !needsSurfaceBreath(airSupply) && (known || unknown) && !isDeepWater(depth) && (shouldSurfaceBobDepth(depth) || airSupply < SURFACE_AIR_SUPPLY); }
    public static boolean shouldSurfaceBob(CompanionPlayer self, LivingEntity target, AquaticContext.Access access) { return shouldSurfaceBob(self, target, access, isSurfaceTarget(target, access)); }
    public static boolean shouldSurfaceBob(CompanionPlayer self, LivingEntity target, AquaticContext.Access access, boolean surfaceTarget) { if (target == null || !surfaceTarget) return false; if (self.isEyeInFluid(FluidTags.WATER)) return false; double dx = target.getX() - self.getX(), dz = target.getZ() - self.getZ(); double depth = AquaticEmergencyPolicy.depth(target, access);
        boolean retained = self.hasPose(Pose.STANDING) && self.getBlackboard().aiStandingUnderwater && !self.getBlackboard().aiSwimming; return shouldSurfaceBobDepth(depth) && (Math.hypot(dx, dz) <= SURFACE_BOB_DISTANCE || retained); }
    public static int targetState(boolean inWater, boolean underWater) { return underWater ? TARGET_UNDERWATER : inWater ? TARGET_SURFACE : TARGET_DRY; }
    public static int targetStateWithHysteresis(int previous, int current, int rawTicks, double previousY, double currentY) { return rawTicks >= TARGET_STATE_CONFIRM_TICKS || !Double.isFinite(previousY) || !Double.isFinite(currentY) || Math.abs(currentY - previousY) > TARGET_BOB_BAND ? current : previous; }
    private int trackedTargetState(CompanionPlayer self, LivingEntity target, AquaticContext.Access access) { if (target == null) { trackedTarget = null; trackedTargetState = TARGET_DRY; trackedRawState = TARGET_DRY; trackedRawTicks = 0; return TARGET_DRY; } int current = !isTargetInWater(self.serverLevel(), target) ? TARGET_DRY : isSurfaceTarget(target, access) ? TARGET_SURFACE : TARGET_UNDERWATER; if (target != trackedTarget) { trackedTarget = target; trackedTargetState = current; trackedRawState = current; trackedRawTicks = 1; trackedY = target.getY(); return current; } if (current != trackedRawState) { trackedRawState = current; trackedRawTicks = 1; } else trackedRawTicks++; double y = target.getY(); boolean changed = !Double.isFinite(trackedY) || !Double.isFinite(y) || Math.abs(y - trackedY) > TARGET_BOB_BAND; int previous = trackedTargetState; trackedTargetState = targetStateWithDryHysteresis(previous, current, trackedRawTicks, trackedY, y); if (changed || trackedTargetState != previous) trackedY = y; return trackedTargetState; }
    public static boolean isSurfaceTarget(LivingEntity target, AquaticContext.Access access) { return AquaticEntityTarget.surface(target, access); } public static boolean isSurfaceTarget(boolean inWater, boolean underWater) { return inWater && !underWater; }
    public static boolean shouldSurfaceBobDepth(double targetDepth) { return Double.isFinite(targetDepth) && targetDepth >= 0.0 && targetDepth < SHALLOW_WATER_DEPTH; }
    public static boolean shouldSurfaceBob(boolean ignoredSelfInWater, boolean targetInWater, double targetDepth, double horizontalDistance) { return targetInWater && shouldSurfaceBobDepth(targetDepth) && horizontalDistance <= SURFACE_BOB_DISTANCE; }
    public static boolean shouldSurfaceBob(boolean selfInWater, boolean waterAtFeet, boolean waterAtBelow, boolean targetInWater, double targetDepth, double horizontalDistance) { return shouldSurfaceBob(selfInWater || waterAtFeet || waterAtBelow, targetInWater, targetDepth, horizontalDistance); }
    public static boolean isMagmaIntent(Kind kind) { return kind == Kind.MAGMA_OXYGEN || kind == Kind.MAGMA_COOP; }
    public static boolean shouldApproachMagmaOxygen(Kind kind, boolean locked) { return kind == Kind.MAGMA_OXYGEN && !locked; }
    public static boolean shouldReleaseMagma(boolean wasMagma, EmergencyIntent intent) { return wasMagma && intent == null; }
    public static boolean isMagmaHorizontalLock(Vec3 position, BlockPos stand) { if (stand == null) return false; Vec3 delta = position.subtract(magmaLockPosition(position, stand)); return delta.horizontalDistanceSqr() <= MAGMA_CENTER_DISTANCE * MAGMA_CENTER_DISTANCE; }
    public static Vec3 magmaDestination(BlockPos stand) { return stand == null ? null : stand.getBottomCenter(); }
    public static boolean shouldLockMagma(Vec3 position, BlockPos stand) { return position != null && stand != null && position.y >= stand.getY() && isMagmaHorizontalLock(position, stand); }
    public static boolean atMagmaDestination(Vec3 position, BlockPos stand) { if (position == null || stand == null) return false; Vec3 destination = magmaDestination(stand); return BlockPos.containing(position).equals(stand) && position.distanceToSqr(destination) <= MAGMA_CENTER_DISTANCE * MAGMA_CENTER_DISTANCE; }
    public static int refillMagmaAir(int airSupply, int maxAirSupply) { return Math.min(maxAirSupply, airSupply + 2); }
    public static boolean shouldRefillMagmaAir(Kind kind, Vec3 position, BlockPos stand) { return kind == Kind.MAGMA_OXYGEN && atMagmaDestination(position, stand); }
    public static Vec3 magmaLockPosition(Vec3 position, BlockPos stand) { Vec3 center = magmaDestination(stand); return new Vec3(center.x, position.y, center.z); }
    private Vec3 pullToWaypoint(CompanionPlayer self, Vec3 velocity, Vec3 direction) {
        AquaticContext.Access access = context(self).access(); BlockPos feet = self.blockPosition(); BlockPos waypoint = BlockPos.containing(self.position().add(direction)); if (!shouldCenterPull(access, feet) && !shouldCenterPull(access, waypoint)) return velocity;
        return centerPull(velocity, (shouldCenterPull(access, waypoint) ? waypoint : feet).getCenter(), self.position());
    }
    private void writeVelocity(CompanionPlayer self, Vec3 direction, double vertical, boolean sprint, double maxSpeed, boolean surface) {
        boolean horizontal = !isVerticalColumn(direction) && direction.horizontalDistanceSqr() > 1.0E-6; self.zza = horizontal ? surface || sprint ? 1.0F : 0.55F : 0.0F;
        self.xxa = 0.0F; self.yya = 0.0F; self.setJumping(false); self.setSprinting(sprint && self.hasPose(Pose.SWIMMING));
        Vec3 desired = pullToWaypoint(self, steeringVelocity(self.getDeltaMovement(), direction, vertical, maxSpeed, sprint), direction);
        if (!sprint) desired = capHorizontal(desired, maxSpeed);
        if (desired.y > 0.0) desired = new Vec3(desired.x, upwardAscentCap(desired.y), desired.z);
        if (sprint) desired = cap3D(desired, AquaticContext.SPRINT_SWIM_MAX_SPEED);
        BlockPos node = self.blockPosition();
        if (context(self).access().waterAt(node) && !context(self).access().clearAt(node.above())) desired = clampOpeningVelocity(self.getY(), node.getY(), desired);
        self.setDeltaMovement(desired); CompanionSystemLog.aquatic(self, "VELOCITY", "desired=" + desired);
    }
    private static void face(CompanionPlayer self, Vec3 direction, boolean node) {
        if (direction == null || !Double.isFinite(direction.lengthSqr()) || direction.lengthSqr() <= 1.0E-12) return;
        double horizontal = direction.horizontalDistance(); if (!node && horizontal <= 1.0E-6) return;
        if (!isVerticalColumn(direction) && horizontal > 1.0E-6) { float bodyYaw = targetYaw(self.getYRot(), direction); self.setYRot(bodyYaw); self.yBodyRot = smoothYaw(self.yBodyRot, bodyYaw, 12.0F); self.yHeadRot = smoothYaw(self.yHeadRot, bodyYaw, 18.0F); }
        float pitch = node ? (float) -Math.toDegrees(Math.atan2(direction.y, Math.max(horizontal, 1.0E-6))) : 0.0F; self.setXRot(clampPitch(smoothPitch(self.getXRot(), pitch)));
    }
    public static float targetYaw(float current, Vec3 direction) {
        if (direction == null || isVerticalColumn(direction)) return current;
        return smoothYaw(current, (float) Math.toDegrees(Math.atan2(-direction.x, direction.z)), 12.0F);
    }
    public static float smoothYaw(float current, float target, float maxStep) {
        float delta = (target - current) % 360.0F; if (delta > 180.0F) delta -= 360.0F; if (delta < -180.0F) delta += 360.0F;
        float next = current + Math.max(-maxStep, Math.min(maxStep, delta)); return next > 180.0F ? next - 360.0F : next < -180.0F ? next + 360.0F : next;
    }
    public static float smoothPitch(float current, float target) { return current + Math.max(-6.0F, Math.min(6.0F, target - current)); }
    public static float clampPitch(float pitch) { return Math.max(-45.0F, Math.min(45.0F, pitch)); }
    public static boolean shouldCenterPull(AquaticContext.Access access, BlockPos feet) { return access.waterAt(feet); }
    public static boolean isTunnelHandoff(AquaticContext.Access access, BlockPos feet) {
        return access.clearAt(feet) && !access.clearAt(feet.above()) && (access.waterAt(feet) || AquaticContext.isSupportedDryTunnel(access, feet));
    }
    public static boolean isNarrow(AquaticContext.Access access, BlockPos feet) {
        return access.waterAt(feet) && (!access.clearAt(feet.above()) || access.solidAt(feet.north()) || access.solidAt(feet.south()) || access.solidAt(feet.east()) || access.solidAt(feet.west()));
    }
    public static Vec3 centerPull(Vec3 velocity, Vec3 center, Vec3 position) {
        double dx = center.x - position.x, dz = center.z - position.z; return new Vec3(velocity.x + dx * CENTER_PULL, velocity.y, velocity.z + dz * CENTER_PULL);
    }
    static Vec3 bobbingVelocity(Vec3 velocity, double vertical) { return new Vec3(velocity.x, vertical, velocity.z); }
    public static Vec3 surfaceBreathVelocity(Vec3 velocity) { Vec3 current = velocity == null ? Vec3.ZERO : velocity; return new Vec3(current.x, Math.max(SURFACE_BREATH_VY, Double.isFinite(current.y) ? current.y : 0.0), current.z); } private static void ensureSurfaceBreath(CompanionPlayer self) { self.setDeltaMovement(surfaceBreathVelocity(self.getDeltaMovement())); self.setJumping(true); }
    public static Vec3 magmaLockVelocity(double ignored) { return new Vec3(0.0, -0.06, 0.0); }
    private static void markAscent(CompanionPlayer self, Vec3 direction, boolean underwater) {
        CompanionBlackboard board = self.getBlackboard(); board.aiControlledAscent = underwater && direction.y > 0.0; board.aiAscentDirection = direction; }
    public static boolean shouldClearShore(boolean inWater, boolean grounded, boolean targetInWater, boolean targetNull, boolean shoreWater) {
        return targetNull || targetInWater || !inWater && grounded && !shoreWater; }
    public static double divingVerticalSpeed(double dy) { return Double.isFinite(dy) ? Math.max(-0.22, Math.min(0.22, dy * 0.12)) : 0.0; }
    public static double underwaterVerticalSpeed(double dy) { return Double.isFinite(dy) ? Math.max(-ASCENT_CAP, Math.min(ASCENT_CAP, dy * 0.14)) : 0.0; }
    public static boolean isVerticalColumn(Vec3 direction) {
        return direction != null && Double.isFinite(direction.lengthSqr()) && direction.horizontalDistanceSqr() < 0.1225;
    }
    public static double verticalColumnSpeed(Vec3 direction) {
        return isVerticalColumn(direction) && Double.isFinite(direction.y) && direction.y != 0.0
                ? Math.copySign(ASCENT_CAP, direction.y) : underwaterVerticalSpeed(direction.y);
    }
    public static Vec3 clampOpeningVelocity(double selfY, double nodeY, Vec3 velocity) {
        return selfY > nodeY + 0.12 && velocity.y > 0.0 ? new Vec3(velocity.x, 0.0, velocity.z) : velocity;
    }
    public static double upwardAscentCap(double vy) { return Math.min(vy, ASCENT_CAP); }
    public static boolean shouldSprintSwim(double distance, double followDistance) { return distance > followDistance + 2.5; }
    public static double horizontalSpeedLimit(double distance, double followDistance) {
        return distance <= followDistance + 1.5 ? AquaticContext.NEAR_HORIZONTAL_SPEED : AquaticContext.NON_SPRINT_HORIZONTAL_SPEED; }
    public static Vec3 steeringVelocity(Vec3 current, Vec3 direction, double vertical, double maxSpeed, boolean sprint) {
        if (isVerticalColumn(direction)) return sprint ? cap3D(new Vec3(0.0, vertical, 0.0), AquaticContext.SPRINT_SWIM_MAX_SPEED) : new Vec3(0.0, vertical, 0.0);
        double lengthSqr = direction.lengthSqr(); Vec3 unit = Double.isFinite(lengthSqr) && lengthSqr > 1.0E-12 ? direction.normalize() : Vec3.ZERO;
        double speed = sprint ? AquaticContext.SPRINT_SWIM_MAX_SPEED : maxSpeed;
        Vec3 desired = new Vec3(unit.x * speed, vertical, unit.z * speed), flat = new Vec3(unit.x, 0.0, unit.z);
        if (flat.lengthSqr() > 1.0E-12) { flat = flat.normalize(); Vec3 currentFlat = new Vec3(current.x, 0.0, current.z); desired = desired.add(currentFlat.subtract(flat.scale(currentFlat.dot(flat))).scale(LATERAL_DAMPING)); }
        return sprint ? cap3D(desired, AquaticContext.SPRINT_SWIM_MAX_SPEED) : capHorizontal(desired, maxSpeed);
    }
    public static Vec3 capHorizontal(Vec3 velocity, double maxSpeed) { double horizontal = velocity.horizontalDistance(); return horizontal <= maxSpeed || horizontal < 1.0E-6 ? velocity : new Vec3(velocity.x * maxSpeed / horizontal, velocity.y, velocity.z * maxSpeed / horizontal); }
    public static Vec3 cap3D(Vec3 velocity, double maxSpeed) {
        double length = velocity.length(); return length <= maxSpeed || length < 1.0E-6 ? velocity : velocity.scale(maxSpeed / length);
    }
    public static double clampSurfaceVy(double vy) { return Math.max(-SURFACE_VY, Math.min(SURFACE_VY, vy)); }
    public static boolean shouldShoreHop(Vec3 velocity, boolean horizontalCollision) { return horizontalCollision && velocity != null && Double.isFinite(velocity.y) && velocity.y <= SHORE_RISING; }
    public static Vec3 capShoreExitVelocity(Vec3 velocity) { return velocity == null ? Vec3.ZERO : new Vec3(velocity.x, Double.isFinite(velocity.y) ? Math.min(velocity.y, SHORE_HOP) : 0.0, velocity.z); } public static Vec3 shoreHopVelocity(Vec3 velocity) { if (velocity == null) return Vec3.ZERO; double x = Double.isFinite(velocity.x) ? velocity.x : 0.0, z = Double.isFinite(velocity.z) ? velocity.z : 0.0, horizontal = Math.hypot(x, z); if (horizontal > 0.0 && horizontal < SHORE_CARRY) { x *= SHORE_CARRY / horizontal; z *= SHORE_CARRY / horizontal; } return new Vec3(x, SHORE_HOP, z); }
    public static Vec3 shoreHopVelocity(Vec3 velocity, Vec3 direction) { Vec3 base = shoreHopVelocity(velocity); if (direction == null || !Double.isFinite(direction.horizontalDistanceSqr()) || direction.horizontalDistanceSqr() <= 1.0E-12) return base; double length = direction.horizontalDistance(), speed = Math.max(SHORE_CARRY, base.horizontalDistance()); return new Vec3(direction.x / length * speed, SHORE_HOP, direction.z / length * speed); }
}
