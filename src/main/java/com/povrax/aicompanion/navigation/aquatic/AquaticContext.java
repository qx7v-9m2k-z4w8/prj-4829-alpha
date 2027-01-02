package com.povrax.aicompanion.navigation.aquatic;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.function.Predicate;

/** Server-side aquatic queries, clearance geometry and tick-based movement costs. */
public final class AquaticContext {
    public static final double SWIM_ONE_BLOCK_COST = 20.0 / 2.20;
    public static final double SPRINT_SWIM_COST = 20.0 / 5.612;
    public static final float WALL_ADJACENT_PENALTY = 1.5F;
    public static final float SHORE_EXIT_COST = 2.0F;
    public static final double NON_SPRINT_HORIZONTAL_SPEED = 0.09;
    public static final double NEAR_HORIZONTAL_SPEED = 0.06;
    public static final double SPRINT_SWIM_MAX_SPEED = 0.18;
    public static final double VERTICAL_SWIM_SPEED = 0.16;
    private static final double SWIM_BOX_SIZE = 0.6;
    private final ServerPlayer player;
    private final ServerLevel level;
    private final Access access;

    public AquaticContext(CompanionPlayer player) { this(Objects.requireNonNull(player, "player"), player.serverLevel()); }
    public AquaticContext(ServerPlayer player, ServerLevel level) {
        this.player = Objects.requireNonNull(player, "player");
        this.level = Objects.requireNonNull(level, "level");
        this.access = new ServerAccess(this.level);
    }
    public AquaticContext(Access access) { this.player = null; this.level = null; this.access = Objects.requireNonNull(access, "access"); }
    public ServerPlayer player() { return player; }
    public ServerLevel world() { return level; }
    public Access access() { return access; }
    public BlockPos playerFeet() { return player == null ? null : player.blockPosition(); }
    public Vec3 playerHead() { return player == null ? null : player.getEyePosition(); }
    public boolean isSwimmable(BlockPos pos) { return isSwimmable(access, pos); }
    public boolean isOpenWaterSurface(BlockPos pos) { return isOpenWaterSurface(access, pos); }
    public boolean isSupportedShoreExit(BlockPos pos) { return isSupportedShoreExit(access, pos); }
    public boolean isSupportedShoreExit(BlockPos from, BlockPos to) { return isSupportedShoreExit(access, from, to); }
    public boolean isSupportedDryTunnel(BlockPos pos) { return isSupportedDryTunnel(access, pos); }
    public boolean isDownwardBubble(BlockPos pos) { return isDownwardBubble(access, pos); }
    public boolean isMagmaHazard(BlockPos pos) { return isMagmaHazard(access, pos); }
    public boolean fitsSwimBox(BlockPos pos) { return fitsSwimBox(access, pos); }

    public static boolean isSwimmable(Access access, BlockPos pos) {
        return access.isLoaded(pos) && access.waterAt(pos) && access.clearAt(pos)
                && fitsSwimBox(access, pos) && !isDownwardBubble(access, pos)
                && !isMagmaHazard(access, pos) && !isMagmaHazard(access, pos.above());
    }

    public static boolean isOpenWaterSurface(Access access, BlockPos pos) {
        return isSwimmable(access, pos) && access.isLoaded(pos.below()) && access.waterAt(pos.below())
                && isOpenAir(access, pos.above()) && isOpenAir(access, pos.above(2));
    }
    /** Null states are allowed for lightweight test access; real solid states are never open air. */
    public static boolean isOpenAir(Access access, BlockPos pos) {
        BlockState state = access.stateAt(pos);
        return access.isLoaded(pos) && !access.waterAt(pos) && access.clearAt(pos) && (state == null || state.isAir());
    }

    /** Dry feet need support; the head may be open or a colliding one-block tunnel ceiling. */
    public static boolean isSupportedShoreExit(Access access, BlockPos pos) {
        return access.isLoaded(pos) && access.isLoaded(pos.below()) && access.isLoaded(pos.above())
                && !access.waterAt(pos) && !access.waterAt(pos.above()) && access.solidAt(pos.below())
                && access.clearAt(pos) && !isMagmaHazard(access, pos) && !isMagmaHazard(access, pos.above());
    }

    public static boolean isSupportedDryTunnel(Access access, BlockPos pos) {
        return isSupportedShoreExit(access, pos) && !access.clearAt(pos.above());
    }

    /** A shore transition is horizontal and ends at the same Y or one block above. */
    public static boolean isSupportedShoreExit(Access access, BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        return (dy == 0 || dy == 1) && Math.abs(dx) + Math.abs(dz) == 1
                && isSwimmable(access, from) && isSupportedShoreExit(access, to);
    }

