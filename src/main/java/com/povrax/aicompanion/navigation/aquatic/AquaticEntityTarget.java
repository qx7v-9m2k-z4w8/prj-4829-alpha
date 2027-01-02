package com.povrax.aicompanion.navigation.aquatic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;

/** LivingEntity-compatible aquatic target queries used by both players and mobs. */
public final class AquaticEntityTarget {
    private AquaticEntityTarget() {
    }

    public static boolean inWater(ServerLevel level, LivingEntity target) {
        if (level == null || target == null) return false;
        BlockPos feet = target.blockPosition();
        BlockPos below = BlockPos.containing(target.getX(), target.getY() - 0.6, target.getZ());
        return target.isInWater() || target.isUnderWater() || level.getFluidState(feet).is(FluidTags.WATER)
                || level.getFluidState(below).is(FluidTags.WATER);
    }

    public static boolean underwater(ServerLevel level, LivingEntity target) {
        if (level == null || target == null) return false;
        if (target.isUnderWater()) return true;
        BlockPos feet = target.blockPosition();
        if (target.isInWater() || level.getFluidState(feet).is(FluidTags.WATER)) return false;
        BlockPos below = BlockPos.containing(target.getX(), target.getY() - 0.6, target.getZ());
        return level.getFluidState(feet.below()).is(FluidTags.WATER)
                || level.getFluidState(below).is(FluidTags.WATER);
    }

    public static boolean dryLand(ServerLevel level, LivingEntity target) {
        return target != null && !inWater(level, target) && !underwater(level, target);
    }

    public static boolean hasWater(AquaticContext.Access access, LivingEntity target) {
        if (access == null || target == null) return false;
        BlockPos feet = target.blockPosition();
        BlockPos below = BlockPos.containing(feet.getX(), target.getY() - 0.6, feet.getZ());
        return target.isInWater() || target.isUnderWater() || access.waterAt(feet)
                || access.waterAt(feet.below()) || access.waterAt(below);
    }

    public static boolean surface(LivingEntity target, AquaticContext.Access access) {
        return target != null && hasWater(access, target) && !target.isUnderWater();
    }
}
