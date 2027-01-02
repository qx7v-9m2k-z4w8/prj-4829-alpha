package com.povrax.aicompanion.navigation.terrain; import com.povrax.aicompanion.core.CompanionDebugEvents; import com.povrax.aicompanion.core.CompanionPlayer; import com.povrax.aicompanion.navigation.DebugLogger; import com.povrax.aicompanion.navigation.FollowRangePolicy; import com.povrax.aicompanion.navigation.VanillaPathfinder; import net.minecraft.core.BlockPos; import net.minecraft.core.Direction; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.level.block.DoorBlock; import net.minecraft.world.level.block.FenceGateBlock; import net.minecraft.world.level.block.LadderBlock; import net.minecraft.world.level.block.TrapDoorBlock; import net.minecraft.world.level.block.TransparentBlock; import net.minecraft.world.level.block.IronBarsBlock; import net.minecraft.world.level.block.state.BlockState; import net.minecraft.world.level.material.Fluids; import net.minecraft.world.phys.AABB; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.phys.Vec3; import java.util.ArrayList; import java.util.HashSet; import java.util.LinkedHashMap; import java.util.UUID; import java.util.List; import java.util.Set; import java.util.function.Predicate;
/** Connects bounded terrain routes to the existing land follow controller. */
public final class TerrainRouteBridge {
    private static final int REFRESH_TICKS = 12, FAR_REFRESH_TICKS = 16, MAX_STALL_TICKS = 8, MIN_PROGRESS_NODES = 4; private static final LinkedHashMap<UUID, Long> SNAPSHOT_LAST = new LinkedHashMap<>();
    private static final Set<UUID> SNAPSHOT_CLAIMED = new HashSet<>(); private static int snapshotCursor; private static long snapshotTick = Long.MIN_VALUE;
    private static final double TARGET_MOVE_THRESHOLD = 2.5, FAR_TARGET_DISTANCE = 20.0; private static final double LANDING_DISTANCE = 0.65, PROGRESS_DISTANCE_SQR = 0.04, LEDGE_TAKEOFF_DISTANCE = 0.30;
    private final VanillaPathfinder fallback = new VanillaPathfinder();
    private TerrainContext.Access access; private CompanionPlayer owner; private ServerLevel level;
    private List<BlockPos> route = List.of(), lastAStarRoute = List.of(), pendingRoute = List.of();
    private BlockPos lastGoal, unreachableGoal, asyncGoal;
    private Vec3 lastTargetPosition, progressAnchor;
    private long lastRefreshTick = Long.MIN_VALUE, lastSearchTick = Long.MIN_VALUE, lastProgressTick = Long.MIN_VALUE;
    private long unreachableTick = Long.MIN_VALUE, searchProgressTick = Long.MIN_VALUE, asyncRequest = Long.MIN_VALUE;
    private boolean asyncPending, fallbackMode, fallbackDeferred, initialized;
    public List<BlockPos> update(CompanionPlayer self, LivingEntity target) {
        long terrainStarted = System.nanoTime(); try {
            CompanionDebugEvents.heartbeat("TERRAIN_ROUTE", "update");
            if (target == null) { cancel(); return route; }
            ServerLevel currentLevel = self.serverLevel(); TerrainContext.Access currentAccess = access(self);
            Vec3 targetPosition = target.position(), position = self.position(); long tick = currentLevel.getServer().getTickCount();
            if (!FollowRangePolicy.withinRange(Math.hypot(targetPosition.x - position.x, targetPosition.z - position.z)) || !routeLoaded(currentAccess, self.blockPosition(), target.blockPosition())) { resetRoute(); publish(self, target, route); return route; }
            BlockPos goal = resolveGoal(self, target, currentAccess);
            if (brokenRouteSupport(currentAccess, route, route.indexOf(self.blockPosition()))) resetRoute();
            boolean goalChanged = !goal.equals(lastGoal);
            if (goalChanged && (!asyncPending || !isAsyncRouteCurrent(goal, asyncGoal))) cancelAsync();
            boolean preserveBackoff = unreachableTick != Long.MIN_VALUE && unreachableGoal != null && shouldPreserveBackoff(goal, unreachableGoal);
            boolean recentProgress = progress(position, tick);
            if (goalChanged) { lastGoal = goal.immutable(); if (route.isEmpty()) lastAStarRoute = List.of(); searchProgressTick = lastProgressTick; if (!preserveBackoff) clearUnreachable(); if (route.isEmpty()) fallbackMode = fallbackDeferred = false; }
            if (unreachableTick != Long.MIN_VALUE && !preserveBackoff && (!goal.equals(unreachableGoal) || lastProgressTick > unreachableTick)) clearUnreachable();
            if (shouldHoldForBackoff(fallbackDeferred, route.isEmpty(), tick, unreachableTick)) { cancelAsync(); publish(self, target, route); return route; }
            if (unreachableTick != Long.MIN_VALUE && (!fallbackDeferred || !route.isEmpty())) clearUnreachable();
            pollAsync(self, goal, currentAccess, tick);
            boolean initialSpawn = !initialized && route.isEmpty(); initialized = true;
            boolean moved = lastTargetPosition != null && targetPosition.distanceToSqr(lastTargetPosition) > TARGET_MOVE_THRESHOLD * TARGET_MOVE_THRESHOLD; int stallTicks = stallTicks(tick);
            boolean valid = isRouteActive(route, stallTicks), progressing = valid && recentProgress;
            boolean refresh = shouldRefreshRoute(goalChanged, moved, valid, progressing, self.position().distanceTo(targetPosition), lastRefreshTick, tick);
            boolean searchAllowed = TerrainAStarPathfinder.shouldSearch(tick, self.getId(), initialSpawn);
            if (fallbackDeferred) { boolean parkour = isParkourRoute(lastAStarRoute), elevated = isElevatedParkour(self.blockPosition(), currentAccess);
                if (!canUseFallback(true, parkour, elevated, false)) fallbackDeferred = false;
                else if (AsyncTerrainPlanner.claimFallback(tick)) { runFallback(self, target, goal, tick); return route; } else { publish(self, target, route); return route; } }
            if (refresh && !asyncPending && !fallbackDeferred && lastSearchTick != tick && searchAllowed && claimSnapshot(self.getUUID(), tick)) {
                try {
                    BlockPos start = initialSpawn ? surfaceStart(currentAccess, self.blockPosition()) : self.blockPosition(); TerrainVoxelSnapshot snapshot = TerrainVoxelSnapshot.capture(currentAccess, start, tick);
                    long request = AsyncTerrainPlanner.submit(self.getUUID(), snapshot, start, goal, false, TerrainAStarPathfinder.MAX_VISITED_NODES);
                    lastSearchTick = tick; lastRefreshTick = tick; searchProgressTick = lastProgressTick;
                    lastTargetPosition = targetPosition; asyncPending = request != Long.MIN_VALUE; asyncRequest = asyncPending ? request : Long.MIN_VALUE;
                    asyncGoal = asyncPending ? goal.immutable() : null;
                } catch (RuntimeException ignored) { asyncPending = false; asyncRequest = Long.MIN_VALUE; asyncGoal = null; }
            }
            List<BlockPos> output = queuedOutput(self, target, currentAccess, route); publish(self, target, output);
            CompanionDebugEvents.transition("terrain-route", fallbackMode ? "fallback" : asyncPending ? "async" : "astar", "goal=" + goal + " nodes=" + output.size());
            return output;
        } finally { DebugLogger.terrain(terrainStarted); }
    }
    static List<BlockPos> retainRoute(List<BlockPos> current, List<BlockPos> candidate, boolean valid) { return valid && candidate != null && !candidate.isEmpty() ? candidate : current; }
    private void pollAsync(CompanionPlayer self, BlockPos goal, TerrainContext.Access currentAccess, long tick) {
        if (!asyncPending) return;
        AsyncTerrainPlanner.Result result = AsyncTerrainPlanner.poll(self.getUUID());
        if (result == null || result.requestId() != asyncRequest) return;
        asyncPending = false; asyncRequest = Long.MIN_VALUE; asyncGoal = null; lastRefreshTick = tick; if (result.failed()) { fallbackDeferred = route.isEmpty(); return; }
        if (!isAsyncRouteCurrent(goal, result.goal())) { fallbackDeferred = route.isEmpty(); lastRefreshTick = Long.MIN_VALUE; return; }
        pendingRoute = result.route(); searchProgressTick = lastProgressTick;
        if (pendingRoute.isEmpty()) { fallbackDeferred = route.isEmpty(); return; }
        if (hasForbiddenBarrier(currentAccess, pendingRoute)) { fallbackDeferred = route.isEmpty(); return; }
        if (brokenRouteSupport(currentAccess, pendingRoute, pendingRoute.indexOf(self.blockPosition()))) { fallbackDeferred = route.isEmpty(); return; }
        lastAStarRoute = pendingRoute; route = retainRoute(route, pendingRoute, true); pendingRoute = List.of(); fallbackMode = false; fallbackDeferred = false;
    }
    private void runFallback(CompanionPlayer self, LivingEntity target, BlockPos goal, long tick) {
        long vanillaStarted = System.nanoTime(); List<BlockPos> result = fallback.update(self, target, goal);
        DebugLogger.vanilla(vanillaStarted);
        fallbackRoute(result, goal, tick);
        fallbackMode = !route.isEmpty(); lastTargetPosition = target.position(); lastRefreshTick = tick;
        publish(self, target, route); CompanionDebugEvents.transition("terrain-route", "fallback", "goal=" + goal + " nodes=" + route.size());
    }
    static boolean shouldHoldForBackoff(boolean fallbackDeferred, boolean routeEmpty, long tick, long unreachableTick) { return routeEmpty && !fallbackDeferred && TerrainAStarPathfinder.isBackoffActive(tick, unreachableTick); }
    static boolean shouldEnterUnreachableBackoff(boolean progressed, boolean detourAttempted, List<BlockPos> lastAStarRoute, List<BlockPos> route) { return !progressed && !detourAttempted && TerrainAStarPathfinder.isUnusableRoute(lastAStarRoute) && TerrainAStarPathfinder.isUnusableRoute(route); }
    private void fallbackRoute(List<BlockPos> result, BlockPos goal, long tick) {
        boolean progressed = lastProgressTick > searchProgressTick; boolean detourAttempted = owner != null && access != null && result != null && !result.isEmpty();
        List<BlockPos> selected = owner == null ? List.of() : selectFallbackRoute(access, result, owner.blockPosition(), goal, fallback.isRouteReachable());
        boolean retain = owner != null && !route.isEmpty() && isRouteActive(route, stallTicks(tick)) && selected.isEmpty(); route = retain ? route : selected; fallbackDeferred = false;
        if (detourAttempted) clearUnreachable();
        if (shouldEnterUnreachableBackoff(progressed, detourAttempted, lastAStarRoute, route)) {
            boolean entering = unreachableTick == Long.MIN_VALUE;
            unreachableTick = tick; unreachableGoal = goal.immutable(); route = List.of();
            if (entering) CompanionDebugEvents.transition("terrain-route", "unreachable-backoff", "goal=" + goal);
        }
        searchProgressTick = lastProgressTick;
    }
    private TerrainContext.Access access(CompanionPlayer self) {
        if (owner != self || level != self.serverLevel()) { cancelAsync(); if (owner != null) unregisterSnapshot(owner.getUUID()); owner = self; level = self.serverLevel(); access = new TerrainContext(self).access(); resetRoute(); }
        registerSnapshot(self.getUUID());
        return access;
    }
    private void cancelAsync() { if (owner != null) AsyncTerrainPlanner.cancel(owner.getUUID());
        asyncPending = false; asyncRequest = Long.MIN_VALUE; asyncGoal = null;
    }
    private void clearUnreachable() { unreachableTick = Long.MIN_VALUE; unreachableGoal = null; } private void resetRoute() {
        cancelAsync(); route = List.of(); pendingRoute = List.of(); lastGoal = null; lastTargetPosition = null; progressAnchor = null;
        lastRefreshTick = lastSearchTick = lastProgressTick = Long.MIN_VALUE; fallbackMode = fallbackDeferred = false;
        unreachableTick = searchProgressTick = Long.MIN_VALUE; unreachableGoal = null; lastAStarRoute = List.of(); initialized = false;
    }
    private int stallTicks(long tick) { if (route.isEmpty() || lastProgressTick == Long.MIN_VALUE) return 0; return (int) Math.max(0, Math.min(MAX_STALL_TICKS, tick - lastProgressTick));
    }
    private BlockPos resolveGoal(CompanionPlayer self, LivingEntity target, TerrainContext.Access access) {
        BlockPos requested = target.blockPosition();
        if (isWaterTarget(target, access)) return stabilizeWaterGoal(requested, target.getY(), true);
        BlockPos resolved = resolveGoal(access, requested, groundColumns(requested, target.getBoundingBox()));
        return resolved.equals(requested) ? VanillaPathfinder.resolveGroundGoal(self.serverLevel(), target) : resolved;
    }
    static BlockPos stabilizeWaterGoal(BlockPos requested, double y, boolean water) { return requested == null || !water || !Double.isFinite(y) ? requested : new BlockPos(requested.getX(), (int) Math.floor(y - 0.5), requested.getZ()); }
    static boolean waterAt(TerrainContext.Access access, BlockPos pos) { if (access == null || pos == null || !access.isLoaded(pos)) return false; BlockState state = access.stateAt(pos); return state != null && (state.getFluidState().getType() == Fluids.WATER || state.getFluidState().getType() == Fluids.FLOWING_WATER); }
    private static boolean isWaterTarget(LivingEntity target, TerrainContext.Access access) { return target != null && (target.isInWater() || waterAt(access, target.blockPosition()) || waterAt(access, BlockPos.containing(target.getX(), target.getY() - 0.6, target.getZ()))); }
    public void cancel() { fallback.cancel(); if (owner != null) unregisterSnapshot(owner.getUUID()); resetRoute(); owner = null; level = null; access = null; }
    public boolean isFallback() { return fallbackMode && !fallbackDeferred; }
    private List<BlockPos> queuedOutput(CompanionPlayer self, LivingEntity target, TerrainContext.Access access, List<BlockPos> route) { if (!shouldUseQueuedStep(route, asyncPending)) return route; Vec3 queued = queuedStepTarget(self.position(), target.position(), access); return queued == null || queued.equals(self.position()) ? route : List.of(BlockPos.containing(queued)); }
    private void publish(CompanionPlayer self, LivingEntity target, List<BlockPos> route) {
        Vec3 eye = self.getEyePosition(); CompanionDebugEvents.emitFrame(new CompanionDebugEvents.Frame(
                self.getUUID(), self.getName().getString(), self.position(), self.getBoundingBox(), target.position(), route, eye, eye.add(self.getLookAngle().scale(8.0))));
    }
    static boolean routeLoaded(TerrainContext.Access access, BlockPos start, BlockPos target) { return access != null && access.isLoaded(start) && access.isLoaded(target); } static boolean shouldUseQueuedStep(List<BlockPos> route, boolean queued) { return queued && (route == null || route.isEmpty()); }
    static Vec3 queuedStepTarget(Vec3 from, Vec3 target, TerrainContext.Access access) {
        if (from == null || target == null || access == null || !Double.isFinite(from.lengthSqr()) || !Double.isFinite(target.lengthSqr())) return from; Vec3 delta = target.subtract(from); double distance = delta.length(); if (!Double.isFinite(distance) || distance <= 1.0E-6) return from;
        BlockPos current = BlockPos.containing(from), goal = BlockPos.containing(target); if (!access.isLoaded(current) || !access.isLoaded(goal)) return from; Vec3 destination = from.add(delta.scale(Math.min(1.0, distance) / distance)); BlockPos node = BlockPos.containing(destination);
        return isValidQueuedStep(access, current, node) ? destination : from; }
    static List<BlockPos> selectFallbackRoute(TerrainContext.Access access, List<BlockPos> result, BlockPos start, BlockPos goal, boolean complete) { if (access == null || start == null || result == null || result.isEmpty()) return List.of(); if (complete) return validFallbackRoute(access, result, start) ? result : List.of(); return validatedProgressPrefix(access, result, start, goal); }
    static List<BlockPos> validatedProgressPrefix(TerrainContext.Access access, List<BlockPos> route, BlockPos start, BlockPos goal) { if (access == null || route == null || route.isEmpty() || start == null || goal == null) return List.of();
        boolean includesStart = start.equals(route.get(0)); int first = includesStart ? 1 : 0, accepted = 0, end = route.size() - (route.size() - first) % 2;
        List<BlockPos> prefix = new ArrayList<>(); BlockPos previous = start; if (includesStart) { if (!validFallbackRoute(access, List.of(start), start)) return List.of(); prefix.add(start); }
        for (int index = first; index < end; index += 2) { boolean progressing = false;
            for (int candidate = index + 1; candidate < end && !progressing; candidate++) { BlockPos waypoint = route.get(candidate), firstNode = route.get(index), secondNode = route.get(index + 1);
                progressing = waypoint != null && firstNode != null && secondNode != null && firstNode.distSqr(waypoint) < previous.distSqr(waypoint) - 1.0E-9 && secondNode.distSqr(waypoint) < firstNode.distSqr(waypoint) - 1.0E-9; }
            if (!progressing) return accepted >= MIN_PROGRESS_NODES ? List.copyOf(prefix) : List.of(); for (int i = index; i < index + 2; i++) { BlockPos node = route.get(i);
                boolean validNode = node != null && (TerrainRoutePrefix.isUpwardParkourStep(previous, node)
                        ? TerrainRoutePrefix.validUpwardStep(previous, node, pos -> fallbackPassable(access, pos), pos -> fallbackSupported(access, pos))
                        : validFallbackRoute(access, List.of(node), previous));
                if (node == null || prefix.contains(node) || node.equals(start) || !validNode) return accepted >= MIN_PROGRESS_NODES ? List.copyOf(prefix) : List.of(); prefix.add(node); previous = node; accepted++; } }
        return accepted >= MIN_PROGRESS_NODES ? List.copyOf(prefix) : List.of(); }
    static boolean hasForbiddenBarrier(TerrainContext.Access access, List<BlockPos> route) { if (route == null) return false; for (BlockPos node : route) for (BlockPos pos : new BlockPos[]{node, node.above(), node.below()}) { BlockState state = access.stateAt(pos);
        if (state != null && (TerrainContext.isDoorwayBlock(state) && !TerrainContext.isTraversableDoorway(state) || state.getBlock() instanceof IronBarsBlock || state.getBlock() instanceof TransparentBlock && !(pos.equals(node.below()) && TerrainContext.canWalkOn(access, pos)))) return true; } return false; }
    static boolean validFallbackRoute(TerrainContext.Access access, List<BlockPos> route, BlockPos start) { if (access == null || start == null) return false; boolean valid = VanillaPathfinder.validFallbackRoute(route, start, pos -> fallbackPassable(access, pos), pos -> fallbackSupported(access, pos)) || TerrainRoutePrefix.validRoute(route, start, pos -> fallbackPassable(access, pos), pos -> fallbackSupported(access, pos)); return valid && validDiagonalFallback(access, route, start); }
    private static boolean validDiagonalFallback(TerrainContext.Access access, List<BlockPos> route, BlockPos start) { BlockPos previous = start; for (BlockPos node : route) { if (Math.abs(node.getX() - previous.getX()) == 1 && Math.abs(node.getZ() - previous.getZ()) == 1) { BlockPos sideX = new BlockPos(node.getX(), previous.getY(), previous.getZ()), sideZ = new BlockPos(previous.getX(), previous.getY(), node.getZ()); if (fallbackBarrier(access, sideX) || fallbackBarrier(access, sideZ)) return false; } previous = node; } return true; }
    private static boolean fallbackBarrier(TerrainContext.Access access, BlockPos pos) { BlockState state = access.stateAt(pos); return state != null && (TerrainContext.isDoorwayBlock(state) || state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof IronBarsBlock || !access.clearAt(pos)); }
    private static boolean fallbackPassable(TerrainContext.Access access, BlockPos pos) { if (access == null || pos == null || !access.isLoaded(pos)) return false; BlockState state = access.stateAt(pos);
        if (state == null) return false;
        if (TerrainContext.isDoorwayBlock(state)) return TerrainContext.isTraversableDoorway(state) && TerrainContext.canWalkThrough(access, pos);
        if (state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof IronBarsBlock) return false;
        return isSpecialBlock(state) || TerrainContext.fullyPassable(access, pos) || state.getFluidState().getType() != Fluids.EMPTY;
    }
    private static boolean fallbackSupported(TerrainContext.Access access, BlockPos pos) { if (access == null || pos == null || !access.isLoaded(pos)) return false; BlockState state = access.stateAt(pos), above = access.stateAt(pos.above());
        if (state == null || TerrainContext.isDoorwayBlock(state) || state.getBlock() instanceof IronBarsBlock || state.getBlock() instanceof TransparentBlock && !TerrainContext.canWalkOn(access, pos)) return false;
        return TerrainContext.canWalkOn(access, pos) || isSpecialBlock(above) && !TerrainContext.isDoorwayBlock(above) || state.getFluidState().getType() != Fluids.EMPTY; }
    private static boolean isValidQueuedStep(TerrainContext.Access access, BlockPos current, BlockPos node) {
        if (node == null || node.equals(current) || !access.isLoaded(node)) return false; int dx = Math.abs(node.getX() - current.getX()), dy = Math.abs(node.getY() - current.getY()), dz = Math.abs(node.getZ() - current.getZ()); BlockState state = access.stateAt(node);
        if (state == null || state.getBlock() instanceof TransparentBlock || state.getBlock() instanceof IronBarsBlock) return false;
        return dx + dz <= 1 && dy <= 1 && dx + dz + dy > 0
                && TerrainContext.canWalkOn(access, node.below()) && TerrainContext.canWalkThrough(access, node) && TerrainContext.bodyClear(access, node); }
    static boolean isAsyncRouteCurrent(BlockPos goal, BlockPos resultGoal) { return goal != null && resultGoal != null && goal.distSqr(resultGoal) <= 36.0; }
    static BlockPos surfaceStart(TerrainContext.Access access, BlockPos start) { for (int offset : FollowRangePolicy.surfaceScanOffsets()) { int y = start.getY() + offset; BlockPos feet = new BlockPos(start.getX(), y, start.getZ()); if (TerrainContext.canWalkOn(access, feet.below()) && TerrainContext.canWalkThrough(access, feet) && TerrainContext.canWalkThrough(access, feet.above())) return FollowRangePolicy.validHeightStep(start.getY(), y) ? feet : start; } return start; }
    static synchronized void registerSnapshot(UUID id) { if (id != null && !SNAPSHOT_LAST.containsKey(id)) SNAPSHOT_LAST.put(id, Long.MIN_VALUE); }
    static synchronized void unregisterSnapshot(UUID id) { if (id == null) return; int index = new ArrayList<>(SNAPSHOT_LAST.keySet()).indexOf(id); if (index < 0) return;
        SNAPSHOT_LAST.remove(id); SNAPSHOT_CLAIMED.remove(id); if (index < snapshotCursor) snapshotCursor--;
        snapshotCursor = SNAPSHOT_LAST.isEmpty() ? 0 : Math.floorMod(snapshotCursor, SNAPSHOT_LAST.size()); }
    static synchronized void resetSnapshotScheduler() { SNAPSHOT_LAST.clear(); SNAPSHOT_CLAIMED.clear(); snapshotCursor = 0; snapshotTick = Long.MIN_VALUE; AsyncTerrainPlanner.resetSnapshotBudget(); }
    private static void beginSnapshotTick(long tick) { if (tick == snapshotTick) return; int size = SNAPSHOT_LAST.size();
        if (snapshotTick == Long.MIN_VALUE || tick < snapshotTick) { snapshotCursor = 0; if (tick < snapshotTick) AsyncTerrainPlanner.resetSnapshotBudget(); } else if (size > 0) { long elapsed = tick - snapshotTick; snapshotCursor = (int) ((snapshotCursor + AsyncTerrainPlanner.SNAPSHOT_SLOTS * (elapsed % size)) % size); }
        snapshotTick = tick; SNAPSHOT_CLAIMED.clear(); }
    /** Grants only UUIDs in the eight-slot cyclic turn; the planner owns the global tick budget. */
    static synchronized boolean claimSnapshot(UUID id, long tick) { if (id == null || !SNAPSHOT_LAST.containsKey(id)) return false;
        beginSnapshotTick(tick); int size = SNAPSHOT_LAST.size(); if (size == 0 || SNAPSHOT_CLAIMED.contains(id)) return false;
        snapshotCursor = Math.floorMod(snapshotCursor, size); List<UUID> ids = new ArrayList<>(SNAPSHOT_LAST.keySet());
        for (int offset = 0; offset < AsyncTerrainPlanner.SNAPSHOT_SLOTS && offset < size; offset++) if (id.equals(ids.get((snapshotCursor + offset) % size))) {
            if (!AsyncTerrainPlanner.claimSnapshot(tick)) return false; SNAPSHOT_LAST.put(id, tick); SNAPSHOT_CLAIMED.add(id); return true; }
        return false; }
    public static int replanCooldown(double distance) { return distance > FAR_TARGET_DISTANCE ? FAR_REFRESH_TICKS : REFRESH_TICKS; }
    public static boolean shouldDeferFallback(boolean searchAttemptedThisTick, boolean fallbackMode) { return searchAttemptedThisTick && fallbackMode; }
    public static boolean shouldPreserveBackoff(BlockPos goal, BlockPos failedGoal) { return goal != null && failedGoal != null && goal.distManhattan(failedGoal) < 4; }
    public static boolean isRouteActive(List<BlockPos> route, int stallTicks) { return route != null && route.size() >= 2 && stallTicks >= 0 && stallTicks < MAX_STALL_TICKS; }
    public static boolean canUseFallback(boolean asyncEmpty, boolean parkour, boolean elevated, boolean backoffActive) { return asyncEmpty && !parkour && !elevated && !backoffActive; }
    public static boolean brokenRouteSupport(TerrainContext.Access access, List<BlockPos> route, int currentIndex) { if (access == null || route == null || route.isEmpty()) return false; int first = currentIndex < 0 ? 0 : currentIndex + 1; for (int i = first; i < Math.min(route.size(), first + 2); i++) { BlockPos node = route.get(i); if (node != null && !TerrainContext.canStand(access, node)) return true; } return false; }
    public static boolean shouldRefreshRoute(boolean goalChanged, boolean targetMoved, boolean routeValid, boolean progressing, double distance, long previousTick, long tick) { if (goalChanged || previousTick == Long.MIN_VALUE || tick < previousTick) return true;
        long elapsed = tick - previousTick; if (elapsed < REFRESH_TICKS) return false;
        if (elapsed >= replanCooldown(distance)) return true; return targetMoved && (!routeValid || !progressing || distance <= FAR_TARGET_DISTANCE);
    }
    private boolean progress(Vec3 position, long tick) {
        if (progressAnchor == null || position.distanceToSqr(progressAnchor) >= PROGRESS_DISTANCE_SQR) { progressAnchor = position; lastProgressTick = tick; return true; }
        return tick - lastProgressTick < REFRESH_TICKS;
    }
    public static boolean shouldSuppressFallback(boolean inWater, boolean parkour) { return !inWater && parkour; }
    public static boolean isParkourRoute(List<BlockPos> route) { if (route == null) return false;
        for (int i = 1; i < route.size(); i++) { BlockPos prev = route.get(i - 1), next = route.get(i);
            if (isGapEdge(next.getX() - prev.getX(), next.getZ() - prev.getZ())) return true; }
        return false; }
    public static boolean isElevatedParkour(BlockPos feet, TerrainContext.Access access) {
        if (feet == null || access == null || !TerrainContext.canWalkOn(access, feet.below())) return false;
        int drops = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) { BlockPos side = feet.relative(direction);
            if (!access.isLoaded(side) || !access.isLoaded(side.below(2))) continue;
            if (!TerrainContext.canWalkOn(access, side.below()) && !TerrainContext.canWalkOn(access, side.below(2))) drops++; }
        return drops >= 2;
    }
    /** Center and four horizontal hitbox corners are independent support columns. */
    public static List<BlockPos> groundColumns(BlockPos target, AABB box) { List<BlockPos> columns = new ArrayList<>(); columns.add(target.immutable());
        addGroundColumn(columns, target.getY(), box.minX, box.minZ); addGroundColumn(columns, target.getY(), box.minX, box.maxZ); addGroundColumn(columns, target.getY(), box.maxX, box.minZ); addGroundColumn(columns, target.getY(), box.maxX, box.maxZ);
        return List.copyOf(columns); }
    private static void addGroundColumn(List<BlockPos> columns, int y, double x, double z) { BlockPos pos = BlockPos.containing(x, y, z); if (!columns.contains(pos)) columns.add(pos); }
    /** Resolve only the requested immediate support depths, zero and one. */
    public static BlockPos resolveGoal(TerrainContext.Access access, BlockPos target, List<BlockPos> columns) {
        for (int depth = 0; depth <= 1; depth++) for (BlockPos column : columns) { BlockPos support = column.below(depth), feet = support.above();
            if (TerrainContext.canWalkOn(access, support) && TerrainContext.canWalkThrough(access, feet) && TerrainContext.canWalkThrough(access, feet.above())) return feet.immutable(); }
        return target.immutable();
    }
    public static boolean requiresFallback(ServerLevel level, List<BlockPos> route) { return requiresFallback(route, pos -> level.isLoaded(pos) && isSpecialBlock(level.getBlockState(pos))); }
    public static boolean requiresFallback(List<BlockPos> route, Predicate<BlockPos> special) {
        if (route == null) return true;
        for (BlockPos node : route) if (special.test(node) || special.test(node.above()) || special.test(node.below())) return true;
        return false;
    }
    public static boolean isSpecialBlock(BlockState state) { return state != null && (state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock || state.getBlock() instanceof LadderBlock || ClimbableBlockPolicy.isClimbable(state)); }
    public static boolean isGapEdge(int dx, int dz) { int dist = Math.abs(dx) + Math.abs(dz); return dist >= 2 && !(Math.abs(dx) == 1 && Math.abs(dz) == 1) && !TerrainAStarPathfinder.isRejectedGap(dx, dz); }
    /** Distance two crosses one gap block; distance four crosses three. */
    public static int gapSize(int dx, int dz) { return isGapEdge(dx, dz) ? Math.min(3, Math.max(1, Math.abs(dx) + Math.abs(dz) - 1)) : 0; }
    private static boolean fullSpeedGap(int dx, int dz) { int dist = Math.abs(dx) + Math.abs(dz), x = Math.abs(dx), z = Math.abs(dz); return dist == 3 || dist == 4 && (dx == 0 || dz == 0) || x == 2 && z == 2; }
    public static double takeOffLip(int dx, int dz) {
        int dist = Math.abs(dx) + Math.abs(dz); if (dist == 2 && (dx == 0 || dz == 0)) return 0.32;
        if (fullSpeedGap(dx, dz)) return dist == 4 && (dx == 0 || dz == 0) ? 0.42 : 0.35;
        return TerrainContext.edgeLip(gapSize(dx, dz) == 3 ? 0.45 : 0.35);
    }
    public static boolean edgeSprint(int dx, int dz) { return gapSize(dx, dz) >= 2; }
    public static boolean shouldTakeOff(Vec3 position, BlockPos previous, int dx, int dz) {
        if (position == null || previous == null || (dx == 0 && dz == 0)) return false;
        Vec3 center = previous.getBottomCenter(); double edgeScale = 0.5 / Math.max(Math.abs(dx), Math.abs(dz));
        double edgeX = dx * edgeScale, edgeZ = dz * edgeScale, rx = position.x - center.x, rz = position.z - center.z;
        double along = rx * edgeX + rz * edgeZ, edgeLengthSqr = edgeX * edgeX + edgeZ * edgeZ;
        double distanceSqr = (rx - edgeX) * (rx - edgeX) + (rz - edgeZ) * (rz - edgeZ);
        return along <= edgeLengthSqr + 1.0E-9 && distanceSqr <= LEDGE_TAKEOFF_DISTANCE * LEDGE_TAKEOFF_DISTANCE + 1.0E-9;
    }
    /** Ordinary rising steps stay on FollowModule's guarded step-up path. */
    public static boolean isStepUp(int dx, int dy, int dz) { return dy == 1 && !isGapEdge(dx, dz) && !TerrainAStarPathfinder.isRejectedGap(dx, dz); }
    public static boolean shouldSuppressGapInput(BlockPos current, BlockPos prev, int dx, int dy, int dz) { return isGapEdge(dx, dz) && dy >= 0 && !current.equals(prev) && !isStepUp(dx, dy, dz); }
    public static Vec3 dampedLandingVelocity(Vec3 velocity) { double speed = velocity.horizontalDistance(); double scale = speed > 1.0E-6 ? TerrainContext.landingDamping(speed) / speed : 0.0; return new Vec3(velocity.x * scale, velocity.y, velocity.z * scale); }
    public boolean isActiveGapEdge(List<BlockPos> route, int index) {
        if (fallbackMode || route == null || index <= 0 || index >= route.size()) return false;
        BlockPos prev = route.get(index - 1), next = route.get(index); int dx = next.getX() - prev.getX(), dy = next.getY() - prev.getY(), dz = next.getZ() - prev.getZ();
        return dy >= 0 && isGapEdge(dx, dz) && !isStepUp(dx, dy, dz);
    }
    public static float gapThrottle(int dx, int dz, boolean takeOff) { int dist = Math.abs(dx) + Math.abs(dz); if (dist == 2) return takeOff ? 0.85F : (dx == 0 || dz == 0) ? 0.75F : 0.65F; return 1.0F; }
    public static double landingDistance(int dx, int dz) { int dist = Math.abs(dx) + Math.abs(dz); return dist == 2 || fullSpeedGap(dx, dz) ? LANDING_DISTANCE : 0.75; }
    /** Handles terrain gap edges; ordinary ascents retain the guarded follow path. */
    public boolean tickEdge(CompanionPlayer self, List<BlockPos> route, int index) { return TerrainMoveControl.tickEdge(self, route, index, fallbackMode); }
}