    public static boolean isDownwardBubble(Access access, BlockPos pos) { return access.downwardBubbleAt(pos); }
    public static boolean isMagmaHazard(Access access, BlockPos pos) { return access.magmaHazardAt(pos); }
    public static boolean fitsSwimBox(Access access, BlockPos pos) { return access.fitsSwimBox(pos); }
    public static boolean isDownwardBubble(BlockState state) {
        return state != null && state.is(Blocks.BUBBLE_COLUMN) && state.getValue(BubbleColumnBlock.DRAG_DOWN);
    }
    public static boolean isMagmaHazard(BlockState state) {
        return state != null && (state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS) || state.getFluidState().is(FluidTags.LAVA));
    }
    public static AABB swimBox(BlockPos pos) { return swimBox(pos.getCenter()); }
    /** A 0.6-block cube centered on the supplied position. */
    public static AABB swimBox(Vec3 center) {
        double half = SWIM_BOX_SIZE / 2.0;
        return new AABB(center.x - half, center.y - half, center.z - half,
                center.x + half, center.y + half, center.z + half);
    }
    public static boolean hasShoreWater(BlockPos feet, Predicate<BlockPos> water) {
        return water.test(feet) || water.test(feet.below());
    }
    public static boolean isAquatic(CompanionPlayer player) {
        return player.isInWater() || player.isEyeInFluid(FluidTags.WATER)
                || hasShoreWater(player.blockPosition(), pos -> player.serverLevel().getFluidState(pos).is(FluidTags.WATER));
    }
    public static boolean shouldUseWaterRoute(boolean inWater, java.util.function.BooleanSupplier shoreWater) {
        return inWater || shoreWater.getAsBoolean();
    }
    public static boolean isTargetOnDryLand(boolean inWater, boolean underWater, boolean shoreWater) {
        return !inWater && !underWater && !shoreWater;
    }
    public static boolean isTargetOnDryLand(ServerLevel level, LivingEntity target) {
        return AquaticEntityTarget.dryLand(level, target);
    }
    public static boolean isTargetInWater(boolean inWater, boolean underWater, boolean shoreWater) {
        return !isTargetOnDryLand(inWater, underWater, shoreWater);
    }
    public static boolean isTargetInWater(ServerLevel level, LivingEntity target) {
        return AquaticEntityTarget.inWater(level, target);
    }
    public static boolean isTargetUnderwater(boolean inWater, boolean underWater, boolean shoreWater) {
        return underWater || !inWater && shoreWater;
    }
    public static boolean isTargetUnderwater(ServerLevel level, LivingEntity target) {
        return AquaticEntityTarget.underwater(level, target);
    }
    public static double movementCost(boolean sprint) { return sprint ? SPRINT_SWIM_COST : SWIM_ONE_BLOCK_COST; }

    /** ServerLevel-backed access; tests can provide a small fake Access instead. */
    public static final class ServerAccess implements Access {
        private final ServerLevel level;
        public ServerAccess(ServerLevel level) { this.level = Objects.requireNonNull(level, "level"); }
        @Override public boolean isLoaded(BlockPos pos) { return level.isLoaded(pos); }
        @Override public BlockState stateAt(BlockPos pos) { return level.getBlockState(pos); }
        @Override public boolean clearAt(BlockPos pos) {
            return isLoaded(pos) && stateAt(pos).getCollisionShape(level, pos).isEmpty();
        }
        @Override public boolean noCollision(AABB box) { return level.noCollision(box); }
    }

    /** Optional methods have safe defaults so small deterministic test fakes stay concise. */
    public interface Access {
        default boolean isLoaded(BlockPos pos) { return true; }
        default BlockState stateAt(BlockPos pos) { return null; }
        default boolean waterAt(BlockPos pos) {
            BlockState state = stateAt(pos);
            return state != null && state.getFluidState().is(FluidTags.WATER);
        }
        default boolean clearAt(BlockPos pos) {
            BlockState state = stateAt(pos);
            return state == null || state.isAir() || !state.getFluidState().isEmpty();
        }
        default boolean solidAt(BlockPos pos) { return !clearAt(pos); }
        default boolean noCollision(AABB box) { return true; }
        default boolean fitsSwimBox(BlockPos pos) { return noCollision(swimBox(pos)); }
        default boolean downwardBubbleAt(BlockPos pos) { return isDownwardBubble(stateAt(pos)); }
        default boolean magmaHazardAt(BlockPos pos) { return isMagmaHazard(stateAt(pos)); }
    }
}
