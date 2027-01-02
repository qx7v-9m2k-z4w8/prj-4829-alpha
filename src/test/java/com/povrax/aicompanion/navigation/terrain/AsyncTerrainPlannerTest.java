package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class AsyncTerrainPlannerTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Before
    public void resetBudgets() {
        AsyncTerrainPlanner.resetGlobalBudgets();
    }

    @Test
    public void globalSnapshotBudgetAllowsEightClaimsPerTick() {
        assertEquals(8, AsyncTerrainPlanner.SNAPSHOT_SLOTS);
        for (int i = 0; i < AsyncTerrainPlanner.SNAPSHOT_SLOTS; i++) assertTrue(AsyncTerrainPlanner.claimSnapshot(100));
        assertFalse(AsyncTerrainPlanner.claimSnapshot(100));
        assertFalse(AsyncTerrainPlanner.claimSnapshot(99));
        assertTrue(AsyncTerrainPlanner.claimSnapshot(101));
        assertTrue(AsyncTerrainPlanner.claimFallback(100));
        assertFalse(AsyncTerrainPlanner.claimFallback(100));
        assertTrue(AsyncTerrainPlanner.claimFallback(101));
    }

    @Test
    public void snapshotBudgetResetStartsANewEpoch() {
        for (int i = 0; i < AsyncTerrainPlanner.SNAPSHOT_SLOTS; i++) assertTrue(AsyncTerrainPlanner.claimSnapshot(100));
        assertFalse(AsyncTerrainPlanner.claimSnapshot(100));
        AsyncTerrainPlanner.resetSnapshotBudget();
        assertTrue(AsyncTerrainPlanner.claimSnapshot(100));
    }

    @Test
    public void completedRouteIsReturnedFromWorkerThread() throws Exception {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.east().east();
        TerrainVoxelSnapshot snapshot = TerrainVoxelSnapshot.capture(flat(start), start, 100);
        UUID owner = UUID.randomUUID();
        long request = AsyncTerrainPlanner.submit(owner, snapshot, start, goal, false,
                TerrainAStarPathfinder.MAX_VISITED_NODES);
        assertTrue(request != Long.MIN_VALUE);
        AsyncTerrainPlanner.Result result = await(owner, request);
        assertEquals(request, result.requestId());
        assertEquals(goal, result.goal());
        assertFalse(result.failed());
        assertFalse(result.route().isEmpty());
        assertTrue(result.astarNanos() >= 0L);
        assertTrue(result.worker().startsWith("terrain-planner-"));
        try {
            result.route().add(start);
            fail("route must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
        AsyncTerrainPlanner.cancel(owner);
    }

    @Test
    public void emptySearchResultIsDistinctFromNoCompletedResult() throws Exception {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.offset(0, 0, 5);
        TerrainVoxelSnapshot snapshot = TerrainVoxelSnapshot.capture(flat(start), start, 101);
        UUID owner = UUID.randomUUID();
        long request = AsyncTerrainPlanner.submit(owner, snapshot, start, goal, false, 100);
        assertTrue(request != Long.MIN_VALUE);
        AsyncTerrainPlanner.Result result = await(owner, request);
        assertTrue(result.route().isEmpty());
        assertFalse(result.failed());
        assertTrue(result.astarNanos() >= 0L);
        AsyncTerrainPlanner.cancel(owner);
    }

    @Test
    public void cancelRemovesThePendingSlot() {
        BlockPos start = new BlockPos(0, 64, 0);
        TerrainVoxelSnapshot snapshot = TerrainVoxelSnapshot.capture(flat(start), start, 102);
        UUID owner = UUID.randomUUID();
        long request = AsyncTerrainPlanner.submit(owner, snapshot, start, start.east(), false, 100);
        assertTrue(request != Long.MIN_VALUE);
        AsyncTerrainPlanner.cancel(owner);
        assertNull(AsyncTerrainPlanner.poll(owner));
    }

    private static AsyncTerrainPlanner.Result await(UUID owner, long request) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            AsyncTerrainPlanner.Result result = AsyncTerrainPlanner.poll(owner);
            if (result != null && result.requestId() == request) return result;
            Thread.sleep(5);
        }
        fail("timed out waiting for terrain worker");
        return null;
    }

    private static TerrainContextTest.FakeAccess flat(BlockPos start) {
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess();
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++) {
            access.solid(new BlockPos(start.getX() + x, start.getY() - 1, start.getZ() + z));
        }
        return access;
    }
}
