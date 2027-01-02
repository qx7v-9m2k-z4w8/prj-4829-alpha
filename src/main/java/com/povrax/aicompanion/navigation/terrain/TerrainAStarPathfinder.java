package com.povrax.aicompanion.navigation.terrain;

import com.povrax.aicompanion.navigation.terrain.DiagonalStepEvaluator.Edge;
import net.minecraft.core.BlockPos;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Set;

/** Bounded, deterministic A* over the server-side terrain edge evaluators. */
public final class TerrainAStarPathfinder {
    public static final int MAX_VISITED_NODES = 6000;
    public static final int HORIZON_RADIUS = 16;
    public static final int VERTICAL_RADIUS = 32;
    public static final int UNREACHABLE_BACKOFF_TICKS = 60;
    private static final List<BlockPos> EMPTY = List.of();
    private final TerrainContext.Access access;

    /** One companion searches on its own fourth-of-a-tick slot after the initial spawn search. */
    public static boolean isSearchSlot(long serverTick, int entityId) {
        return (serverTick + entityId) % 4 == 0;
    }

    public static boolean shouldSearch(long serverTick, int entityId, boolean initialSpawn) {
        return initialSpawn || isSearchSlot(serverTick, entityId);
    }

    public static boolean isUnusableRoute(List<BlockPos> route) {
        return route == null || route.size() <= 1;
    }

    /** The failure tick itself is included; a new attempt is allowed at failureTick + 60. */
    public static boolean isBackoffActive(long tick, long failureTick) {
        return failureTick != Long.MIN_VALUE && tick >= failureTick
                && tick - failureTick < UNREACHABLE_BACKOFF_TICKS;
    }

    public TerrainAStarPathfinder(TerrainContext context) {
        this(Objects.requireNonNull(context, "context").access());
    }

    public TerrainAStarPathfinder(TerrainContext.Access access) {
        this.access = Objects.requireNonNull(access, "access");
    }

    public List<BlockPos> findPath(BlockPos start, BlockPos goal) {
        return findPath(access, start, goal, false);
    }

    public List<BlockPos> findPath(BlockPos start, BlockPos goal, boolean sprint) {
        return findPath(access, start, goal, sprint);
    }

    public static List<BlockPos> findPath(TerrainContext.Access access, BlockPos start, BlockPos goal) {
        return findPath(access, start, goal, false);
    }

    public static List<BlockPos> findPath(TerrainContext.Access access, BlockPos start, BlockPos goal,
                                          boolean sprint) {
        return findPath(access, start, goal, sprint, MAX_VISITED_NODES);
    }

    public static List<BlockPos> findPath(TerrainContext.Access access, BlockPos start, BlockPos goal,
                                          boolean sprint, int expansionBudget) {
        Objects.requireNonNull(access, "access");
        BlockPos origin = Objects.requireNonNull(start, "start").immutable();
        BlockPos target = Objects.requireNonNull(goal, "goal").immutable();
        if (origin.equals(target)) return List.of(origin);
        if (expansionBudget <= 0) return EMPTY;
        int budget = Math.min(MAX_VISITED_NODES, expansionBudget);
        if (!TerrainContext.canStand(access, origin)) return EMPTY;
        boolean goalInside = withinHorizon(origin, target);
        if (goalInside && !TerrainContext.canStand(access, target)) return EMPTY;

        Map<BlockPos, Double> costs = new HashMap<>();
        Map<BlockPos, BlockPos> parents = new HashMap<>();
        Set<BlockPos> closed = new HashSet<>();
        List<BlockPos> visited = new ArrayList<>();
        PriorityQueue<QueueEntry> open = new PriorityQueue<>(
                Comparator.comparingDouble((QueueEntry entry) -> entry.f)
                        .thenComparingLong(QueueEntry::order));
        costs.put(origin, 0.0);
        open.add(new QueueEntry(origin, WeightedAStarPolicy.priority(0.0, heuristic(origin, target)), 0.0, 0));
        long order = 1;
        int count = 0;
        while (!open.isEmpty() && count < budget) {
            QueueEntry current = open.poll();
            if (current.g > costs.getOrDefault(current.pos, Double.POSITIVE_INFINITY)) continue;
            if (!closed.add(current.pos)) continue;
            count++;
            visited.add(current.pos);
            if (current.pos.equals(target)) return reconstruct(parents, origin, target);
            for (Edge edge : edges(access, current.pos, sprint)) {
                BlockPos next = edge.to().immutable();
                if (!withinHorizon(origin, next) || closed.contains(next) || !TerrainContext.canStand(access, next)
                        || !next.equals(target) && TerrainContext.isStairSupport(access, next)) continue;
                double tentative = current.g + edge.cost();
                if (!Double.isFinite(tentative)
                        || tentative >= costs.getOrDefault(next, Double.POSITIVE_INFINITY)) continue;
                costs.put(next, tentative);
                parents.put(next, current.pos);
                open.add(new QueueEntry(next, WeightedAStarPolicy.priority(tentative, heuristic(next, target)), tentative, order++));
            }
        }
        if (!goalInside) {
            BlockPos best = bestSoFar(visited, target);
            if (best != null && !best.equals(origin)) return reconstruct(parents, origin, best);
        }
        return EMPTY;
    }

