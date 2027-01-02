package com.povrax.aicompanion.navigation.aquatic;
import com.povrax.aicompanion.core.CompanionPlayer; import com.povrax.aicompanion.core.CompanionSystemLog; import net.minecraft.core.BlockPos; import net.minecraft.core.Direction; import net.minecraft.server.level.ServerPlayer; import net.minecraft.tags.FluidTags; import net.minecraft.world.effect.MobEffectInstance; import net.minecraft.world.effect.MobEffects; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.Pose; import net.minecraft.world.level.block.Blocks; import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;
/** Server-side oxygen, Water Breathing and thermal/bubble emergency policy. */
public final class AquaticHazardAndAir {
    public static final int AIR_SURFACE_TRIGGER = 45;
    public static final double LIFE_VEST_DEPTH = 2.5;
    public static final double CONTROLLER_APPROACH_DISTANCE = 1.5;
    private final AquaticContext context;
    private final AquaticMagmaCache magmaCache = new AquaticMagmaCache();
    private boolean airSurfacing, waterBreathingSurfacing, magmaRefill, lifeVestActive;
    private BlockPos airTarget;

    public AquaticHazardAndAir() { this(null); }
    public AquaticHazardAndAir(AquaticContext context) { this.context = context; }
    private AquaticContext context(CompanionPlayer self) { return context != null ? context : new AquaticContext(self); }
    public boolean isAirSurfacing() { return airSurfacing; }
    public boolean isWaterBreathingSurfacing() { return waterBreathingSurfacing; }
    public boolean isMagmaRefill() { return magmaRefill; }
    public boolean isLifeVestActive() { return lifeVestActive; }
    public void reset() { clearAir(); magmaCache.clear(); }
    public EmergencyIntent tick(CompanionPlayer self) { return tick(self, null, self.position()); }
    /** Active magma/cooperative intents are resolved before any hazard escape can win. */
    public EmergencyIntent tick(CompanionPlayer self, LivingEntity target, Vec3 targetPos) {
        AquaticContext.Access access = context(self).access();
        AquaticEmergencyPolicy.CoopTarget coop = AquaticEmergencyPolicy.cooperativeTarget(self, target, access);
        MobEffectInstance breathing = self.hasEffect(MobEffects.WATER_BREATHING) ? self.getEffect(MobEffects.WATER_BREATHING) : null;
        if (shouldCancelAirForWaterBreathing(breathing == null ? 0 : breathing.getDuration(), coop != null)) { clearAir(); return null; }
        int air = self.getAirSupply(), maxAir = self.getMaxAirSupply(); CompanionSystemLog.aquaticHeartbeat(self, "HAZARD_AIR", "air=" + air + "/" + maxAir);
        BlockPos activeMagma = magmaRefill && airTarget != null ? airTarget.below() : null;
        if (magmaRefill) {
            if (!validMagmaTarget(self, access)) {
                magmaRefill = false; airTarget = null; activeMagma = null;
                magmaCache.invalidate(self.getUUID());
            } else if (air < maxAir) return CompanionSystemLog.intent(self, magmaIntent(airTarget));
            else clearAir();
        }
        if (coop != null) return CompanionSystemLog.intent(self, new EmergencyIntent(Kind.MAGMA_COOP, coop.stand(), false, true, false));
        EmergencyIntent hazard = hazard(self, target, targetPos, access, activeMagma);
        if (hazard != null && (!self.isInWater() && !self.isEyeInFluid(FluidTags.WATER)
                || lifeVestActive || airSurfacing || waterBreathingSurfacing)) return CompanionSystemLog.intent(self, hazard);
        if (!self.isInWater() && !self.isEyeInFluid(FluidTags.WATER)) { clearAir(); return null; }
        if (lifeVestActive) {
            if (shouldHoldLifeVest(true, air, maxAir)) return CompanionSystemLog.intent(self, lifeVestIntent());
            clearAir(); return null;
        }
        if (airSurfacing || waterBreathingSurfacing) {
            if (shouldStopAir(self, access, air, maxAir)) clearAir();
            else {
                EmergencyIntent intent = airIntent(self, target, access);
                if (intent != null) return CompanionSystemLog.intent(self, intent);
                clearAir(); return null;
            }
        }
        if (!airSurfacing && !waterBreathingSurfacing && !magmaRefill) {
            EmergencyIntent intent = null;
            if ((air < maxAir && self.isInWater()) || (air < maxAir && waterBreathingDemand(self, access)))
                intent = airIntent(self, target, access);
            if (intent != null) {
                if (intent.kind() == Kind.MAGMA_OXYGEN) return CompanionSystemLog.intent(self, intent);
                if (hazard != null) { clearAir(); return CompanionSystemLog.intent(self, hazard); }
                return CompanionSystemLog.intent(self, intent);
            }
        }
        return CompanionSystemLog.intent(self, hazard);
    }
    private boolean shouldStopAir(CompanionPlayer self, AquaticContext.Access access, int air, int maxAir) {
        if (magmaRefill) return air >= maxAir;
        if (waterBreathingSurfacing && !shouldStartAirSurface(air)) return waterBreathingRecovered(self, access);
        return air >= maxAir;
    }
    private EmergencyIntent airIntent(CompanionPlayer self, LivingEntity target, AquaticContext.Access access) {
        if (magmaRefill && !validMagmaTarget(self, access)) {
            magmaRefill = false; airTarget = null; magmaCache.invalidate(self.getUUID());
        }
        if (magmaRefill) return magmaIntent(airTarget);
        if (lifeVestActive) return lifeVestIntent();
        BlockPos surface = AquaticEmergencyPolicy.openSurfaceInColumn(access, self.blockPosition(), self.serverLevel().getMaxBuildHeight());
        double depth = surface == null ? Double.NaN : surface.getY() + 1.0 - self.getY();
        boolean breathingDemand = waterBreathingDemand(self, access);
        Vec3 eye = self.getEyePosition();
        double surfaceDistance = surface == null ? Double.NaN : eye.distanceTo(surface.above().getBottomCenter());
        long tick = self.serverLevel().getServer().getTickCount();
        BlockPos magma = magmaCache.find(self.getUUID(), self.serverLevel(), tick, access, eye);
        double magmaDistance = magma == null ? Double.POSITIVE_INFINITY : eye.distanceTo(magma.above().getBottomCenter());
        boolean surfaceReady = shouldStartLifeVest(self.getAirSupply(), self.getMaxAirSupply(), depth, breathingDemand, surfaceDistance);
        boolean magmaReady = magma != null && self.getAirSupply() < self.getMaxAirSupply()
                && shouldStartMagmaOxygen(self.getAirSupply(), magmaDistance);
        if (surfaceReady && (breathingDemand || !magmaReady || !useMagmaOxygen(eye, surface, magma))) {
            lifeVestActive = true; airSurfacing = true; waterBreathingSurfacing = breathingDemand;
            magmaRefill = false; airTarget = null; return lifeVestIntent();
        }
        if (magmaReady) {
            magmaRefill = true; airSurfacing = true; waterBreathingSurfacing = breathingDemand;
            airTarget = magma.above(); return magmaIntent(airTarget);
        }
        airTarget = null; airSurfacing = false; waterBreathingSurfacing = false; return null;
    }
    static EmergencyIntent magmaIntent(BlockPos stand) { return new EmergencyIntent(Kind.MAGMA_OXYGEN, stand, false, false, false); }
    private EmergencyIntent lifeVestIntent() { return new EmergencyIntent(Kind.LIFE_VEST, null, false, false, true); }
    public static double ownColumnDepth(AquaticContext.Access access, BlockPos feet, double entityY, int maxBuildHeight) {
        BlockPos surface = AquaticEmergencyPolicy.openSurfaceInColumn(access, feet, maxBuildHeight);
        return surface == null ? Double.NaN : surface.getY() + 1.0 - entityY;
    }
    private boolean validMagmaTarget(CompanionPlayer self, AquaticContext.Access access) {
        return airTarget != null && AquaticEmergencyPolicy.isMagmaStand(access, airTarget)
                && AquaticAStarPathfinder.isMagmaOxygen(access, airTarget.below());
    }
    public static boolean useMagmaOxygen(Vec3 origin, BlockPos surface, BlockPos magma) {
        if (magma == null) return false;
        if (surface == null) return true;
        return origin.distanceToSqr(magma.above().getBottomCenter()) < origin.distanceToSqr(surface.above().getBottomCenter());
    }
    public static boolean shouldCancelAirForWaterBreathing(int duration, boolean cooperative) { return duration > 100 && !cooperative; }
    private static boolean waterBreathingDemand(CompanionPlayer self, AquaticContext.Access access) {
        if (!self.isEyeInFluid(FluidTags.WATER) || !self.hasEffect(MobEffects.WATER_BREATHING)) return false;
        MobEffectInstance effect = self.getEffect(MobEffects.WATER_BREATHING);
        double depth = ownColumnDepth(access, self.blockPosition(), self.getY(), self.serverLevel().getMaxBuildHeight());
        return effect != null && shouldSurfaceForWaterBreathing(effect.getDuration(), depth);
    }
    private static boolean waterBreathingRecovered(CompanionPlayer self, AquaticContext.Access access) {
        if (!self.hasEffect(MobEffects.WATER_BREATHING)) return true;
        MobEffectInstance effect = self.getEffect(MobEffects.WATER_BREATHING);
        if (effect == null) return true;
        double depth = ownColumnDepth(access, self.blockPosition(), self.getY(), self.serverLevel().getMaxBuildHeight());
        return Double.isFinite(depth) && depth >= 0.0 && shouldResumeWaterBreathing(true, effect.getDuration(), depth);
    }
    private void clearAir() {
        airSurfacing = false; waterBreathingSurfacing = false; magmaRefill = false; lifeVestActive = false; airTarget = null;
    }
    private static EmergencyIntent hazard(CompanionPlayer self, LivingEntity target, Vec3 targetPos,
                                          AquaticContext.Access access, BlockPos excludedMagma) {
        BlockPos feet = self.blockPosition();
        BlockPos hazard = nearbyHazard(access, feet, excludedMagma);
        Vec3 destination = targetPos != null ? targetPos : target == null ? null : target.position();
        if (hazard == null && target != null && destination != null && self.position().distanceTo(destination) <= CONTROLLER_APPROACH_DISTANCE)
            hazard = nearbyHazard(access, target.blockPosition(), excludedMagma);
        boolean hazardAtFeet = isHazard(access, feet) && !AquaticEmergencyPolicy.isMagmaColumn(excludedMagma, feet);
        boolean hazardBelow = isHazard(access, feet.below()) && !AquaticEmergencyPolicy.isMagmaColumn(excludedMagma, feet.below());
        double heightAboveHazard = self.getY() - (feet.below().getY() + 1.0);
        boolean underfoot = isUnderfoot(hazardAtFeet, hazardBelow, heightAboveHazard);
        if (hazard == null && !underfoot) return null;
        double distance = hazard == null ? 0.0 : self.position().distanceTo(hazard.getBottomCenter());
        if (!withinApproach(distance, underfoot)) return null;
        boolean swimmingPose = self.hasPose(Pose.SWIMMING);
        boolean thermalUnderfoot = isHazard(access, feet) && !AquaticEmergencyPolicy.isMagmaColumn(excludedMagma, feet)
                || isHazard(access, feet.below()) && !AquaticEmergencyPolicy.isMagmaColumn(excludedMagma, feet.below());
        boolean swimming = swimmingPose && !thermalUnderfoot;
        boolean crouch = !swimmingPose && (underfoot || shouldCrouchForMagma(self.isInWater(), distance));
        BlockPos origin = hazard == null ? feet : hazard;
        BlockPos escape = escapeDestination(self.position(), origin, pos -> safeWater(access, pos));
        return new EmergencyIntent(Kind.HAZARD, escape, crouch, true, swimming);
    }
    static BlockPos nearbyHazard(AquaticContext.Access access, BlockPos center, BlockPos excludedMagma) {
        BlockPos best = null;
        double bestDistance = CONTROLLER_APPROACH_DISTANCE * CONTROLLER_APPROACH_DISTANCE;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-1, -1, -1), center.offset(1, 1, 1))) {
            if (!isHazard(access, pos) || AquaticEmergencyPolicy.isMagmaColumn(excludedMagma, pos)) continue;
            double distance = center.getCenter().distanceToSqr(pos.getCenter());
            if (distance <= bestDistance && (best == null || distance < bestDistance)) { best = pos.immutable(); bestDistance = distance; }
        }
        return best;
    }
    private static boolean isHazard(AquaticContext.Access access, BlockPos pos) {
        return AquaticContext.isMagmaHazard(access, pos)
                && (access.stateAt(pos) == null || !access.stateAt(pos).is(Blocks.MAGMA_BLOCK));
    }
    private static boolean safeWater(AquaticContext.Access access, BlockPos pos) {
        return access.isLoaded(pos.above()) && access.isLoaded(pos.below()) && AquaticContext.isSwimmable(access, pos)
                && access.clearAt(pos.above()) && isSafeEscapeWater(true, true,
                AquaticContext.isDownwardBubble(access, pos) || AquaticContext.isDownwardBubble(access, pos.below()),
                AquaticContext.isMagmaHazard(access, pos) || AquaticContext.isMagmaHazard(access, pos.below()));
    }
    /** Generic unrelated thermal-hazard escape; magma blocks and bubbles never reach this path. */
    public static BlockPos escapeDestination(Vec3 origin, BlockPos hazard, Predicate<BlockPos> safe) {
        BlockPos nearest = null;
        double best = Double.MAX_VALUE;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos candidate = hazard.above().relative(direction);
            if (!safe.test(candidate)) continue;
            double distance = origin.distanceToSqr(candidate.getCenter());
            if (distance < best) { best = distance; nearest = candidate.immutable(); }
        }
        return nearest;
    }
    public static boolean surfaceRefillAllowed(double selfDepth, double targetDepth) {
        return AquaticEmergencyPolicy.surfaceRefillAllowed(selfDepth, targetDepth);
    }
    public static boolean shouldStartAirSurface(int airSupply) { return airSupply <= AIR_SURFACE_TRIGGER; }
    public static int requiredAirTicks(double dist) {
        if (Double.isNaN(dist) || dist < 0.0) return 45;
        if (dist == Double.POSITIVE_INFINITY) return 240;
        return (int) Math.max(45.0, Math.min(240.0, Math.ceil(dist * 10.0) + 50.0));
    }
    public static boolean shouldStartAirSurface(int airSupply, double dist) { return airSupply <= requiredAirTicks(dist); }
    public static boolean shouldStartMagmaOxygen(int airSupply, double dist) {
        return airSupply <= Math.max(150, requiredAirTicks(dist) + 40);
    }
    public static boolean shouldResumeAfterAirSurface(int airSupply, int maxAir) { return airSupply >= maxAir; }
    public static boolean shouldHoldAirSurfacing(boolean active, int airSupply, int maxAir) { return active && airSupply < maxAir; }
    public static boolean shouldStartLifeVest(int airSupply, int maxAir, double depth, boolean waterBreathingInsufficient) {
        return airSupply < maxAir && (shouldStartAirSurface(airSupply) || waterBreathingInsufficient)
                && Double.isFinite(depth) && depth >= 0.0 && depth <= LIFE_VEST_DEPTH;
    }
    public static boolean shouldStartLifeVest(int airSupply, int maxAir, double depth,
                                              boolean waterBreathingInsufficient, double distance) {
        return airSupply < maxAir && (waterBreathingInsufficient || shouldStartAirSurface(airSupply, distance))
                && Double.isFinite(depth) && depth >= 0.0 && depth <= LIFE_VEST_DEPTH;
    }
    public static boolean shouldHoldLifeVest(boolean active, int airSupply, int maxAir) { return active && airSupply < maxAir; }
    public static int requiredTicks(double depth) { return (int) Math.ceil(depth) * 8 + 60; }
    public static boolean shouldSurfaceForWaterBreathing(int remainingDuration, double depth) {
        return Double.isFinite(depth) && depth >= 0.0 && remainingDuration <= requiredTicks(depth);
    }
    public static boolean shouldResumeWaterBreathing(boolean hasEffect, int remainingDuration, double depth) {
        return hasEffect && Double.isFinite(depth) && depth >= 0.0 && remainingDuration > requiredTicks(depth);
    }
    public static boolean withinApproach(double distance, boolean underfoot) {
        return underfoot || Double.isFinite(distance) && distance >= 0.0 && distance <= CONTROLLER_APPROACH_DISTANCE;
    }
    public static boolean shouldCrouchForMagma(boolean inWater, double distance) {
        return inWater && Double.isFinite(distance) && distance >= 0.0 && distance <= CONTROLLER_APPROACH_DISTANCE;
    }
    public static boolean shouldCrouchInWater(boolean swimming, boolean underfoot) { return underfoot && !swimming; }
    public static boolean isUnderfoot(boolean hazardAtFeet, boolean hazardBelow, double heightAboveHazard) {
        return hazardAtFeet || hazardBelow && Double.isFinite(heightAboveHazard) && heightAboveHazard <= 0.0;
    }
    public static boolean shouldHoldShift(boolean hazard, boolean safeWater) { return hazard || !safeWater; }
    public static boolean isSafeEscapeWater(boolean water, boolean clear, boolean downwardBubble, boolean magma) {
        return water && clear && !downwardBubble && !magma;
    }

    public enum Kind { AIR, LIFE_VEST, HAZARD, MAGMA_OXYGEN, MAGMA_COOP }
    public record EmergencyIntent(Kind kind, BlockPos escape, boolean crouch, boolean shift, boolean swimming) {
        public EmergencyIntent(Kind kind, BlockPos escape, boolean crouch, boolean shift) {
            this(kind, escape, crouch, shift, kind == Kind.AIR || kind == Kind.LIFE_VEST);
        }
    }
}
