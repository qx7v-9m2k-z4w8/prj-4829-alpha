package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.navigation.aquatic.AquaticContext;
import com.povrax.aicompanion.navigation.terrain.ClimbableBlockPolicy;
import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Predicate;

/** Vanilla walk evaluation with explicit hand-openable closed-block handling. */
final class FollowPathEvaluator extends WalkNodeEvaluator implements AquaticContext.Access, FollowParkour.Access {
    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        PathType type = super.getPathType(context, x, y, z);
        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = context.getBlockState(pos);
        VoxelShape collision = state.getCollisionShape(context.level(), pos);
        double collisionHeight = collision.isEmpty() ? 0.0 : collision.max(Direction.Axis.Y) - collision.min(Direction.Axis.Y);
        if (TerrainContext.isImpassableBarrier(state, collisionHeight)) return PathType.BLOCKED;
        if (TerrainContext.isPartialSupport(state) && clearAt(pos.above()) && clearAt(pos.above(2))) return PathType.WALKABLE;
        if (isOpenWoodenTrapdoor(state)) return PathType.WALKABLE;
        boolean waterOrSwimming = mob.isInWater() || mob.isSwimming() || mob.hasPose(Pose.SWIMMING);
        if (shouldUseSwimmingTunnelType(waterOrSwimming, clearAt(pos), clearAt(pos.above()))) {
            return PathType.WALKABLE;
        }
        boolean clearAbove = !(state.getBlock() instanceof TrapDoorBlock) || hasClearAbove(context, pos);
        PathType closedType = closedBlockType(state, canOpenDoors, clearAbove);
        if (closedType != null) return closedType;
        return waterPathType(isFloatAllowed(), waterAt(pos), clearAt(pos), type);
    }

    static boolean isOpenWoodenTrapdoor(BlockState state) {
        return state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN)
                && FollowDoorController.isOpenable(state);
    }

    static boolean shouldUseSwimmingTunnelType(boolean waterOrSwimming, boolean clear, boolean clearAbove) {
        return waterOrSwimming && clear && !clearAbove;
    }

    static PathType waterPathType(boolean floatAllowed, boolean water, boolean clear, PathType fallback) {
        return floatAllowed && water && clear ? PathType.WATER : fallback;
    }

    @Override
    public int getNeighbors(Node[] neighbors, Node node) {
        int count = super.getNeighbors(neighbors, node);
        for (int index = 0; index < count; index++) {
            Node neighbor = neighbors[index];
            if (neighbor == null || neighbor.costMalus < 0.0F
                    || FollowLadderGraph.isLadderTransition(currentContext.level(), node, neighbor)) continue;
            BlockPos pos = new BlockPos(neighbor.x, neighbor.y, neighbor.z);
            if (FollowThinRoute.hasThinSideGround(currentContext, pos)) {
                float base = mob.getPathfindingMalus(neighbor.type);
                neighbor.costMalus = FollowThinRoute.transitionMalus(neighbor.costMalus, base);
            }
            if (FollowLadderGraph.isOrdinaryFall(currentContext.level(), node, neighbor)) {
                float base = mob.getPathfindingMalus(neighbor.type);
                neighbor.costMalus = FollowLadderGraph.fallMalus(
                        neighbor.costMalus, base, node.y - neighbor.y);
            }
        }
        count = FollowLadderGraph.addNeighbors(this, neighbors, count, node);
        count = addDryTunnelNeighbors(neighbors, count, node);
        BlockPos from = node.asBlockPos();
        boolean inWater = mob.isInWater() || mob.isSwimming() || mob.hasPose(Pose.SWIMMING)
                || waterAt(from) || waterAt(from.below());
        boolean floating = isFloatAllowed();
        boolean grounded = mob.onGround() && solidAt(from.below());
        return FollowParkour.addNeighbors(this, neighbors, count, node,
                grounded && !inWater, floating);
    }

    private int addDryTunnelNeighbors(Node[] neighbors, int count, Node node) {
        if (!mob.hasPose(Pose.SWIMMING)) return count;
        BlockPos from = node.asBlockPos();
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos to = from.relative(direction);
            if (!isDryTunnelHorizontalTransition(from, to, this::clearAt, this::solidAt)) continue;
            Node neighbor = nodeAt(to);
            if (neighbor == null || neighbor.closed) continue;
            PathType type = pathTypeAt(to);
            float base = pathMalus(type);
            if (type != PathType.WALKABLE || base < 0.0F) continue;
            neighbor.type = type;
            neighbor.costMalus = Math.max(neighbor.costMalus, base);
            boolean duplicate = false;
            for (int index = 0; index < count; index++) {
                if (neighbors[index] != null && neighbors[index].equals(neighbor)) {
                    duplicate = true;
                    break;
                }
            }
            if (!duplicate && count < neighbors.length) neighbors[count++] = neighbor;
        }
        return count;
    }

    static boolean isDryTunnelHorizontalTransition(BlockPos from, BlockPos to,
                                                    Predicate<BlockPos> clear, Predicate<BlockPos> solid) {
        if (from.getY() != to.getY()
                || Math.abs(to.getX() - from.getX()) + Math.abs(to.getZ() - from.getZ()) != 1) {
            return false;
        }
        return clear.test(to) && !clear.test(to.above()) && solid.test(to.below());
    }

    public boolean isFloatAllowed() {
        return canFloat();
    }

    public boolean waterAt(BlockPos pos) {
        return currentContext.level().getFluidState(pos).is(FluidTags.WATER);
    }

    @Override
    public boolean downwardBubbleAt(BlockPos pos) {
        BlockState state = stateAt(pos);
        return state.is(Blocks.BUBBLE_COLUMN) && state.getValue(BubbleColumnBlock.DRAG_DOWN);
    }

    public boolean clearAt(BlockPos pos) {
        return stateAt(pos).getCollisionShape(currentContext.level(), pos).isEmpty();
    }

    @Override
    public boolean fitsSwimBox(BlockPos pos) {
        Vec3 target = pos.getBottomCenter();
        AABB box = mob.getBoundingBox().move(target.x - mob.getX(), target.y - mob.getY(), target.z - mob.getZ());
        CollisionGetter level = currentContext.level();
        return hasClearBox(box, candidate -> !level.getBlockState(candidate)
                .getCollisionShape(level, candidate).isEmpty());
    }

    static boolean hasClearBox(AABB box, Predicate<BlockPos> collision) {
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        for (BlockPos candidate : BlockPos.betweenClosed(min, max)) {
            if (collision.test(candidate)) return false;
        }
        return true;
    }

    @Override
    protected double getFloorLevel(BlockPos pos) {
        VoxelShape shape = stateAt(pos).getCollisionShape(currentContext.level(), pos);
        return shape.isEmpty() ? super.getFloorLevel(pos) : TerrainContext.surfaceY(pos, shape);
    }

    @Override
    public boolean solidAt(BlockPos pos) {
        BlockState state = stateAt(pos);
        return !ClimbableBlockPolicy.isClimbable(state)
                && !state.getCollisionShape(currentContext.level(), pos).isEmpty();
    }

    public Node nodeAt(BlockPos pos) {
        return getNode(pos);
    }

    public PathType pathTypeAt(BlockPos pos) {
        return getCachedPathType(pos.getX(), pos.getY(), pos.getZ());
    }

    public float pathMalus(PathType type) {
        return mob.getPathfindingMalus(type);
    }

    @Override
    public BlockState stateAt(BlockPos pos) {
        return currentContext.getBlockState(pos);
    }

    CollisionGetter level() {
        return currentContext.level();
    }

    static PathType closedBlockType(BlockState state, boolean canOpen) {
        return closedBlockType(state, canOpen, true);
    }

    /** Null leaves vanilla evaluation unchanged; closed iron and obstructed trapdoors stay blocked. */
    static PathType closedBlockType(BlockState state, boolean canOpen, boolean clearAbove) {
        boolean trapdoor = state.getBlock() instanceof TrapDoorBlock;
        boolean openIronDoor = state.is(Blocks.IRON_DOOR) && state.getValue(DoorBlock.OPEN);
        boolean openIronTrapdoor = state.is(Blocks.IRON_TRAPDOOR) && state.getValue(TrapDoorBlock.OPEN);
        if (openIronDoor || openIronTrapdoor) return PathType.WALKABLE;
        if (state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_TRAPDOOR) || trapdoor && !clearAbove) {
            return PathType.BLOCKED;
        }
        boolean closedDoor = state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.OPEN);
        boolean closedTrapdoor = trapdoor && !state.getValue(TrapDoorBlock.OPEN);
        boolean closedGate = state.getBlock() instanceof FenceGateBlock
                && !state.getValue(FenceGateBlock.OPEN);
        if (!closedDoor && !closedTrapdoor && !closedGate) {
            return null;
        }
        if (!FollowDoorController.isClosedOpenable(state)) {
            return PathType.BLOCKED;
        }
        return canOpen ? PathType.WALKABLE_DOOR : PathType.BLOCKED;
    }

    private static boolean hasClearAbove(PathfindingContext context, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState state = context.level().getBlockState(above);
        return ClimbableBlockPolicy.isClimbable(state)
                || state.getCollisionShape(context.level(), above).isEmpty();
    }
}
