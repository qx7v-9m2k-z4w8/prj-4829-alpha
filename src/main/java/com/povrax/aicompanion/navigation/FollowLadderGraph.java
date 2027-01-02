package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.navigation.terrain.ClimbableBlockPolicy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

import java.util.function.Predicate;

/** Adds clearance-checked ladder and ladder-top edges to the vanilla walking graph. */
final class FollowLadderGraph {
    static final float LADDER_MALUS = 0.5F;
    static final float FALL_MALUS = 16.0F;

    private FollowLadderGraph() {
    }

    static int addNeighbors(FollowPathEvaluator evaluator, Node[] neighbors, int count, Node current) {
        BlockPos pos = current.asBlockPos();
        boolean here = climbable(evaluator.level(), pos);
        boolean below = climbable(evaluator.level(), pos.below());
        boolean above = climbable(evaluator.level(), pos.above());
        if (here) {
            count = addVertical(evaluator, neighbors, count, current, pos.above());
            count = addVertical(evaluator, neighbors, count, current, pos.below());
            if (!above) count = addPlatforms(evaluator, neighbors, count, current, pos);
        } else {
            count = addLadderEntries(evaluator, neighbors, count, current, pos);
            if (below) {
                count = addVertical(evaluator, neighbors, count, current, pos.below());
                count = addPlatforms(evaluator, neighbors, count, current, pos);
            } else if (above) {
                count = addVertical(evaluator, neighbors, count, current, pos.above());
            }
        }
        return addLadderTopEntries(evaluator, neighbors, count, current, pos);
    }