    private static List<Edge> edges(TerrainContext.Access access, BlockPos from, boolean sprint) {
        Map<BlockPos, Edge> unique = new LinkedHashMap<>();
        for (Edge edge : DiagonalStepEvaluator.neighbors(access, from, sprint))
            if (TerrainContext.canDiagonalStep(access, edge.from(), edge.to())) put(unique, edge, access);
        for (Edge edge : StepAndParkourEvaluator.neighbors(access, from, sprint)) if (!isCardinalStep(edge)) put(unique, edge, access);
        for (Edge edge : TerrainClimbableEvaluator.neighbors(access, from)) put(unique, edge, access);
        for (int dx : new int[]{-1, 1}) for (int dy = -1; dy <= 1; dy++) addCardinal(unique, access, from, dx, 0, dy, sprint);
        for (int dz : new int[]{-1, 1}) for (int dy = -1; dy <= 1; dy++) addCardinal(unique, access, from, 0, dz, dy, sprint);
        return new ArrayList<>(unique.values());
    }

    private static boolean isCardinalStep(Edge edge) {
        int dx = edge.to().getX() - edge.from().getX(), dz = edge.to().getZ() - edge.from().getZ();
        return Math.abs(dx) + Math.abs(dz) == 1;
    }

    private static void addCardinal(Map<BlockPos, Edge> edges, TerrainContext.Access access, BlockPos from,
                                    int dx, int dz, int dy, boolean sprint) {
        BlockPos to = from.offset(dx, dy, dz).immutable();
        if (!TerrainContext.canStep(access, from, to)) return;
        Edge standard = StepAndParkourEvaluator.traverse(access, from, dx, dz, dy, sprint);
        double cost = standard == null ? cardinalCost(access, from, to, sprint) : standard.cost();
        put(edges, new Edge(from.immutable(), to, cost), access);
    }

    private static double cardinalCost(TerrainContext.Access access, BlockPos from, BlockPos to, boolean sprint) {
        int dy = to.getY() - from.getY();
        double cost = (sprint ? TerrainContext.SPRINT_ONE_BLOCK_COST : TerrainContext.WALK_ONE_BLOCK_COST)
                * Math.hypot(to.getX() - from.getX(), to.getZ() - from.getZ()) + TerrainContext.avoidanceCost(access, to);
        if (dy > 0) cost += TerrainContext.JUMP_ONE_BLOCK_COST;
        if (dy < 0) cost += Math.max(TerrainContext.FALL_N_BLOCKS_COST[Math.abs(dy)], TerrainContext.CENTER_AFTER_FALL_COST);
        return cost;
    }

    static boolean isAscendingGap(BlockPos from, BlockPos to) {
        int dx = to.getX() - from.getX(), dy = to.getY() - from.getY(), dz = to.getZ() - from.getZ();
        return dy >= 1 && Math.max(Math.abs(dx), Math.abs(dz)) > 2;
    }

