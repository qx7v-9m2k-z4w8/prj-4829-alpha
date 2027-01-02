package com.povrax.aicompanion.navigation.aquatic;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Pure depth and cooperative-magma geometry shared by the aquatic emergency controller. */
public final class AquaticEmergencyPolicy {
    public static final double SURFACE_DISTANCE = 3.0;
    private AquaticEmergencyPolicy() {}
    public record CoopTarget(BlockPos magma, BlockPos stand) {}

    public static boolean surfaceRefillAllowed(double selfDepth, double targetDepth) {
        return nearSurface(selfDepth) || nearSurface(targetDepth);
    }
    public static boolean surfaceRefillAllowed(ServerPlayer self, LivingEntity target,
                                                AquaticContext.Access access) {
        return self != null && surfaceRefillAllowed(depth(self, access),
                target == null ? Double.NaN : depth(target, access));
    }
    public static boolean surfaceRefillAllowed(ServerPlayer self, LivingEntity target,
                                                AquaticContext.Access access, BlockPos surface) {
        if (self == null || surface == null) return false;
        return nearSurface(Math.abs(verticalDepth(self, surface)))
                || target != null && nearSurface(Math.abs(verticalDepth(target, surface)));
    }
    public static boolean nearSurface(double depth) {
        return Double.isFinite(depth) && depth >= 0.0 && depth <= SURFACE_DISTANCE;
    }
    public static double depth(LivingEntity entity, AquaticContext.Access access) {
        BlockPos surface = openSurfaceInColumn(access, entity.blockPosition(), entity.level().getMaxBuildHeight());
        return surface == null ? Double.NaN : Math.max(0.0, verticalDepth(entity, surface));
    }
    public static BlockPos openSurfaceInColumn(AquaticContext.Access access, BlockPos feet, int maxBuildHeight) {
        for (int y = feet.getY(); y < maxBuildHeight; y++) {
            BlockPos pos = new BlockPos(feet.getX(), y, feet.getZ());
            if (AquaticContext.isOpenWaterSurface(access, pos)) return pos.immutable();
        }
        return null;
    }
    private static double verticalDepth(LivingEntity entity, BlockPos surface) {
        return surface.getY() + 1.0 - entity.getY();
    }
    public static boolean cooperativePose(Pose pose) { return pose == Pose.STANDING || pose == Pose.CROUCHING; }

    /** Selects only an underwater standing/crouching target's own adjacent magma column. */
    public static CoopTarget cooperativeTarget(CompanionPlayer self, LivingEntity target,
                                                AquaticContext.Access access) {
        if (target == null || !AquaticContext.isTargetUnderwater(self.serverLevel(), target)
                || !cooperativePose(target.getPose())) return null;
        BlockPos feet = target.blockPosition();
        List<BlockPos> magmas = new ArrayList<>();
        addMagma(magmas, access, feet.below());
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            addMagma(magmas, access, feet.relative(direction).below());
            addMagma(magmas, access, feet.relative(direction));
        }
        CoopTarget best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (BlockPos magma : magmas) {
            BlockPos stand = cooperativeStand(access, magma, self.position());
            if (stand == null) continue;
            double distance = self.position().distanceToSqr(stand.getBottomCenter());
            if (distance < bestDistance) { best = new CoopTarget(magma, stand); bestDistance = distance; }
        }
        return best;
    }

    /** The only valid cooperative stand is directly above the selected magma. */
    public static BlockPos cooperativeStand(AquaticContext.Access access, BlockPos magma, Vec3 origin) {
        BlockPos direct = magma.above();
        return isMagmaStand(access, direct) ? direct : null;
    }
    public static boolean isMagmaStand(AquaticContext.Access access, BlockPos pos) {
        return access.isLoaded(pos) && access.isLoaded(pos.above()) && access.waterAt(pos)
                && access.clearAt(pos) && access.clearAt(pos.above())
                && !AquaticContext.isMagmaHazard(access, pos) && !AquaticContext.isMagmaHazard(access, pos.above())
                && AquaticAStarPathfinder.isMagmaOxygen(access, pos.below())
                && (AquaticAStarPathfinder.isNode(access, pos) || AquaticContext.isDownwardBubble(access, pos));
    }
    /** Includes the magma, its standing block, and the upper bubble column; never adjacent columns. */
    public static boolean isMagmaColumn(BlockPos magma, BlockPos pos) {
        return magma != null && (pos.equals(magma) || pos.equals(magma.above()) || pos.equals(magma.above(2)));
    }
    private static void addMagma(List<BlockPos> magmas, AquaticContext.Access access, BlockPos pos) {
        if (access.isLoaded(pos) && access.stateAt(pos) != null && access.stateAt(pos).is(Blocks.MAGMA_BLOCK)
                && !magmas.contains(pos)) magmas.add(pos.immutable());
    }
}
