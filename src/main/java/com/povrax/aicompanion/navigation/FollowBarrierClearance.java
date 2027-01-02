package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.terrain.ClimbableBlockPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Collision-free space required on the far side of a hand-operated barrier. */
final class FollowBarrierClearance {

    private FollowBarrierClearance() {
    }

    static boolean hasRearClearance(CompanionPlayer self, ServerLevel level, BlockPos pos) {
        return hasRearClearance(self, level, pos, null);
    }

    static boolean hasRearClearance(CompanionPlayer self, ServerLevel level, BlockPos pos, Vec3 routeDirection) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        Vec3 playerSide = routeDirection == null || Math.hypot(routeDirection.x, routeDirection.z) < 1.0E-6
                ? self.position() : pos.getCenter().subtract(routeDirection);
        Direction face = horizontalFace(pos.getCenter(), playerSide);
        boolean trapdoor = state.getBlock() instanceof TrapDoorBlock;
        return rearClearance(pos, face, trapdoor, rear -> isPassable(level, rear));
    }

    static boolean rearClearance(BlockPos pos, Direction face, boolean trapdoor,
                                 Predicate<BlockPos> passable) {
        if (trapdoor) return passable.test(pos.above());
        BlockPos rear = pos.relative(face.getOpposite());
        return passable.test(rear) && passable.test(rear.above());
    }

    static boolean isPassable(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && (ClimbableBlockPolicy.isClimbable(level.getBlockState(pos))
                || level.getBlockState(pos).getCollisionShape(level, pos).isEmpty());
    }

    /** The hit face points from the block toward the player and is always horizontal. */
    static Direction horizontalFace(Vec3 center, Vec3 playerPos) {
        double dx = playerPos.x - center.x;
        double dz = playerPos.z - center.z;
        if (Math.abs(dx) >= Math.abs(dz)) return dx >= 0.0 ? Direction.EAST : Direction.WEST;
        return dz >= 0.0 ? Direction.SOUTH : Direction.NORTH;
    }

    static AABB blockBox(BlockPos pos, boolean door) {
        return door ? new AABB(pos).expandTowards(0.0, 1.0, 0.0) : new AABB(pos);
    }
}
