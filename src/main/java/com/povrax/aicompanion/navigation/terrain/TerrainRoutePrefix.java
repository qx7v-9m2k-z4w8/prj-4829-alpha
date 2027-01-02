package com.povrax.aicompanion.navigation.terrain;

import com.povrax.aicompanion.navigation.VanillaPathfinder;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.function.Predicate;

/** Prefix validation that retains legal one-block upward parkour transitions. */
public final class TerrainRoutePrefix {
    private TerrainRoutePrefix() {
    }

    public static boolean isUpwardParkourStep(BlockPos previous, BlockPos next) {
        if (previous == null || next == null || next.getY() != previous.getY() + 1) return false;
        int dx = next.getX() - previous.getX(), dz = next.getZ() - previous.getZ();
        return Math.abs(dx) + Math.abs(dz) > 0 && Math.max(Math.abs(dx), Math.abs(dz)) <= 4;
    }

    /** Check the landing column and the swept gap without rejecting an upward diagonal corner. */
    public static boolean validUpwardStep(BlockPos previous, BlockPos next,
                                          Predicate<BlockPos> passable, Predicate<BlockPos> supported) {
        if (!isUpwardParkourStep(previous, next) || !passable.test(next) || !passable.test(next.above())
                || !supported.test(next.below())) return false;
        int dx = next.getX() - previous.getX(), dz = next.getZ() - previous.getZ();
        int steps = Math.max(Math.abs(dx), Math.abs(dz));
        for (int i = 1; i < steps; i++) {
            BlockPos mid = new BlockPos(previous.getX() + (int) Math.round(dx * (double) i / steps),
                    previous.getY(), previous.getZ() + (int) Math.round(dz * (double) i / steps));
            if (!passable.test(mid) || !passable.test(mid.above())) return false;
        }
        if (Math.abs(dx) == 1 && Math.abs(dz) == 1) {
            BlockPos sideX = new BlockPos(next.getX(), next.getY(), previous.getZ());
            BlockPos sideZ = new BlockPos(previous.getX(), next.getY(), next.getZ());
            return passable.test(sideX) || passable.test(sideZ);
        }
        return true;
    }

    /** Validate a complete fallback route, using ordinary rules except for upward parkour edges. */
    public static boolean validRoute(List<BlockPos> route, BlockPos start,
                                     Predicate<BlockPos> passable, Predicate<BlockPos> supported) {
        if (route == null || start == null || route.isEmpty()) return false;
        BlockPos previous = start;
        for (BlockPos node : route) {
            if (node == null) return false;
            boolean valid = isUpwardParkourStep(previous, node)
                    ? validUpwardStep(previous, node, passable, supported)
                    : VanillaPathfinder.validFallbackRoute(List.of(node), previous,
                    pos -> passable.test(pos), pos -> supported.test(pos));
            if (!valid) return false;
            previous = node;
        }
        return true;
    }
}
