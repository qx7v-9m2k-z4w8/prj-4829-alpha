package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Collision-shape surface heights and the small set of walkable partial blocks. */
public final class TerrainSurfacePolicy {
    public static final double ENCHANTMENT_TABLE_HEIGHT = 0.75;
    public static final double STONECUTTER_HEIGHT = 0.5625;
    public static final double CAMPFIRE_HEIGHT = 0.4375;
    public static final double SCULK_SENSOR_HEIGHT = 0.5;
    public static final double CHEST_HEIGHT = 0.875;
    public static final double END_PORTAL_FRAME_HEIGHT = 0.8125;
    public static final double BOTTOM_SLAB_HEIGHT = 0.5;
    public static final double AUTO_STEP_HEIGHT = 0.60, MAX_JUMP_RISE = 1.25, EARLY_JUMP_LOOKAHEAD = 1.35;
    public static final double OPEN_SUB_BLOCK_GAP = 0.62, STAIR_SLAB_COST = 0.75, ONE_BLOCK_JUMP_COST = 2.4;

    private TerrainSurfacePolicy() {
    }

    /** A full-cube fallback must not hide the physical top of these vanilla blocks. */
    public static double height(BlockState state, double collisionHeight) {
        if (!Double.isFinite(collisionHeight) || state == null) return collisionHeight;
        double physical = physicalHeight(state);
        return physical > 0.0 && collisionHeight >= 1.0 ? physical : collisionHeight;
    }

    public static double surfaceY(BlockPos pos, BlockState state, double collisionHeight) {
        if (pos == null) return Double.NaN;
        double height = height(state, collisionHeight);
        return Double.isFinite(height) ? pos.getY() + Math.max(0.0, height) : Double.NaN;
    }

    public static double surfaceY(BlockPos pos, VoxelShape shape) {
        if (pos == null || shape == null) return Double.NaN;
        return pos.getY() + (shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y));
    }

    public static boolean isAutoStep(double rise) {
        return Double.isFinite(rise) && rise >= 0.0 && rise <= AUTO_STEP_HEIGHT;
    }

    public static boolean isJumpableRise(double rise, boolean validGap) {
        return Double.isFinite(rise) && rise >= 0.0 && rise <= MAX_JUMP_RISE
                && (validGap || rise > AUTO_STEP_HEIGHT);
    }

    public static boolean isEarlyJump(double rise, double edgeDistance) {
        return Double.isFinite(rise) && rise > AUTO_STEP_HEIGHT && rise <= MAX_JUMP_RISE
                && Double.isFinite(edgeDistance) && edgeDistance >= 0.0 && edgeDistance <= EARLY_JUMP_LOOKAHEAD;
    }

    /** Positive clearance is open only at or above the requested sub-block threshold. */
    public static boolean isOpenSubBlockGap(double clearance) {
        return Double.isFinite(clearance) && clearance >= OPEN_SUB_BLOCK_GAP;
    }

    public static boolean isStairOrSlab(BlockState state) {
        return state != null && (state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock);
    }

    /** Final one-block edge cost: a low stair/slab step beats a rising jump. */
    public static double stepCost(BlockState support, double rise, double baseCost) {
        if (!Double.isFinite(rise) || rise < 0.0 || rise > MAX_JUMP_RISE) return Double.POSITIVE_INFINITY;
        if (rise > AUTO_STEP_HEIGHT) return ONE_BLOCK_JUMP_COST;
        return isStairOrSlab(support) ? STAIR_SLAB_COST : baseCost;
    }

    public static BlockState supportState(TerrainContext.Access access, BlockPos pos) {
        if (access == null || pos == null) return null;
        return TerrainContext.canWalkOn(access, pos) && !TerrainContext.fullyPassable(access, pos)
                ? access.stateAt(pos) : access.stateAt(pos.below());
    }

    /** These blocks can be support nodes when their collision shape has a positive top. */
    public static boolean isSurfaceBlock(BlockState state) {
        if (state == null) return false;
        return isNamedSurface(state) || state.getBlock() instanceof SlabBlock;
    }

    public static boolean isWalkableSurface(BlockState state, double collisionHeight) {
        double height = height(state, collisionHeight);
        return isSurfaceBlock(state) && Double.isFinite(height) && height > 0.0;
    }

    private static boolean isNamedSurface(BlockState state) {
        return state.is(Blocks.ENCHANTING_TABLE) || state.is(Blocks.STONECUTTER)
                || state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)
                || state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.CALIBRATED_SCULK_SENSOR)
                || state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.ENDER_CHEST)
                || state.is(Blocks.END_PORTAL_FRAME);
    }

    private static double physicalHeight(BlockState state) {
        if (state.is(Blocks.ENCHANTING_TABLE)) return ENCHANTMENT_TABLE_HEIGHT;
        if (state.is(Blocks.STONECUTTER)) return STONECUTTER_HEIGHT;
        if (state.is(Blocks.CAMPFIRE) || state.is(Blocks.SOUL_CAMPFIRE)) return CAMPFIRE_HEIGHT;
        if (state.is(Blocks.SCULK_SENSOR) || state.is(Blocks.CALIBRATED_SCULK_SENSOR)) return SCULK_SENSOR_HEIGHT;
        if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST) || state.is(Blocks.ENDER_CHEST)) return CHEST_HEIGHT;
        if (state.is(Blocks.END_PORTAL_FRAME)) return END_PORTAL_FRAME_HEIGHT;
        if (state.getBlock() instanceof SlabBlock) {
            SlabType type = state.getValue(SlabBlock.TYPE);
            return type == SlabType.BOTTOM ? BOTTOM_SLAB_HEIGHT : 1.0;
        }
        return 0.0;
    }
}
