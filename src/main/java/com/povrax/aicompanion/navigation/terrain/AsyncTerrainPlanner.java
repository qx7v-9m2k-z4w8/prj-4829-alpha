package com.povrax.aicompanion.navigation.terrain;

import com.povrax.aicompanion.navigation.DebugLogger;
import net.minecraft.core.BlockPos;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/** Shared bounded worker pool; all world access happens before submission. */
public final class AsyncTerrainPlanner {
    private static final int WORKERS = 2, QUEUE_CAPACITY = 64;
    static final int SNAPSHOT_SLOTS = 8;
    private static final ThreadPoolExecutor EXECUTOR = createExecutor();
    private static final ConcurrentMap<UUID, Slot> SLOTS = new ConcurrentHashMap<>();
    private static long globalSnapshotTick = Long.MIN_VALUE, globalFallbackTick = Long.MIN_VALUE;
    private static int globalSnapshotClaims;

    private AsyncTerrainPlanner() {
    }

    private static ThreadPoolExecutor createExecutor() {
        AtomicInteger ids = new AtomicInteger();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "terrain-planner-" + ids.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        return new ThreadPoolExecutor(WORKERS, WORKERS, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(QUEUE_CAPACITY), factory, new ThreadPoolExecutor.AbortPolicy());
    }

    /** Returns a request id, or Long.MIN_VALUE when the bounded queue rejected the task. */
    public static long submit(UUID owner, TerrainVoxelSnapshot snapshot, BlockPos start, BlockPos goal,
                              boolean sprint, int expansionBudget) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(goal, "goal");
        Slot slot = SLOTS.computeIfAbsent(owner, ignored -> new Slot());
        long request = slot.generation.incrementAndGet();
        BlockPos origin = start.immutable(), target = goal.immutable();
        try {
            EXECUTOR.execute(() -> run(slot, request, snapshot, origin, target, sprint, expansionBudget));
            return request;
        } catch (RejectedExecutionException rejected) {
            return Long.MIN_VALUE;
        }
    }

    private static void run(Slot slot, long request, TerrainVoxelSnapshot snapshot, BlockPos start,
                            BlockPos goal, boolean sprint, int expansionBudget) {
        boolean failed = false;
        List<BlockPos> route = List.of();
        long astarStarted = System.nanoTime(), astarNanos = 0L;
        try {
            route = TerrainAStarPathfinder.findPath(snapshot.access(), start, goal, sprint, expansionBudget);
        } catch (RuntimeException failure) {
            failed = true;
        } finally {
            astarNanos = System.nanoTime() - astarStarted;
        }
        Result result = new Result(request, goal, route, failed, Thread.currentThread().getName(), astarNanos);
        slot.latest.updateAndGet(previous -> previous == null || previous.requestId() <= request ? result : previous);
    }

    /** Consumes the latest completed result without waiting for the worker. */
    public static Result poll(UUID owner) {
        if (owner == null) return null;
        Slot slot = SLOTS.get(owner);
        Result result = slot == null ? null : slot.latest.getAndSet(null);
        if (result != null) DebugLogger.astarElapsed(result.astarNanos());
        return result;
    }

    public static void cancel(UUID owner) {
        if (owner != null) SLOTS.remove(owner);
    }

    /** Global server-tick budgets; snapshot claims are capped at eight per tick. */
    public static synchronized boolean claimSnapshot(long tick) {
        if (tick < globalSnapshotTick) return false;
        if (tick != globalSnapshotTick) { globalSnapshotTick = tick; globalSnapshotClaims = 0; }
        if (globalSnapshotClaims >= SNAPSHOT_SLOTS) return false;
        globalSnapshotClaims++;
        return true;
    }

    public static synchronized boolean claimFallback(long tick) {
        if (tick <= globalFallbackTick) return false;
        globalFallbackTick = tick;
        return true;
    }

    static synchronized void resetSnapshotBudget() { globalSnapshotTick = Long.MIN_VALUE; globalSnapshotClaims = 0; }
    static synchronized void resetGlobalBudgets() {
        resetSnapshotBudget(); globalFallbackTick = Long.MIN_VALUE;
    }

    private static final class Slot {
        private final AtomicLong generation = new AtomicLong();
        private final AtomicReference<Result> latest = new AtomicReference<>();
    }

    public record Result(long requestId, BlockPos goal, List<BlockPos> route, boolean failed, String worker,
                         long astarNanos) {
        /** Retains the original result constructor for callers that do not need worker timing. */
        public Result(long requestId, BlockPos goal, List<BlockPos> route, boolean failed, String worker) {
            this(requestId, goal, route, failed, worker, 0L);
        }

        public Result {
            goal = goal.immutable();
            route = TerrainAStarPathfinder.immutableRoute(route);
        }
    }
}