    private static int addLadderTopEntries(FollowPathEvaluator evaluator, Node[] neighbors, int count,
                                           Node current, BlockPos pos) {
        Predicate<BlockPos> climbableAt = p -> climbable(evaluator.level(), p);
        Predicate<BlockPos> clear = p -> passable(evaluator, p);
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos target = pos.relative(direction);
            if (isLadderTopEntry(pos, target, climbableAt, clear) && pathPassable(evaluator, target)) {
                count = add(evaluator, neighbors, count, current, target);
            }
        }
        return count;
    }

    private static int addLadderEntries(FollowPathEvaluator evaluator, Node[] neighbors, int count,
                                        Node current, BlockPos pos) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos target = pos.relative(direction);
            if (!climbable(evaluator.level(), target) || !pathPassable(evaluator, target)
                    || !bodyClear(evaluator, target)) continue;
            count = add(evaluator, neighbors, count, current, target);
        }
        return count;
    }

    private static int addVertical(FollowPathEvaluator evaluator, Node[] neighbors, int count,
                                   Node current, BlockPos target) {
        if (!pathPassable(evaluator, target) || !bodyClear(evaluator, target)) return count;
        return add(evaluator, neighbors, count, current, target);
    }

    private static int addPlatforms(FollowPathEvaluator evaluator, Node[] neighbors, int count,
                                    Node current, BlockPos top) {
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            BlockPos target = top.relative(direction);
            if (!hasSupport(evaluator.level(), target) || !pathPassable(evaluator, target)
                    || !bodyClear(evaluator, target)) continue;
            count = add(evaluator, neighbors, count, current, target);
        }
        return count;
    }

    private static int add(FollowPathEvaluator evaluator, Node[] neighbors, int count,
                           Node current, BlockPos target) {
        Node candidate = evaluator.nodeAt(target);
        if (candidate.closed || candidate.equals(current)) return count;
        PathType type = evaluator.pathTypeAt(target);
        float base = evaluator.pathMalus(type);
        if (base < 0.0F) return count;
        candidate.type = type;
        candidate.costMalus = ladderMalus(candidate.costMalus, base);
        for (int i = 0; i < count; i++) {
            if (neighbors[i].equals(candidate)) {
                neighbors[i].costMalus = Math.max(neighbors[i].costMalus, candidate.costMalus);
                return count;
            }
        }
        if (count >= neighbors.length) return count;
        neighbors[count++] = candidate;
        return count;
    }

    private static boolean pathPassable(FollowPathEvaluator evaluator, BlockPos pos) {
        return evaluator.pathMalus(evaluator.pathTypeAt(pos)) >= 0.0F;
    }

    /** Two body positions must be clear; climbable blocks and operable bottom trapdoors are passable. */
    private static boolean bodyClear(FollowPathEvaluator evaluator, BlockPos pos) {
        return passable(evaluator, pos) && passable(evaluator, pos.above());
    }

    private static boolean passable(FollowPathEvaluator evaluator, BlockPos pos) {
        BlockState state = evaluator.stateAt(pos);
        if (ClimbableBlockPolicy.isClimbable(state) || isOpenLadderTrapdoor(evaluator.level(), pos)) return true;
        if (FollowTrapdoorPolicy.isClosedWooden(state)) {
            return FollowTrapdoorPolicy.canPass(state, evaluator.canOpenDoors(),
                    trapdoorAboveClear(evaluator.level(), pos.above()));
        }
        return state.getCollisionShape(evaluator.level(), pos).isEmpty();
    }

    private static boolean trapdoorAboveClear(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return ClimbableBlockPolicy.isClimbable(state) || state.getCollisionShape(level, pos).isEmpty();
    }

    static boolean hasSupport(BlockGetter level, BlockPos pos) {
        BlockPos below = pos.below();
        BlockState state = level.getBlockState(below);
        return isLadderTopSupport(ClimbableBlockPolicy.isClimbable(state),
                level.getBlockState(pos).getBlock() instanceof TrapDoorBlock,
                !state.getCollisionShape(level, below).isEmpty());
    }

    static boolean isLadderTopSupport(boolean climbableBelow, boolean trapdoorAtPos, boolean solidBelow) {
        return climbableBelow ? !trapdoorAtPos : solidBelow;
    }

    static boolean climbable(BlockGetter level, BlockPos pos) {
        return ClimbableBlockPolicy.isClimbable(level.getBlockState(pos)) || isOpenLadderTrapdoor(level, pos);
    }

    private static boolean isOpenLadderTrapdoor(BlockGetter level, BlockPos pos) {
        return isOpenLadderTrapdoor(level.getBlockState(pos), level.getBlockState(pos.below()));
    }

    static boolean isOpenLadderTrapdoor(BlockState state, BlockState below) {
        return isOpenLadderTrapdoor(state, ClimbableBlockPolicy.isClimbable(below));
    }

    static boolean isOpenLadderTrapdoor(BlockState state, boolean climbableBelow) {
        return state.getBlock() instanceof TrapDoorBlock && state.getValue(TrapDoorBlock.OPEN)
                && FollowDoorController.isOpenable(state) && climbableBelow;
    }

    /** A horizontal top-air entrance needs a climbable block below it and two clear body positions. */
    static boolean isLadderTopEntry(BlockPos from, BlockPos to, Predicate<BlockPos> climbable,
                                    Predicate<BlockPos> clear) {
        if (from.getY() != to.getY() || Math.abs(from.getX() - to.getX())
                + Math.abs(from.getZ() - to.getZ()) != 1) {
            return false;
        }
        return isTopPlatform(to, climbable) && clear.test(to) && clear.test(to.above());
    }

    static boolean isLadderTopExit(boolean onClimbable, boolean nextClimbable, double nextY, double selfY) {
        return onClimbable && !nextClimbable && nextY >= selfY - 0.1;
    }

    static Vec3 ladderDirection(BlockPos next, Vec3 selfPos, boolean topExit) {
        return topExit ? new Vec3(next.getX() + 0.5, selfPos.y, next.getZ() + 0.5).subtract(selfPos)
                : next.getBottomCenter().subtract(selfPos);
    }

    /** Route-edge classification shared by graph construction and direct ladder movement. */
    static boolean isLadderStep(BlockGetter level, BlockPos from, BlockPos to) {
        return isLadderStep(from, to, pos -> climbable(level, pos));
    }

    static boolean isLadderStep(BlockPos from, BlockPos to, Predicate<BlockPos> climbable) {
        if (from.equals(to)) return false;
        boolean vertical = from.getX() == to.getX() && from.getZ() == to.getZ()
                && Math.abs(from.getY() - to.getY()) == 1;
        if (vertical) {
            return climbable.test(from) || climbable.test(to)
                    || climbable.test(from.below()) || climbable.test(to.below());
        }
        if (from.getY() != to.getY() || Math.abs(from.getX() - to.getX())
                + Math.abs(from.getZ() - to.getZ()) != 1) return false;
        return climbable.test(from) || climbable.test(to)
                || isTopPlatform(from, climbable) || isTopPlatform(to, climbable);
    }

    static boolean isLadderTransition(BlockGetter level, Node from, Node to) {
        return isLadderTransition(from, to, pos -> climbable(level, pos));
    }

    static boolean isLadderTransition(Node from, Node to, Predicate<BlockPos> climbable) {
        BlockPos a = from.asBlockPos();
        BlockPos b = to.asBlockPos();
        if (climbable.test(a) || climbable.test(b) || isTopPlatform(a, climbable) || isTopPlatform(b, climbable)) {
            return true;
        }
        return a.getX() == b.getX() && a.getZ() == b.getZ() && Math.abs(a.getY() - b.getY()) == 1
                && (climbable.test(a.below()) || climbable.test(b.below())
                || climbable.test(a.above()) || climbable.test(b.above()));
    }

    private static boolean isTopPlatform(BlockPos pos, Predicate<BlockPos> climbable) {
        return !climbable.test(pos) && climbable.test(pos.below());
    }

    static boolean isOrdinaryFall(BlockGetter level, Node from, Node to) {
        return isOrdinaryFall(from, to, pos -> climbable(level, pos));
    }

    static boolean isOrdinaryFall(Node from, Node to, Predicate<BlockPos> climbable) {
        return from.y - to.y >= 2 && !isLadderTransition(from, to, climbable);
    }

    /** Ladder and ladder-top entries share the same minimum malus. */
    static float ladderMalus(float current, float base) {
        return Math.max(current, Math.max(base, LADDER_MALUS));
    }

    /** Max aggregation makes repeated neighbor visits idempotent. */
    static float fallMalus(float current, float base, int drop) {
        return drop >= 2 ? Math.max(current, base + FALL_MALUS) : current;
    }
}
