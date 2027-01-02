package com.povrax.aicompanion.navigation.terrain;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos; import net.minecraft.core.Direction; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks; import net.minecraft.world.level.block.BushBlock; import net.minecraft.world.level.block.FenceBlock; import net.minecraft.world.level.block.WallBlock; import net.minecraft.world.level.block.SlabBlock; import net.minecraft.world.level.block.StairBlock; import net.minecraft.world.level.block.DoorBlock; import net.minecraft.world.level.block.FenceGateBlock; import net.minecraft.world.level.block.TrapDoorBlock; import net.minecraft.world.level.block.TransparentBlock; import net.minecraft.world.level.block.IronBarsBlock; import net.minecraft.world.level.block.StainedGlassBlock; import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.state.BlockState; import net.minecraft.world.level.block.state.properties.SlabType; import net.minecraft.world.phys.AABB; import net.minecraft.world.phys.Vec3; import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.Objects; import java.util.List;
/** Server-side terrain queries and tick-based movement costs. */
public final class TerrainContext {
    public static final double WALK_ONE_BLOCK_COST = 20.0 / 4.317;
    public static final double SPRINT_ONE_BLOCK_COST = 20.0 / 5.612;
    public static final double FALL_1_25_BLOCKS_COST = distanceToTicks(1.25);
    public static final double FALL_0_25_BLOCKS_COST = distanceToTicks(0.25);
    public static final double JUMP_ONE_BLOCK_COST = FALL_1_25_BLOCKS_COST - FALL_0_25_BLOCKS_COST;
    public static final double[] FALL_N_BLOCKS_COST = generateFallCosts();
    public static final double COST_INF = 1000000.0;
    public static final double LANDING_DAMPING = 0.55;
    public static final double MIN_EDGE_LIP = 0.35;
    public static final double MAX_EDGE_LIP = 0.45;
    public static final double CENTER_AFTER_FALL_COST = WALK_ONE_BLOCK_COST * 0.2;
    private static final double BODY_WIDTH = 0.6;
    private static final double BODY_HEIGHT = 1.8;
    private static final double FULL_SUPPORT = 0.875;
    private final ServerPlayer player;
    private final ServerLevel level;
    private final Access access;
    public TerrainContext(CompanionPlayer player) {
        this(Objects.requireNonNull(player, "player"), player.serverLevel());
    }
    public TerrainContext(ServerPlayer player, ServerLevel level) {
        this.player = Objects.requireNonNull(player, "player");
        this.level = Objects.requireNonNull(level, "level");
        this.access = new ServerAccess(this.level);
    }
    public ServerPlayer player() { return player; }
    public ServerLevel world() { return level; }
    public Access access() { return access; }
    public BlockPos playerFeet() { return player.blockPosition(); }
    public Vec3 playerHead() { return player.getEyePosition(); }
    public boolean canWalkOn(BlockPos pos) { return canWalkOn(access, pos); }
    public boolean canWalkThrough(BlockPos pos) { return canWalkThrough(access, pos); }
    public boolean fullyPassable(BlockPos pos) { return fullyPassable(access, pos); }
    public double avoidanceCost(BlockPos pos) { return avoidanceCost(access, pos); }
    public boolean bodyClear(BlockPos pos) { return bodyClear(access, pos); }
    public static boolean canWalkOn(Access access, BlockPos pos) {
        if (access == null || pos == null || !access.isLoaded(pos)) return false;
        BlockState state = access.stateAt(pos);
        if (state == null || state.isAir() || isHazard(state) || !state.getFluidState().isEmpty() || isDoorwayBlock(state) || isImpassableBarrier(access, pos)) return false;
        double surfaceY = surfaceY(access, pos);
        return Double.isFinite(surfaceY) && surfaceY > pos.getY() && (isPartialSupport(state) || hasFullTopCollision(access, pos) || TerrainSurfacePolicy.isWalkableSurface(state, access.supportHeight(pos)));
    }
    public static double surfaceY(Access access, BlockPos pos) { return access == null || pos == null || !access.isLoaded(pos) ? Double.NaN : TerrainSurfacePolicy.surfaceY(pos, access.stateAt(pos), access.supportHeight(pos)); }
    public static double surfaceY(BlockPos pos, VoxelShape shape) { return TerrainSurfacePolicy.surfaceY(pos, shape); }
    public static double surfaceYAt(Access access, BlockPos pos) { if (access == null || pos == null || !access.isLoaded(pos)) return Double.NaN; BlockPos support = canWalkOn(access, pos) && !fullyPassable(access, pos) ? pos : pos.below(); return surfaceY(access, support); } public static double surfaceRise(Access access, BlockPos from, BlockPos to) { return surfaceYAt(access, to) - surfaceYAt(access, from); }
    public static boolean isImpassableBarrier(BlockState state, double collisionHeight) { return state != null && !state.isAir() && !isDoorwayBlock(state) && !isHazard(state)
            && (state.getBlock() instanceof FenceBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof IronBarsBlock || collisionHeight > 1.0); }
    public static boolean isImpassableBarrier(Access access, BlockPos pos) { if (access == null || pos == null || !access.isLoaded(pos)) return false; BlockState state = access.stateAt(pos); return state != null && isImpassableBarrier(state, access.collisionHeight(pos)); }
    public static boolean hasFullTopCollision(Access access, BlockPos pos) { if (isImpassableBarrier(access, pos)) return false; BlockState state = access.stateAt(pos); double top = surfaceY(access, pos) - pos.getY(); return state != null && Double.isFinite(top) && top >= FULL_SUPPORT && (state.is(Blocks.GLASS) || state.getBlock() instanceof StainedGlassBlock || state.getBlock() instanceof TintedGlassBlock || !access.clearAt(pos)); }
    /** Stairs and bottom slabs are partial supports; top slabs use full top collision. */
    public static boolean isPartialSupport(BlockState state) { return state != null && (state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM); }
    public static boolean canWalkThrough(Access access, BlockPos pos) {
        if (!access.isLoaded(pos)) return false;
        BlockState state = access.stateAt(pos);
        if (state == null || isHazard(state) || !state.getFluidState().isEmpty()) return false;
        if (isDoorwayBlock(state)) return isTraversableDoorway(state);
        if (isImpassableBarrier(access, pos) || state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof IronBarsBlock) return false;
        return isPassablePlant(state) || access.clearAt(pos);
    }
    /** Plant blocks have no body collision and are traversable like air for route clearance. */
    public static boolean isPassablePlant(BlockState state) {
        return state != null && (state.getBlock() instanceof BushBlock || ClimbableBlockPolicy.isClimbable(state));
    }
    public static boolean fullyPassable(Access access, BlockPos pos) {
        if (!access.isLoaded(pos)) return false;
        BlockState state = access.stateAt(pos);
        return state != null && canWalkThrough(access, pos)
                && (state.isAir() || isPassablePlant(state) || isTraversableDoorway(state));
    }
    public static boolean isDoorwayBlock(BlockState state) {
        return state != null && (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock
                || state.getBlock() instanceof FenceGateBlock);
    }
    /** Open iron doorways are passable; closed iron doorways remain blocked. */
    public static boolean isTraversableDoorway(BlockState state) {
        if (state == null) return false;
        if (state.getBlock() instanceof DoorBlock door) return state.getValue(DoorBlock.OPEN) || door.type().canOpenByHand();
        if (state.getBlock() instanceof TrapDoorBlock) return state.getValue(TrapDoorBlock.OPEN) || state.getBlock() != Blocks.IRON_TRAPDOOR;
        return state.getBlock() instanceof FenceGateBlock;
    }
    public static boolean isOpenDoorway(BlockState state) {
        if (!isTraversableDoorway(state)) return false;
        if (state.getBlock() instanceof DoorBlock) return state.getValue(DoorBlock.OPEN);
        if (state.getBlock() instanceof TrapDoorBlock) return state.getValue(TrapDoorBlock.OPEN);
        return state.getValue(FenceGateBlock.OPEN);
    }
    private static boolean noRouteCollision(Access access, BlockPos pos) {
        return isTraversableDoorway(access.stateAt(pos)) ? access.noCollisionExcept(bodyBox(pos), pos, pos.above()) : access.noCollision(bodyBox(pos));
    }
    public static boolean bodyClear(Access access, BlockPos pos) {
        return canWalkThrough(access, pos) && canWalkThrough(access, pos.above()) && noRouteCollision(access, pos);
    }
    /** A route node is either normal feet or a stair block with feet above it. */
    public static boolean canStand(Access access, BlockPos pos) {
        if (access == null || pos == null) return false;
        return bodyClear(access, pos) && (canWalkOn(access, pos.below()) || ClimbableBlockPolicy.isClimbable(access.stateAt(pos))) || isPartialSupportAt(access, pos) && bodyClear(access, pos.above());
    }
    public static boolean isPartialSupportAt(Access access, BlockPos pos) { return access != null && pos != null && access.isLoaded(pos) && isPartialSupport(access.stateAt(pos)) && canWalkOn(access, pos); } public static boolean isStairSupport(Access access, BlockPos pos) { return access != null && pos != null && access.isLoaded(pos) && isStairBlock(access.stateAt(pos)) && canWalkOn(access, pos); }
    /** Validates an ordinary step, including both orthogonal columns of a diagonal move. */
    public static boolean canStep(Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null || !access.isLoaded(current) || !access.isLoaded(next)) return false;
        int dx = next.getX() - current.getX(), dy = next.getY() - current.getY(), dz = next.getZ() - current.getZ();
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1 || Math.abs(dy) > 1 || dx == 0 && dz == 0 && dy == 0) return false;
        if (!canDiagonalStep(access, current, next)) return false;
        BlockPos fromSupport = supportPos(access, current), toSupport = supportPos(access, next);
        BlockPos fromFeet = feetPos(access, current), toFeet = feetPos(access, next);
        if (!canWalkOn(access, fromSupport) || !canWalkOn(access, toSupport) || !bodyClear(access, fromFeet) || !bodyClear(access, toFeet)
                || !noRouteCollision(access, fromFeet) || !noRouteCollision(access, toFeet)) return false;
        int rise = toFeet.getY() - fromFeet.getY();
        boolean stairTransition = isStairTransition(access, current, next);
        if ((rise > 0 || stairTransition && dy != 0) && (!bodyClear(access, fromFeet.above(2)) || !bodyClear(access, toFeet.above(2))
                || !noRouteCollision(access, fromFeet.above()) || !noRouteCollision(access, toFeet.above()))) return false;
        return !stairTransition || noRouteCollision(access, toFeet.above());
    }
    /** Non-diagonal steps need no corner check; diagonal steps require both signed orthogonal columns. */
    public static boolean canDiagonalStep(Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null || !access.isLoaded(current) || !access.isLoaded(next)) return false;
        int dx = next.getX() - current.getX(), dz = next.getZ() - current.getZ();
        if (dx == 0 || dz == 0) return true;
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1) return false;
        BlockPos sideX = new BlockPos(current.getX() + dx, current.getY(), current.getZ());
        BlockPos sideZ = new BlockPos(current.getX(), current.getY(), current.getZ() + dz);
        return passableColumn(access, sideX, current.getY(), next.getY())
                && passableColumn(access, sideZ, current.getY(), next.getY());
    }
    /** Recognizes a cardinal full-block/stair support transition without making the stair block passable air. */
    public static boolean isStairTransition(Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null || !access.isLoaded(current) || !access.isLoaded(next)) return false;
        int dx = next.getX() - current.getX(), dy = next.getY() - current.getY(), dz = next.getZ() - current.getZ();
        if (Math.abs(dx) + Math.abs(dz) != 1 || Math.abs(dy) > 1) return false;
        BlockPos fromSupport = supportPos(access, current), toSupport = supportPos(access, next);
        if (!access.isLoaded(fromSupport) || !access.isLoaded(toSupport)) return false;
        BlockState from = access.stateAt(fromSupport), to = access.stateAt(toSupport);
        return (isStairBlock(from) || isStairBlock(to)) && canWalkOn(access, fromSupport) && canWalkOn(access, toSupport) && (isFullSupport(from) || isFullSupport(to) || isStairBlock(from) && isStairBlock(to));
    }
    private static BlockPos supportPos(Access access, BlockPos pos) { return canWalkOn(access, pos) && !fullyPassable(access, pos) ? pos : pos.below(); }
    private static BlockPos feetPos(Access access, BlockPos pos) { return canWalkOn(access, pos) && !fullyPassable(access, pos) ? pos.above() : pos; }
    private static boolean passableColumn(Access access, BlockPos pos, int fromY, int toY) {
        int low = Math.min(fromY, toY), high = Math.max(fromY, toY);
        for (int y = low; y <= high; y++) {
            BlockPos feet = new BlockPos(pos.getX(), y, pos.getZ());
            if (isDoorwayBlock(access.stateAt(feet)) && !isOpenDoorway(access.stateAt(feet))
                    || isDoorwayBlock(access.stateAt(feet.above())) && !isOpenDoorway(access.stateAt(feet.above()))) return false;
            if (!fullyPassable(access, feet) || !fullyPassable(access, feet.above()) || !noRouteCollision(access, feet)) return false;
        }
        return true;
    }
    private static boolean isStairBlock(BlockState state) {
        return state != null && state.getBlock() instanceof StairBlock;
    }
    private static boolean isFullSupport(BlockState state) {
        return state != null && !state.isAir() && !isPartialSupport(state) && !isHazard(state) && state.getFluidState().isEmpty();
    }
    public static AABB bodyBox(BlockPos pos) {
        double minX = pos.getX() + (1.0 - BODY_WIDTH) / 2.0;
        double minZ = pos.getZ() + (1.0 - BODY_WIDTH) / 2.0;
        return new AABB(minX, pos.getY(), minZ,
                minX + BODY_WIDTH, pos.getY() + BODY_HEIGHT, minZ + BODY_WIDTH);
    }
    public static double avoidanceCost(Access access, BlockPos pos) {
        if (!access.isLoaded(pos)) return COST_INF;
        BlockState state = access.stateAt(pos);
        if (state == null || isHazard(state) || !state.getFluidState().isEmpty() || isImpassableBarrier(access, pos)) return COST_INF;
        double result = 0.0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.relative(direction);
            if (!access.isLoaded(adjacent)) continue;
            BlockState near = access.stateAt(adjacent);
            if (near == null) return COST_INF;
            if (isHazard(near)) result += 4.0;
            else if (!access.clearAt(adjacent)) result += 0.25;
        }
        return result;
    }
    public static double landingDamping(double speed) {
        return speed * LANDING_DAMPING;
    }
    public static double edgeLip(double requested) {
        return Math.max(MIN_EDGE_LIP, Math.min(MAX_EDGE_LIP, requested));
    }
    public static boolean isHazard(BlockState state) {
        return state.is(Blocks.LAVA) || state.is(Blocks.FIRE) || state.is(Blocks.MAGMA_BLOCK)
                || state.is(Blocks.CACTUS);
    }
    private static double[] generateFallCosts() {
        double[] costs = new double[4097];
        for (int i = 0; i < costs.length; i++) costs[i] = distanceToTicks(i);
        return costs;
    }
    private static double velocity(int ticks) {
        return (Math.pow(0.98, ticks) - 1.0) * -3.92;
    }
    private static double distanceToTicks(double distance) {
        if (distance == 0.0) return 0.0;
        double remaining = distance;
        int ticks = 0;
        while (true) {
            double fall = velocity(ticks);
            if (remaining <= fall) return ticks + remaining / fall;
            remaining -= fall;
            ticks++;
        }
    }
    private static final class ServerAccess implements Access {
        private final ServerLevel level;
        private ServerAccess(ServerLevel level) {
            this.level = level;
        }
        @Override public boolean isLoaded(BlockPos pos) { return level.isLoaded(pos); }
        @Override public BlockState stateAt(BlockPos pos) { return level.getBlockState(pos); }
        @Override public boolean clearAt(BlockPos pos) {
            return isLoaded(pos) && stateAt(pos).getCollisionShape(level, pos).isEmpty();
        }
        @Override public double supportHeight(BlockPos pos) { if (!isLoaded(pos)) return Double.NaN; VoxelShape shape = stateAt(pos).getCollisionShape(level, pos); return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y); }
        @Override public double collisionHeight(BlockPos pos) { if (!isLoaded(pos)) return 0.0; VoxelShape shape = stateAt(pos).getCollisionShape(level, pos); return shape.isEmpty() ? 0.0 : shape.max(Direction.Axis.Y) - shape.min(Direction.Axis.Y); }
        @Override public boolean noCollision(AABB box) { return level.noCollision(box); }
        @Override public boolean noCollisionExcept(AABB box, BlockPos... ignored) {
            if (level.noCollision(box)) return true;
            if (!level.getEntityCollisions(null, box).isEmpty() || !level.getWorldBorder().isWithinBounds(box)) return false;
            List<BlockPos> ignoredPositions = java.util.Arrays.asList(ignored);
            for (int x = (int) Math.floor(box.minX) - 1; x <= (int) Math.floor(box.maxX) + 1; x++)
                for (int y = (int) Math.floor(box.minY) - 1; y <= (int) Math.floor(box.maxY) + 1; y++)
                    for (int z = (int) Math.floor(box.minZ) - 1; z <= (int) Math.floor(box.maxZ) + 1; z++) {
                        BlockPos pos = new BlockPos(x, y, z); BlockState state = level.getBlockState(pos);
                        if (isTraversableDoorway(state) && ignoredPositions.contains(pos)) continue;
                        for (AABB collision : state.getCollisionShape(level, pos).toAabbs()) if (collision.intersects(box)) return false;
                    }
            return true;
        }
    }
    public interface Access {
        boolean isLoaded(BlockPos pos);
        BlockState stateAt(BlockPos pos);
        boolean clearAt(BlockPos pos);
        double supportHeight(BlockPos pos);
        boolean noCollision(AABB box);
        default double collisionHeight(BlockPos pos) { double top = supportHeight(pos); return Double.isNaN(top) ? 0.0 : Math.max(0.0, top); }
        default boolean noCollisionExcept(AABB box, BlockPos... ignored) { return noCollision(box); }
    }
}
