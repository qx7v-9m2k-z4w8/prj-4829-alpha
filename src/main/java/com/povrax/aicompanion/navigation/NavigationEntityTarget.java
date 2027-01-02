package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.navigation.aquatic.AquaticEntityTarget;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Entity-neutral target geometry for ground and terrain route adapters. */
public final class NavigationEntityTarget {
    private NavigationEntityTarget() {
    }

    public static BlockPos groundGoal(ServerLevel level, LivingEntity target) {
        if (level == null || target == null) return null;
        BlockPos pos = target.blockPosition();
        boolean airborne = !target.onGround() && !AquaticEntityTarget.inWater(level, target);
        return VanillaPathfinder.resolveGroundGoal(pos, groundColumns(pos, target.getBoundingBox()), airborne,
                column -> level.isLoaded(column)
                        && !level.getBlockState(column).getCollisionShape(level, column).isEmpty());
    }

    public static List<BlockPos> groundColumns(BlockPos target, AABB box) {
        List<BlockPos> columns = new ArrayList<>();
        columns.add(target);
        add(columns, target.getY(), box.minX, box.minZ);
        add(columns, target.getY(), box.minX, box.maxZ);
        add(columns, target.getY(), box.maxX, box.minZ);
        add(columns, target.getY(), box.maxX, box.maxZ);
        return List.copyOf(columns);
    }

    private static void add(List<BlockPos> columns, int y, double x, double z) {
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!columns.contains(pos)) columns.add(pos);
    }

    public static boolean disconnected(LivingEntity target) {
        return target instanceof net.minecraft.server.level.ServerPlayer player && player.hasDisconnected();
    }
}