    /** Reject only multi-block diagonal gaps; cardinal gaps and (2,1) diagonals remain valid. */
    public static boolean isRejectedGap(int dx, int dz) {
        return dx != 0 && dz != 0 && Math.abs(dx) + Math.abs(dz) > 3;
    }

    static boolean isRejectedGap(BlockPos from, BlockPos to) {
        return isRejectedGap(to.getX() - from.getX(), to.getZ() - from.getZ());
    }

    private static Edge adjustEdge(TerrainContext.Access access, Edge edge) {
        if (edge == null) return null;
        BlockPos from = edge.from(), to = edge.to();
        if (TerrainClimbableEvaluator.isClimbableEdge(access, from, to)) return edge;
        double rise = TerrainContext.surfaceRise(access, from, to);
        if (!Double.isFinite(rise) || rise < 0.0) return edge;
        int nodeRise = to.getY() - from.getY();
        boolean stairTransition = TerrainContext.isStairTransition(access, from, to);
        if (rise > TerrainSurfacePolicy.MAX_JUMP_RISE
                && !(stairTransition && nodeRise >= 0 && nodeRise <= 1)) return null;
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ();
        if (Math.abs(dx) > 1 || Math.abs(dz) > 1 || dx == 0 && dz == 0) return edge;
        double costRise = stairTransition ? Math.min(rise, Math.max(0, nodeRise)) : rise;
        double cost = TerrainSurfacePolicy.stepCost(TerrainSurfacePolicy.supportState(access, to), costRise, edge.cost());
        return cost == edge.cost() ? edge : new Edge(from.immutable(), to.immutable(), cost);
    }

    private static void put(Map<BlockPos, Edge> edges, Edge edge, TerrainContext.Access access) {
        edge = adjustEdge(access, edge);
        if (edge == null || isAscendingGap(edge.from(), edge.to()) || isRejectedGap(edge.from(), edge.to())
                || edge.cost() <= 0.0 || !Double.isFinite(edge.cost()) || edge.cost() >= TerrainContext.COST_INF) return;
        edges.merge(edge.to(), edge, (first, second) -> first.cost() <= second.cost() ? first : second);
    }

    public static boolean withinHorizon(BlockPos start, BlockPos candidate) {
        return Math.abs(candidate.getX() - start.getX()) <= HORIZON_RADIUS
                && Math.abs(candidate.getZ() - start.getZ()) <= HORIZON_RADIUS
                && Math.abs(candidate.getY() - start.getY()) <= VERTICAL_RADIUS;
    }

    public static BlockPos bestSoFar(List<BlockPos> nodes, BlockPos goal) {
        if (nodes == null) return null;
        BlockPos best = null;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (BlockPos node : nodes) {
            double distance = heuristic(node, goal);
            if (distance < bestDistance - 1.0E-9) {
                best = node.immutable();
                bestDistance = distance;
            }
        }
        return best;
    }

    private static double heuristic(BlockPos from, BlockPos to) {
        double dx = from.getX() - to.getX();
        double dy = from.getY() - to.getY();
        double dz = from.getZ() - to.getZ();
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private static List<BlockPos> reconstruct(Map<BlockPos, BlockPos> parents, BlockPos start, BlockPos end) {
        List<BlockPos> route = new ArrayList<>();
        BlockPos cursor = end;
        while (cursor != null) {
            route.add(cursor.immutable());
            if (cursor.equals(start)) {
                Collections.reverse(route);
                return immutableRoute(route);
            }
            cursor = parents.get(cursor);
        }
        return EMPTY;
    }

    public static List<BlockPos> immutableRoute(List<BlockPos> nodes) {
        if (nodes == null || nodes.isEmpty()) return EMPTY;
        List<BlockPos> copy = new ArrayList<>(nodes.size());
        for (BlockPos node : nodes) copy.add(node.immutable());
        return List.copyOf(copy);
    }

    private record QueueEntry(BlockPos pos, double f, double g, long order) {
    }
}
