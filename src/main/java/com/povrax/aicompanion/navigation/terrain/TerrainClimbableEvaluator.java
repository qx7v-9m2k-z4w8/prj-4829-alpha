package com.povrax.aicompanion.navigation.terrain;

import com.povrax.aicompanion.navigation.terrain.DiagonalStepEvaluator.Edge;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** Cardinal and vertical edges for ladders, scaffolding and vine columns. */
public final class TerrainClimbableEvaluator {
    private TerrainClimbableEvaluator() {
    }

    public static List<Edge> neighbors(TerrainContext.Access access, BlockPos from) {
        if (access == null || from == null) return List.of();
        List<Edge> result = new ArrayList<>(6);
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
            if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) continue;
            BlockPos to = from.offset(dx, dy, dz).immutable();
            if (!isClimbableEdge(access, from, to)) continue;
            double cost = TerrainContext.WALK_ONE_BLOCK_COST + TerrainContext.avoidanceCost(access, to);
            if (cost < TerrainContext.COST_INF && Double.isFinite(cost)) {
                result.add(new Edge(from.immutable(), to, cost));
            }
        }
        return result;
    }

    /** Only a cardinal/vertical transition with a climbable endpoint and two valid body nodes is eligible. */
    public static boolean isClimbableEdge(TerrainContext.Access access, BlockPos from, BlockPos to) {
        if (access == null || from == null || to == null) return false;
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        if (Math.abs(dx) + Math.abs(dy) + Math.abs(dz) != 1) return false;
        if (!climbable(access, from) && !climbable(access, to)) return false;
        return TerrainContext.canStand(access, from) && TerrainContext.canStand(access, to);
    }

    private static boolean climbable(TerrainContext.Access access, BlockPos pos) {
        return access.isLoaded(pos) && ClimbableBlockPolicy.isClimbable(access.stateAt(pos));
    }
}
