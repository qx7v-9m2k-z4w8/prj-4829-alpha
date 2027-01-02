package com.povrax.aicompanion.navigation;
import com.povrax.aicompanion.core.CompanionDebugEvents;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.aquatic.AquaticContext;
import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.TransparentBlock; import net.minecraft.world.level.block.StainedGlassBlock; import net.minecraft.world.level.block.TintedGlassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function; /** Synchronous bounded local pathfinding with a coarse macro-goal tier. */
public final class VanillaPathfinder {
    public static final int REFRESH_INTERVAL_TICKS = 15;
    public static final int LOCAL_HORIZONTAL_RADIUS = 16;
    public static final int LOCAL_VERTICAL_RADIUS = 32;
    public static final int HORIZON_RADIUS = LOCAL_HORIZONTAL_RADIUS;
    public static final int MAX_VISITED_NODES = 2500, MAX_PARTIAL_ROUTE_NODES = 48;
    public static final double TARGET_MOVE_THRESHOLD = 2.5;
    static final double PARTIAL_ROUTE_REFRESH_DISTANCE = 3.5;
    private static final int REACH_RANGE = 1, GROUND_SEARCH_DEPTH = 32;
    private static final float VISITED_NODES_MULTIPLIER = 1.0F;
    /* Euclidean bound covers the local region, including its vertical corners. */
    private static final float LOCAL_PATH_DISTANCE = 48.0F;
    private final FollowPathEvaluator evaluator = new FollowPathEvaluator();
    private final PathFinder pathFinder;
    private final MacroHorizonPlanner macroPlanner = new MacroHorizonPlanner();
    private ServerLevel proxyLevel;
    private ServerLevel routeLevel;
    private Mob proxy;
    private List<BlockPos> route = List.of();
    private boolean routeReachable;
    private boolean partialRoute;
    private BlockPos lastGoal;
    private Vec3 lastTargetPosition;
    private long lastRefreshTick = Long.MIN_VALUE;
    public VanillaPathfinder() { this(false); }
    public VanillaPathfinder(boolean canFloat) {
        evaluator.setCanPassDoors(true);
        evaluator.setCanOpenDoors(false);
        evaluator.setCanFloat(canFloat);
        pathFinder = new PathFinder(evaluator, MAX_VISITED_NODES);
    }
    public List<BlockPos> update(CompanionPlayer self, LivingEntity target) { return update(self, target, null); }
    public List<BlockPos> update(CompanionPlayer self, LivingEntity target, BlockPos goal) {
        ServerLevel level = self.serverLevel();
        if (routeLevel != level) {
            routeLevel = level;
            lastGoal = null;
            lastTargetPosition = null;
            lastRefreshTick = Long.MIN_VALUE;
            partialRoute = false;
            macroPlanner.reset();
        }
        long tick = level.getServer().getTickCount();
        boolean followTarget = goal == null;
        if (!followTarget) macroPlanner.reset();
        if (goal == null) goal = resolveGroundGoal(level, target);
        BlockPos selected = followTarget ? macroPlanner.update(self.blockPosition(), goal, tick,
                MacroHorizonPlanner.access(level)) : goal;
        Vec3 targetPosition = target.position();
        boolean complete = routeReachable && !partialRoute;
        if (shouldRefresh(lastTargetPosition, targetPosition, lastRefreshTick, tick, complete, route, self.position())
                || !selected.equals(lastGoal)) {
            route = calculate(self, selected);
            partialRoute = !selected.equals(goal) || !routeReachable;
            lastGoal = selected;
            lastTargetPosition = targetPosition;
            lastRefreshTick = tick;
            CompanionDebugEvents.log("VanillaPathfinder", "target=" + selected + " nodes=" + route.size());
        }
        publish(self, target);
        return route;
    }
    /** Resolve an airborne player to the continuous collision surface below the target. */
    public static BlockPos resolveGroundGoal(ServerLevel level, LivingEntity target) {
        if (level == null || target == null) return null; BlockPos pos = target.blockPosition(); boolean airborne = !target.onGround() && !com.povrax.aicompanion.navigation.aquatic.AquaticEntityTarget.inWater(level, target); if (!airborne) return pos;
        for (int distance = 0; distance <= GROUND_SEARCH_DEPTH; distance++) for (BlockPos column : groundColumns(pos, target.getBoundingBox())) { BlockPos candidate = column.below(distance); if (!level.isLoaded(candidate)) continue; var shape = level.getBlockState(candidate).getCollisionShape(level, candidate); if (!shape.isEmpty()) return BlockPos.containing(candidate.getX(), TerrainContext.surfaceY(candidate, shape), candidate.getZ()); } return pos;
    }
    static List<BlockPos> groundColumns(BlockPos target, AABB box) {
        List<BlockPos> columns = new ArrayList<>(); columns.add(target);
        addGroundColumn(columns, target.getY(), box.minX, box.minZ); addGroundColumn(columns, target.getY(), box.minX, box.maxZ);
        addGroundColumn(columns, target.getY(), box.maxX, box.minZ); addGroundColumn(columns, target.getY(), box.maxX, box.maxZ);
        return columns;
    }
    private static void addGroundColumn(List<BlockPos> columns, int y, double x, double z) {
        BlockPos pos = BlockPos.containing(x, y, z); if (!columns.contains(pos)) columns.add(pos);
    }
    static BlockPos resolveGroundGoal(BlockPos target, boolean airborne, Function<BlockPos, Boolean> solidGround) { return resolveGroundGoal(target, List.of(target), airborne, solidGround); }
    static BlockPos resolveGroundGoal(BlockPos target, List<BlockPos> columns, boolean airborne, Function<BlockPos, Boolean> solidGround) {
        if (!airborne) return target;
        for (int distance = 0; distance <= GROUND_SEARCH_DEPTH; distance++) {
            for (BlockPos column : columns) { BlockPos candidate = column.below(distance); if (solidGround.apply(candidate)) return candidate.above(); }
        }
        return target;
    }
    /** Calculate one bounded local path; the proxy is deliberately never added to the level. */
    public List<BlockPos> calculate(CompanionPlayer self, BlockPos goal) {
        ServerLevel level = self.serverLevel();
        Mob mob = proxy(self, level);
        BlockPos start = mob.blockPosition();
        int radius = regionRadius(start, goal);
        PathNavigationRegion region = new FallbackRegion(level,
                start.offset(-radius, -LOCAL_VERTICAL_RADIUS, -radius),
                start.offset(radius, LOCAL_VERTICAL_RADIUS, radius));
        evaluator.setCanOpenDoors(true);
        try {
            List<BlockPos> nodes = findRoute(region, mob, goal, LOCAL_PATH_DISTANCE);
            if (shouldUseDoorFallback(nodes)) {
                evaluator.setCanOpenDoors(false);
                nodes = findRoute(region, mob, goal, LOCAL_PATH_DISTANCE);
            }
            return nodes;
        } finally {
            evaluator.setCanOpenDoors(false);
        }
    }
    /** Keeps non-doorway transparent walls and iron doorways solid to the fallback pathfinder. */
    static BlockState fallbackState(BlockState state) {
        if (state == null) return null;
        if (state.is(Blocks.GLASS) || state.getBlock() instanceof StainedGlassBlock || state.getBlock() instanceof TintedGlassBlock) return state;
        return !TerrainContext.isTraversableDoorway(state)
                && (TerrainContext.isDoorwayBlock(state) || state.getBlock() instanceof TransparentBlock
                || state.getBlock() instanceof IronBarsBlock) ? Blocks.STONE.defaultBlockState() : state;
    }
    private static final class FallbackRegion extends PathNavigationRegion {
        FallbackRegion(ServerLevel level, BlockPos min, BlockPos max) { super(level, min, max); }
        @Override public BlockState getBlockState(BlockPos pos) { return fallbackState(super.getBlockState(pos)); }
    }
    private List<BlockPos> findRoute(PathNavigationRegion region, Mob mob, BlockPos goal, float followRange) {
        Path path = pathFinder.findPath(region, mob, Set.of(goal), pathDistance(followRange), REACH_RANGE,
                VISITED_NODES_MULTIPLIER);
        if (path == null) { routeReachable = false; return List.of(); }
        routeReachable = path.canReach(); List<BlockPos> nodes = new ArrayList<>(path.getNodeCount());
        for (int i = 0; i < path.getNodeCount(); i++) nodes.add(path.getNodePos(i).immutable());
        return emittedRoute(nodes, routeReachable);
    }
    static boolean shouldUseDoorFallback(List<BlockPos> route) {
        return route.isEmpty();
    }
    static int regionRadius(float followRange) {
        return LOCAL_HORIZONTAL_RADIUS;
    }
    static int regionRadius(BlockPos start, BlockPos goal) {
        double distance = MacroHorizonPlanner.horizontalDistance(start, goal);
        if (distance > MacroHorizonPlanner.NEAR_DISTANCE) return LOCAL_HORIZONTAL_RADIUS;
        return Math.max(LOCAL_HORIZONTAL_RADIUS, (int) Math.ceil(distance));
    }
    static float pathDistance(float followRange) {
        return LOCAL_PATH_DISTANCE;
    }
    static float waterMalus(boolean waterPathfinding, float fallback) {
        return waterPathfinding ? 0.0F : fallback;
    }
    public boolean isRouteReachable() {
        return routeReachable;
    }
    public void cancel() {
        route = List.of();
        routeReachable = false;
        partialRoute = false;
        lastGoal = null;
        lastTargetPosition = null;
        lastRefreshTick = Long.MIN_VALUE;
        proxy = null;
        proxyLevel = null;
        routeLevel = null;
        macroPlanner.reset();
    }
    static boolean shouldRefresh(Vec3 previousTarget, Vec3 target, long previousTick, long tick) {
        if (previousTarget == null) return true;
        if (tick - previousTick >= REFRESH_INTERVAL_TICKS) return true;
        return previousTarget.distanceToSqr(target) > TARGET_MOVE_THRESHOLD * TARGET_MOVE_THRESHOLD;
    }
    static boolean shouldRefresh(Vec3 previousTarget, Vec3 target, long previousTick, long tick,
                                 boolean routeReachable, List<BlockPos> route, Vec3 selfPos) {
        return shouldRefreshPartialRoute(routeReachable, route, selfPos)
                || shouldRefresh(previousTarget, target, previousTick, tick);
    }
    static boolean shouldRefreshPartialRoute(boolean routeReachable, List<BlockPos> route, Vec3 selfPos) {
        if (routeReachable || route == null || route.isEmpty()) return false;
        BlockPos lastNode = route.get(route.size() - 1);
        double distance = PARTIAL_ROUTE_REFRESH_DISTANCE;
        return selfPos.distanceToSqr(lastNode.getBottomCenter()) <= distance * distance;
    }
    /** Validates fallback nodes, headroom, support, and every crossed transition. */
    public static boolean validFallbackRoute(List<BlockPos> route, BlockPos start, Function<BlockPos, Boolean> passable,
                                              Function<BlockPos, Boolean> supported) {
        if (route == null || start == null || passable == null || supported == null) return false;
        BlockPos previous = start; for (BlockPos node : route) {
            if (node == null || !passable.apply(node) || !passable.apply(node.above()) || !supported.apply(node.below())) return false;
            if (!validFallbackStep(previous, node, passable)) return false;
            previous = node;
        }
        return true;
    }
    private static boolean validFallbackStep(BlockPos from, BlockPos to, Function<BlockPos, Boolean> passable) {
        int dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), steps = Math.max(Math.abs(dx), Math.abs(dz));
        for (int i = 1; i < steps; i++) {
            BlockPos mid = new BlockPos(from.getX() + (int) Math.round(dx * (double) i / steps), from.getY(),
                    from.getZ() + (int) Math.round(dz * (double) i / steps));
            if (!passable.apply(mid) || !passable.apply(mid.above())) return false;
        }
        return Math.abs(dx) != 1 || Math.abs(dz) != 1
                || passable.apply(new BlockPos(to.getX(), from.getY(), from.getZ()))
                && passable.apply(new BlockPos(from.getX(), from.getY(), to.getZ()));
    }
    static List<BlockPos> emittedRoute(List<BlockPos> nodes, boolean reachable) { if (reachable) return immutableRoute(nodes); if (nodes == null || nodes.isEmpty()) return List.of(); return immutableRoute(nodes.subList(0, Math.min(nodes.size(), MAX_PARTIAL_ROUTE_NODES))); }
    static List<BlockPos> immutableRoute(List<BlockPos> nodes) {
        if (nodes == null || nodes.isEmpty()) return List.of(); List<BlockPos> copy = new ArrayList<>(nodes.size());
        for (BlockPos node : nodes) copy.add(node.immutable());
        return List.copyOf(copy);
    }
    private Mob proxy(CompanionPlayer self, ServerLevel level) {
        boolean swimProxy = FollowPathfindingProxy.shouldUseSwimmingProxy(self, evaluator.isFloatAllowed());
        if (proxyLevel != level || proxy == null || (proxy instanceof FollowPathfindingProxy) != swimProxy) {
            proxyLevel = level;
            proxy = swimProxy ? new FollowPathfindingProxy(level) : new Zombie(EntityType.ZOMBIE, level);
        }
        proxy.setPos(self.getX(), self.getY(), self.getZ());
        proxy.setOnGround(true);
        FollowPathfindingProxy.prepare(proxy, swimProxy);
        if (evaluator.isFloatAllowed()) {
            proxy.setPathfindingMalus(PathType.WATER, waterMalus(true, proxy.getPathfindingMalus(PathType.WATER)));
            proxy.setPathfindingMalus(PathType.WATER_BORDER,
                    waterMalus(true, proxy.getPathfindingMalus(PathType.WATER_BORDER)));
        }
        return proxy;
    }
    private void publish(CompanionPlayer self, LivingEntity target) {
        Vec3 eye = self.getEyePosition();
        CompanionDebugEvents.emitFrame(new CompanionDebugEvents.Frame(
                self.getUUID(), self.getName().getString(), self.position(), self.getBoundingBox(),
                target.position(), route, eye, eye.add(self.getLookAngle().scale(8.0))));
    }
}
