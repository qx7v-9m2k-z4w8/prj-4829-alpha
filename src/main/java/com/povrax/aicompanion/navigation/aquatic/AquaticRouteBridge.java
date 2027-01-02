package com.povrax.aicompanion.navigation.aquatic;
import com.povrax.aicompanion.core.CompanionBlackboard; import com.povrax.aicompanion.core.CompanionDebugEvents; import com.povrax.aicompanion.core.CompanionPlayer; import com.povrax.aicompanion.core.CompanionSystemLog; import com.povrax.aicompanion.navigation.DebugLogger; import com.povrax.aicompanion.navigation.FollowProximityController; import com.povrax.aicompanion.navigation.FollowRouteSafety; import com.povrax.aicompanion.navigation.VanillaPathfinder; import com.povrax.aicompanion.navigation.aquatic.AquaticHazardAndAir.EmergencyIntent; import com.povrax.aicompanion.navigation.aquatic.AquaticHazardAndAir.Kind; import net.minecraft.core.BlockPos; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.Pose; import net.minecraft.world.phys.Vec3; import java.util.ArrayList; import java.util.HashSet; import java.util.LinkedHashMap; import java.util.List; import java.util.Set; import java.util.UUID; import java.util.function.BooleanSupplier; import java.util.function.Predicate;
/** Single aquatic entry point for goals, bounded routes and emergency-first motion. */
public final class AquaticRouteBridge {
    public static final int REFRESH_INTERVAL_TICKS = 15, FAILED_ROUTE_REFRESH_TICKS = 10, ACTIVE_ROUTE_REFRESH_TICKS = 12, SEARCH_SLOTS = 4;
    public static final double TARGET_MOVE_THRESHOLD = 2.5;
    private static final double PROGRESS_DISTANCE_SQR = 0.04;
    private static final LinkedHashMap<UUID, Long> SEARCH_OWNERS = new LinkedHashMap<>(); private static final Set<UUID> SEARCH_CLAIMED = new HashSet<>(); private static int searchCursor, searchClaims; private static long searchTick = Long.MIN_VALUE;
    private final AquaticContext context;
    private final AquaticHazardAndAir hazardAndAir;
    private final AquaticMotionController motion;
    private final FollowProximityController proximity = new FollowProximityController();
    private List<BlockPos> route = List.of(); private UUID searchOwner; private boolean searchQueued;
    private int nodeIndex;
    private BlockPos lastGoal, lastRouteGoal;
    private Vec3 lastTargetPosition, progressAnchor;
    private long lastRefreshTick = Long.MIN_VALUE, lastProgressTick = Long.MIN_VALUE;
    public AquaticRouteBridge() { this(null); }
    public AquaticRouteBridge(AquaticContext context) {
        this.context = context; this.hazardAndAir = new AquaticHazardAndAir(context); this.motion = new AquaticMotionController(context);
    }
    public boolean tick(CompanionBlackboard board, CompanionPlayer self, LivingEntity target, Vec3 targetPos) { long aquaticStarted = System.nanoTime(); try {
        AquaticContext aquaticContext = context(self); boolean lifeVestReleased = hazardAndAir.isLifeVestActive();
        EmergencyIntent emergency = hazardAndAir.tick(self, target, targetPos);
        if (emergency == null) motion.prepareShoreExit(self, target);
        boolean bobCandidate = AquaticMotionController.shouldSurfaceBob(self, target, aquaticContext.access());
        boolean verticalMismatch = targetPos != null && FollowRouteSafety.verticalMismatch(self.getY(), targetPos.y);
        if (verticalMismatch) { proximity.reset(); bobCandidate = false; }
        Mode mode = mode(emergency, motion.isShoreExitActive(), isAquatic(self), target != null);
        if (mode == Mode.NONE && bobCandidate) mode = Mode.NORMAL;
        CompanionDebugEvents.transition("aquatic-mode", mode.name(), "emergency=" + emergency + " shore=" + motion.isShoreExitActive());
        CompanionSystemLog.aquaticHeartbeat(self, "AQUATIC_ROUTE", "mode=" + mode);
        boolean surfaceTarget = AquaticMotionController.isSurfaceTarget(target, aquaticContext.access());
        if (mode == Mode.NONE) {
            if (lifeVestReleased) AquaticPoseAndTravel.clearInputs(self);
            if (searchOwner != null) unregisterSearchOwner(searchOwner); searchOwner = null; proximity.reset(); resetRoute(); syncAir(board); publish(self, targetPos != null ? targetPos : self.position()); return false;
        }
        boolean surfaceBob = mode == Mode.NORMAL && bobCandidate;
        boolean verticalColumn = targetPos != null && AquaticMotionController.isVerticalColumn(targetPos.subtract(self.position()));
        boolean dryTarget = target != null && AquaticContext.isTargetOnDryLand(self.serverLevel(), target);
        if (!verticalMismatch && shouldUseProximityHold(mode == Mode.NORMAL && !verticalColumn, surfaceBob, targetPos != null,
                isAquatic(self), dryTarget, () -> proximity.shouldHold(self, targetPos, board.followDistance))) {
            boolean targetUnderwater = target != null && isUnderwaterTarget(target.isInWater(), surfaceTarget,
                    AquaticContext.isTargetUnderwater(self.serverLevel(), target));
            boolean underwaterHold = AquaticMotionController.isUnderwaterMotion(targetUnderwater, self.isUnderWater(),
                    target != null && AquaticContext.isTargetOnDryLand(self.serverLevel(), target));
            AquaticPoseAndTravel.hold(self, target, underwaterHold); proximity.faceTarget(self, targetPos); sync(board, self, target); publish(self, targetPos); return true;
        }
        boolean routePlayer = mode == Mode.NORMAL || emergency != null && emergency.kind() == Kind.LIFE_VEST;
        Vec3 movementTarget = routePlayer ? updateRoute(self, target, aquaticContext) : targetPos;
        boolean handled = motion.tick(self, target, targetPos, board.followDistance, emergency, movementTarget);
        sync(board, self, target); if (!handled) resetRoute(); publish(self, targetPos != null ? targetPos : self.position()); return handled;
    } finally { DebugLogger.aquatic(aquaticStarted); }
    }
    public void reset(CompanionPlayer self) {
        resetRoute(); if (searchOwner != null) unregisterSearchOwner(searchOwner); searchOwner = null; hazardAndAir.reset(); motion.reset(); proximity.reset(); CompanionBlackboard board = self.getBlackboard();
        board.aiShoreExitActive = false; board.aiControlledAscent = false; board.aiMagmaLock = false; board.aiAscentDirection = Vec3.ZERO; board.aiAscentTarget = null;
        AquaticPoseAndTravel.resetSurfacePose(self); AquaticPoseAndTravel.resetSwimming(self, context(self).access().clearAt(self.blockPosition().above())); syncAir(board);
    }
    public void resetRoute() {
        route = List.of(); nodeIndex = 0; lastGoal = null; lastRouteGoal = null; lastTargetPosition = null; progressAnchor = null; lastRefreshTick = Long.MIN_VALUE; lastProgressTick = Long.MIN_VALUE; searchQueued = false;
    }
    private AquaticContext context(CompanionPlayer self) { return context != null ? context : new AquaticContext(self); }
    private Vec3 updateRoute(CompanionPlayer self, LivingEntity target, AquaticContext context) {
        if (target == null) { searchQueued = false; return self.position(); } UUID id = self.getUUID(); if (!id.equals(searchOwner)) { if (searchOwner != null) unregisterSearchOwner(searchOwner); searchOwner = id; } registerSearchOwner(id); if (!context.access().isLoaded(self.blockPosition()) || !context.access().isLoaded(target.blockPosition())) { searchQueued = false; return self.position(); }
        boolean surfaceTarget = AquaticMotionController.isSurfaceTarget(target, context.access()); BlockPos requestedGoal = resolveGoal(self, target, context.access(), surfaceTarget); if (requestedGoal == null) { if (searchOwner != null) unregisterSearchOwner(searchOwner); searchOwner = null; resetRoute(); return self.position(); } long tick = self.serverLevel().getServer().getTickCount(); boolean failed = isFailedRoute(route, lastRouteGoal), goalChanged = !requestedGoal.equals(lastGoal); if (goalChanged) searchQueued = false;
        boolean refresh = failed ? shouldRefreshFailedRoute(lastTargetPosition, target.position(), lastRefreshTick, tick)
                : goalChanged || shouldRefresh(lastTargetPosition, target.position(), lastRefreshTick, tick) || shouldRefreshStalled(progressAnchor, self.position(), lastProgressTick, tick);
        boolean activeCooldown = !goalChanged && shouldDeferActiveRouteRefresh(route, nodeIndex, failed, lastRefreshTick, tick); if (activeCooldown) refresh = false; if (refresh) recalculate(self, target, context, requestedGoal, tick, surfaceTarget);
        advance(self, context.access()); BlockPos currentStart = start(self, context.access(), surfaceTarget);
        if (!refresh && !activeCooldown && shouldRecalculateExhaustedRoute(route, nodeIndex, currentStart, requestedGoal)
                && (!failed || shouldRefreshFailedRoute(lastTargetPosition, target.position(), lastRefreshTick, tick))) recalculate(self, target, context, requestedGoal, tick, surfaceTarget);
        if (shouldUseQueuedStep(route, nodeIndex, searchQueued)) { Vec3 queued = queuedStepTarget(self.position(), target.position(), context.access()); if (queued != null && !queued.equals(self.position())) return queued; }
        CompanionDebugEvents.transition("aquatic-route", requestedGoal + ":" + nodeIndex, "route=" + route.size() + " depth=" + AquaticEmergencyPolicy.depth(target, context.access()));
        if (route.isEmpty() || nodeIndex >= route.size()) return self.position();
        BlockPos next = route.get(nodeIndex);
        self.getBlackboard().aiAscentTarget = (context.access().waterAt(next) || AquaticAStarPathfinder.isSurfaceAirNode(context.access(), next))
                && next.getY() > self.blockPosition().getY() ? next : null;
        boolean targetUnderwater = target != null && (AquaticContext.isTargetUnderwater(self.serverLevel(), target) || isUnderwaterTarget(target.isInWater(), surfaceTarget, AquaticContext.isTargetUnderwater(self.serverLevel(), target)));
        boolean underwater = AquaticMotionController.isUnderwaterMotion(targetUnderwater, self.isUnderWater(),
                AquaticContext.isTargetOnDryLand(self.serverLevel(), target));
        if (underwater && !AquaticMotionController.shouldSurfaceBob(self, target, context.access()))
            return finalWaterNodeTarget(context.access(), next, self.position(), nodeIndex + 1 >= route.size() || !context.access().waterAt(route.get(nodeIndex + 1)));
        return context.access().waterAt(self.blockPosition()) ? nodeCenter(context.access(), next)
                : selectSteeringTarget(context.access(), route, nodeIndex, self.position(), nodeCenter(context.access(), next));
    }
    private void recalculate(CompanionPlayer self, LivingEntity target, AquaticContext context, BlockPos requestedGoal, long tick, boolean surfaceTarget) {
        if (!claimSearch(self.getUUID(), tick)) { searchQueued = true; return; } searchQueued = false; BlockPos start = start(self, context.access(), surfaceTarget);
        BlockPos goal = AquaticAStarPathfinder.projectFollowGoal(start, requestedGoal), routeGoal = AquaticAStarPathfinder.projectGoal(start, goal);
        long astarStarted = System.nanoTime();
        route = AquaticAStarPathfinder.immutableRoute(surfaceTarget ? AquaticAStarPathfinder.findSurfacePath(context.access(), start, goal)
                : AquaticAStarPathfinder.findPath(context.access(), start, goal));
        DebugLogger.astar(astarStarted);
        nodeIndex = route.size() > 1 && route.get(0).equals(start) ? 1 : 0;
        lastGoal = requestedGoal.immutable(); lastRouteGoal = routeGoal; lastTargetPosition = target.position(); lastRefreshTick = tick;
        progressAnchor = self.position(); lastProgressTick = tick;
    }
    static synchronized void registerSearchOwner(UUID id) { if (id != null && !SEARCH_OWNERS.containsKey(id)) SEARCH_OWNERS.put(id, Long.MIN_VALUE); }
    private static synchronized void unregisterSearchOwner(UUID id) { if (id == null) return; int index = new ArrayList<>(SEARCH_OWNERS.keySet()).indexOf(id); if (index < 0) return; SEARCH_OWNERS.remove(id); SEARCH_CLAIMED.remove(id); if (index < searchCursor) searchCursor--; searchCursor = SEARCH_OWNERS.isEmpty() ? 0 : Math.floorMod(searchCursor, SEARCH_OWNERS.size()); }
    static synchronized void resetSearchScheduler() { SEARCH_OWNERS.clear(); SEARCH_CLAIMED.clear(); searchCursor = 0; searchClaims = 0; searchTick = Long.MIN_VALUE; }
    private static void beginSearchTick(long tick) { if (tick == searchTick) return; int size = SEARCH_OWNERS.size(); if (searchTick == Long.MIN_VALUE || tick < searchTick) searchCursor = 0; else if (size > 0) { long elapsed = tick - searchTick; searchCursor = (int) ((searchCursor + SEARCH_SLOTS * (elapsed % size)) % size); } searchTick = tick; searchClaims = 0; SEARCH_CLAIMED.clear(); }
    static synchronized boolean claimSearch(UUID id, long tick) { if (id == null) return false; registerSearchOwner(id); beginSearchTick(tick); int size = SEARCH_OWNERS.size(); if (size == 0 || searchClaims >= SEARCH_SLOTS || SEARCH_CLAIMED.contains(id)) return false; searchCursor = Math.floorMod(searchCursor, size); List<UUID> ids = new ArrayList<>(SEARCH_OWNERS.keySet()); for (int offset = 0; offset < SEARCH_SLOTS && offset < size; offset++) if (id.equals(ids.get((searchCursor + offset) % size))) { SEARCH_OWNERS.put(id, tick); SEARCH_CLAIMED.add(id); searchClaims++; return true; } return false; }
    static boolean shouldDeferActiveRouteRefresh(List<BlockPos> route, int nodeIndex, boolean failed, long lastRefreshTick, long tick) { return !failed && route != null && route.size() >= 2 && nodeIndex >= 0 && nodeIndex < route.size() && lastRefreshTick != Long.MIN_VALUE && tick >= lastRefreshTick && tick - lastRefreshTick < ACTIVE_ROUTE_REFRESH_TICKS; }
    static boolean shouldUseQueuedStep(List<BlockPos> route, int nodeIndex, boolean queued) { return queued && (route == null || route.size() < 2 || nodeIndex < 0 || nodeIndex >= route.size()); }
    static Vec3 queuedStepTarget(Vec3 from, Vec3 target, AquaticContext.Access access) { if (from == null || target == null || access == null || !Double.isFinite(from.lengthSqr()) || !Double.isFinite(target.lengthSqr())) return from; Vec3 delta = target.subtract(from); double distance = delta.length(); if (!Double.isFinite(distance) || distance <= 1.0E-6) return from; BlockPos current = BlockPos.containing(from), goal = BlockPos.containing(target); if (!access.isLoaded(current) || !access.isLoaded(goal)) return from; Vec3 destination = from.add(delta.scale(Math.min(1.0, distance) / distance)); BlockPos node = BlockPos.containing(destination); boolean water = access.waterAt(current) && access.waterAt(goal); if (!access.isLoaded(node) || !AquaticAStarPathfinder.isNode(access, node) && !AquaticAStarPathfinder.isSurfaceAirNode(access, node)) return from; return (water ? AquaticAStarPathfinder.clearLine(access, from, destination) : AquaticAStarPathfinder.directLine(access, from, destination)) ? destination : from; }
    private static BlockPos start(CompanionPlayer self, AquaticContext.Access access, boolean surfaceTarget) {
        BlockPos feet = self.blockPosition(), eye = BlockPos.containing(self.getX(), self.getEyeY(), self.getZ());
        for (BlockPos candidate : new BlockPos[]{feet, eye, feet.below(), feet.above()})
            if (AquaticAStarPathfinder.isNode(access, candidate) || surfaceTarget && AquaticAStarPathfinder.isSurfaceAirNode(access, candidate)) return candidate;
        return feet;
    }
    private static BlockPos resolveGoal(CompanionPlayer self, LivingEntity target, AquaticContext.Access access, boolean surfaceTarget) {
        BlockPos pos = target.blockPosition();
        if (!surfaceTarget && (target.isInWater() || AquaticContext.isTargetUnderwater(self.serverLevel(), target))) return pos;
        if (AquaticContext.isTargetInWater(self.serverLevel(), target)) {
            BlockPos start = access.waterAt(pos) ? pos : pos.below(), surface = topWater(start, access::waterAt, self.serverLevel().getMaxBuildHeight());
            return surfaceGoal(surface, surfaceTarget,
                    surface != null && AquaticContext.isOpenWaterSurface(access, surface),
                    surface != null && AquaticAStarPathfinder.isSurfaceAirNode(access, surface.above()));
        }
        return VanillaPathfinder.resolveGroundGoal(self.serverLevel(), target);
    }
    static BlockPos surfaceGoal(BlockPos surface, boolean targetSurface, boolean openSurface, boolean airClear) {
        return surface != null && targetSurface && openSurface && airClear ? surface.above() : surface;
    }
    public static BlockPos resolveGoal(BlockPos target, boolean underwater, boolean inWater, boolean grounded,
                                       BlockPos surface, Predicate<BlockPos> solidGround) {
        if (underwater) return target; if (inWater) return surface; if (grounded) return target; return groundGoal(target, solidGround);
    }
    private static BlockPos groundGoal(BlockPos target, Predicate<BlockPos> solidGround) {
        for (int distance = 0; distance <= 32; distance++) { BlockPos candidate = target.below(distance); if (solidGround.test(candidate)) return candidate.above(); }
        return target;
    }
    private void advance(CompanionPlayer self, AquaticContext.Access access) {
        if (route.size() <= 1) return;
        while (nodeIndex < route.size()) {
            BlockPos current = route.get(nodeIndex); boolean water = access.waterAt(current), air = AquaticAStarPathfinder.isSurfaceAirNode(access, current), full3D = water || air;
            Vec3 center = nodeCenter(access, current), lineCenter = nodeLineCenter(access, current), toCurrent = center.subtract(self.position());
            BlockPos next = nodeIndex + 1 < route.size() ? route.get(nodeIndex + 1) : null;
            Vec3 toNext = next == null ? Vec3.ZERO : nodeCenter(access, next).subtract(self.position());
            boolean nextLineClear = next == null || AquaticAStarPathfinder.directLine(access, lineCenter, nodeLineCenter(access, next));
            if (shouldHoldForCenteredApproach(self.position(), center, full3D, next, nextLineClear)) return;
            if (!shouldAdvance(toCurrent, toNext, full3D, full3D ? 0.35 : 1.10)) return;
            nodeIndex++;
        }
    }
    static boolean isLowOpening(AquaticContext.Access access, BlockPos pos) {
        return access.waterAt(pos) && !access.clearAt(pos.above());
    }
    private static Vec3 lowOpeningCenter(BlockPos pos) { return pos.getBottomCenter().add(0.0, 0.06, 0.0); }
    private static Vec3 nodeCenter(AquaticContext.Access access, BlockPos pos) {
        if (isLowOpening(access, pos)) return lowOpeningCenter(pos);
        return access.waterAt(pos) && !AquaticEmergencyPolicy.isMagmaStand(access, pos) ? pos.getCenter() : pos.getBottomCenter();
    }
    private static Vec3 nodeLineCenter(AquaticContext.Access access, BlockPos pos) {
        if (isLowOpening(access, pos)) return lowOpeningCenter(pos);
        return access.waterAt(pos) ? pos.getCenter() : pos.getBottomCenter();
    }
    static Vec3 underwaterNodeCenter(AquaticContext.Access access, BlockPos next) { return nodeCenter(access, next); }
    static Vec3 finalWaterNodeTarget(AquaticContext.Access access, BlockPos next, Vec3 from, boolean finalWaterNode) {
        Vec3 center = underwaterNodeCenter(access, next);
        if (!finalWaterNode || !access.waterAt(next) || from == null) return center;
        return next.getCenter().subtract(from).horizontalDistanceSqr() <= 0.45 * 0.45
                ? new Vec3(from.x, center.y, from.z) : center;
    }
    static Vec3 selectSteeringTarget(AquaticContext.Access access, List<BlockPos> route, int nodeIndex, Vec3 from, Vec3 fallback) {
        if (route == null || route.isEmpty() || nodeIndex < 0 || nodeIndex >= route.size()) return fallback;
        BlockPos selected = route.get(nodeIndex); if (!access.waterAt(selected)) return nodeCenter(access, selected);
        Vec3 previous = nodeIndex > 0 ? nodeCenter(access, route.get(nodeIndex - 1)) : nodeCenter(access, selected), current = nodeCenter(access, selected);
        for (int i = nodeIndex + 1; i <= Math.min(route.size() - 1, nodeIndex + 2); i++) {
            BlockPos candidate = route.get(i); Vec3 center = nodeCenter(access, candidate);
            if (!access.waterAt(candidate) || tightTurn(previous, current, center)) break;
            if (AquaticAStarPathfinder.directLine(access, from, nodeLineCenter(access, candidate))) selected = candidate;
            previous = current; current = center;
        }
        return nodeCenter(access, selected);
    }
    private static boolean tightTurn(Vec3 previous, Vec3 current, Vec3 next) {
        Vec3 incoming = current.subtract(previous), outgoing = next.subtract(current);
        return incoming.horizontalDistanceSqr() > 1.0E-6 && outgoing.horizontalDistanceSqr() > 1.0E-6 && incoming.normalize().dot(outgoing.normalize()) <= 0.0;
    }
    private void publish(CompanionPlayer self, Vec3 target) {
        Vec3 eye = self.getEyePosition(); CompanionDebugEvents.emitFrame(new CompanionDebugEvents.Frame(self.getUUID(), self.getName().getString(),
                self.position(), self.getBoundingBox(), target, remainingRoute(route, nodeIndex), eye, eye.add(self.getLookAngle().scale(8.0))));
    }
    private void sync(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) {
        boolean surfaceBob = self.hasPose(Pose.STANDING)
                && AquaticMotionController.shouldSurfaceBob(self, target, context(self).access());
        board.aiShoreExitActive = shoreLatchForBoard(motion.isEmergencyActive(), motion.isShoreExitActive()); board.aiSwimming = surfaceBob ? false : self.hasPose(Pose.SWIMMING);
        board.aiStandingUnderwater = surfaceBob || board.aiShoreExitActive || self.isInWater() && !board.aiSwimming; syncAir(board);
    }
    private void syncAir(CompanionBlackboard board) {
        board.airSurfacing = hazardAndAir.isAirSurfacing() || hazardAndAir.isMagmaRefill(); board.waterBreathingSurfacing = hazardAndAir.isWaterBreathingSurfacing();
    }
    public static boolean isAquatic(CompanionPlayer self) { return AquaticContext.isAquatic(self); }
    public static boolean isUnderwaterTarget(boolean targetInWater, boolean surfaceTarget, boolean shoreUnderwater) { return targetInWater ? !surfaceTarget : shoreUnderwater; }
    public static boolean shoreLatchForBoard(boolean emergencyActive, boolean shoreActive) { return !emergencyActive && shoreActive; }
    public static boolean shouldUseProximityHold(boolean normalMode, boolean surfaceBob, boolean hasTarget, BooleanSupplier hold) { return shouldUseProximityHold(normalMode, surfaceBob, hasTarget, false, false, hold); }
    public static boolean shouldUseProximityHold(boolean normalMode, boolean surfaceBob, boolean hasTarget, boolean aquatic, boolean targetOnDryLand, BooleanSupplier hold) {
        return normalMode && !surfaceBob && hasTarget && !(aquatic && targetOnDryLand) && hold.getAsBoolean();
    }
    public enum Mode { NONE, EMERGENCY, SHORE, NORMAL }
    public static Mode mode(EmergencyIntent emergency, boolean shoreActive, boolean aquatic, boolean hasTarget) {
        if (emergency != null) return Mode.EMERGENCY; if (shoreActive) return Mode.SHORE; return aquatic && hasTarget ? Mode.NORMAL : Mode.NONE;
    }
    public static boolean shouldRefresh(Vec3 previous, Vec3 current, long previousTick, long tick) {
        return previous == null || tick - previousTick >= REFRESH_INTERVAL_TICKS || previous.distanceToSqr(current) > TARGET_MOVE_THRESHOLD * TARGET_MOVE_THRESHOLD;
    }
    public static boolean shouldRefreshFailedRoute(Vec3 previous, Vec3 current, long previousTick, long tick) {
        return previous == null || tick - previousTick >= FAILED_ROUTE_REFRESH_TICKS || previous.distanceToSqr(current) > TARGET_MOVE_THRESHOLD * TARGET_MOVE_THRESHOLD;
    }
    public static boolean isFailedRoute(List<BlockPos> route, BlockPos goal) {
        return route == null || route.isEmpty() || route.size() == 1 || goal == null || !route.get(route.size() - 1).equals(goal);
    }
    public static boolean shouldRefreshStalled(Vec3 anchor, Vec3 current, long lastProgressTick, long tick) {
        return anchor != null && current.distanceToSqr(anchor) < PROGRESS_DISTANCE_SQR && tick - lastProgressTick >= REFRESH_INTERVAL_TICKS;
    }
    public static boolean shouldRecalculateExhaustedRoute(List<BlockPos> route, int nodeIndex, BlockPos start, BlockPos goal) {
        if (route == null || route.isEmpty() || start.equals(goal)) return false;
        return nodeIndex >= route.size() || route.size() == 1 && route.get(0).equals(start);
    }
    public static boolean shouldAdvance(Vec3 toCurrent, Vec3 toNext, boolean underwater, double approach) {
        double distance = underwater ? toCurrent.length() : toCurrent.horizontalDistance(); return distance <= approach || toCurrent.dot(toNext) <= 0.25 && toCurrent.length() < 2.0;
    }
    public static boolean shouldHoldForCenteredApproach(Vec3 selfPos, Vec3 currentCenter, boolean underwater, BlockPos next, boolean nextLineClear) {
        return underwater && next != null && !nextLineClear && selfPos.distanceTo(currentCenter) > 0.28;
    }
    public static List<BlockPos> remainingRoute(List<BlockPos> route, int index) {
        if (route == null || route.isEmpty()) return List.of(); int start = Math.max(0, Math.min(index, route.size())); return List.copyOf(route.subList(start, route.size()));
    }
    public static BlockPos selectGoal(boolean underwater, boolean inWater, BlockPos target, BlockPos surface) {
        if (underwater) return target; return inWater ? surface : null;
    }
    public static BlockPos topWater(BlockPos start, Predicate<BlockPos> water, int maxY) {
        if (start == null || !water.test(start)) return null; BlockPos top = start; while (top.getY() + 1 < maxY && water.test(top.above())) top = top.above(); return top;
    }
}
