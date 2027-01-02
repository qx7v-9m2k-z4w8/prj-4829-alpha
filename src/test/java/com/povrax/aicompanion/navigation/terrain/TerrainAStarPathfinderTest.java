package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class TerrainAStarPathfinderTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void findsRouteAndReturnsImmutableSnapshot() {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.offset(3, 0, 0);
        TerrainContextTest.FakeAccess access = flatWorld(-1, 4, -1, 1, 64);
        TerrainAStarPathfinder pathfinder = new TerrainAStarPathfinder(access);
        List<BlockPos> route = pathfinder.findPath(start, goal);
        assertFalse(route.isEmpty());
        assertEquals(start, route.get(0));
        assertEquals(goal, route.get(route.size() - 1));
        try {
            route.add(BlockPos.ZERO);
            fail("route must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    @Test
    public void fallbackReturnsBestPartialRouteBeyondHorizon() {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.offset(20, 0, 0);
        TerrainContextTest.FakeAccess access = flatWorld(-1, 17, -1, 1, 64);
        List<BlockPos> route = TerrainAStarPathfinder.findPath(access, start, goal);
        assertFalse(route.isEmpty());
        assertEquals(start, route.get(0));
        BlockPos last = route.get(route.size() - 1);
        assertNotEquals(goal, last);
        assertTrue(last.getX() > 0 && last.getX() <= TerrainAStarPathfinder.HORIZON_RADIUS);
    }

    @Test
    public void expansionBudgetCapsSearchAndDefaultRemainsBounded() {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.offset(2, 0, 0);
        TerrainContextTest.FakeAccess access = flatWorld(-1, 4, -1, 1, 64);
        assertTrue(TerrainAStarPathfinder.findPath(access, start, goal, false, 0).isEmpty());
        assertTrue(TerrainAStarPathfinder.findPath(access, start, goal, false, -1).isEmpty());
        assertTrue(TerrainAStarPathfinder.findPath(access, start, goal, false, 1).isEmpty());
        assertFalse(TerrainAStarPathfinder.findPath(access, start, goal, false).isEmpty());
        assertFalse(TerrainAStarPathfinder.findPath(access, start, goal, false,
                TerrainAStarPathfinder.MAX_VISITED_NODES).isEmpty());
    }

    @Test
    public void horizonConstantsAndBestSoFarAreBounded() {
        assertEquals(6000, TerrainAStarPathfinder.MAX_VISITED_NODES);
        assertEquals(16, TerrainAStarPathfinder.HORIZON_RADIUS);
        assertEquals(32, TerrainAStarPathfinder.VERTICAL_RADIUS);
        BlockPos start = new BlockPos(0, 64, 0);
        assertTrue(TerrainAStarPathfinder.withinHorizon(start, start.offset(16, 32, 16)));
        assertFalse(TerrainAStarPathfinder.withinHorizon(start, start.offset(17, 0, 0)));
        assertFalse(TerrainAStarPathfinder.withinHorizon(start, start.offset(0, 33, 0)));
        List<BlockPos> nodes = List.of(start, start.east(), start.east().east());
        assertEquals(start.east().east(),
                TerrainAStarPathfinder.bestSoFar(nodes, start.offset(3, 0, 0)));
    }

    @Test
    public void routeSnapshotCopiesMutablePositions() {
        assertTrue(TerrainAStarPathfinder.immutableRoute(null).isEmpty());
        assertTrue(TerrainAStarPathfinder.immutableRoute(List.of()).isEmpty());
        BlockPos.MutableBlockPos mutable = new BlockPos(1, 2, 3).mutable();
        List<BlockPos> source = new ArrayList<>();
        source.add(mutable);
        List<BlockPos> route = TerrainAStarPathfinder.immutableRoute(source);
        mutable.set(9, 9, 9);
        source.clear();
        assertEquals(new BlockPos(1, 2, 3), route.get(0));
        assertNotSame(mutable, route.get(0));
        try {
            route.add(BlockPos.ZERO);
            fail("route snapshot must be immutable");
        } catch (UnsupportedOperationException expected) {
            // Expected.
        }
    }

    @Test
    public void ascendingLongGapEdgesAreRejectedWithoutBlockingFlatGaps() {
        BlockPos start = new BlockPos(0, 64, 0), rising = start.offset(3, 1, 0);
        assertTrue(TerrainAStarPathfinder.isAscendingGap(start, rising));
        assertFalse(TerrainAStarPathfinder.isAscendingGap(start, start.offset(2, 1, 0)));
        assertFalse(TerrainAStarPathfinder.isAscendingGap(start, start.offset(3, 0, 0)));
        TerrainContextTest.FakeAccess risingAccess = new TerrainContextTest.FakeAccess().solid(start.below(), rising.below());
        assertTrue(TerrainAStarPathfinder.findPath(risingAccess, start, rising).isEmpty());
        BlockPos flat = start.offset(3, 0, 0);
        TerrainContextTest.FakeAccess flatAccess = new TerrainContextTest.FakeAccess().solid(start.below(), flat.below());
        List<BlockPos> route = TerrainAStarPathfinder.findPath(flatAccess, start, flat);
        assertFalse(route.isEmpty());
        assertEquals(flat, route.get(route.size() - 1));
    }

    @Test
    public void searchSlotsArePerCompanionAndInitialSpawnIsExempt() {
        for (int id = 0; id < 4; id++) {
            int slots = 0;
            for (long tick = 100; tick < 104; tick++) if (TerrainAStarPathfinder.isSearchSlot(tick, id)) slots++;
            assertEquals(1, slots);
        }
        assertTrue(TerrainAStarPathfinder.isSearchSlot(100, 0));
        assertFalse(TerrainAStarPathfinder.isSearchSlot(100, 1));
        assertTrue(TerrainAStarPathfinder.isSearchSlot(101, 3));
        assertTrue(TerrainAStarPathfinder.shouldSearch(101, 0, true));
        assertFalse(TerrainAStarPathfinder.shouldSearch(101, 0, false));
        assertTrue(TerrainAStarPathfinder.shouldSearch(100, 0, false));
    }

    @Test
    public void unreachableRoutesAndSixtyTickBackoffHaveExplicitBoundaries() {
        BlockPos node = new BlockPos(0, 64, 0);
        assertTrue(TerrainAStarPathfinder.isUnusableRoute(null));
        assertTrue(TerrainAStarPathfinder.isUnusableRoute(List.of()));
        assertTrue(TerrainAStarPathfinder.isUnusableRoute(List.of(node)));
        assertFalse(TerrainAStarPathfinder.isUnusableRoute(List.of(node, node.east())));
        long failure = 1000;
        assertTrue(TerrainAStarPathfinder.isBackoffActive(failure, failure));
        assertTrue(TerrainAStarPathfinder.isBackoffActive(failure + 59, failure));
        assertFalse(TerrainAStarPathfinder.isBackoffActive(failure + 60, failure));
        assertFalse(TerrainAStarPathfinder.isBackoffActive(failure - 1, failure));
        assertFalse(TerrainAStarPathfinder.isBackoffActive(failure, Long.MIN_VALUE));
        assertEquals(60, TerrainAStarPathfinder.UNREACHABLE_BACKOFF_TICKS);
    }

    @Test
    public void diagonalGapFilterRejectsOnlyManhattanDistanceAboveThree() {
        assertTrue(TerrainAStarPathfinder.isRejectedGap(2, 2));
        assertTrue(TerrainAStarPathfinder.isRejectedGap(3, 1));
        assertTrue(TerrainAStarPathfinder.isRejectedGap(-2, 2));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(2, 0));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(3, 0));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(4, 0));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(2, 1));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(1, 1));
        BlockPos start = new BlockPos(0, 64, 0);
        assertTrue(TerrainAStarPathfinder.isRejectedGap(start, start.offset(2, 0, 2)));
        assertFalse(TerrainAStarPathfinder.isRejectedGap(start, start.offset(2, 0, 1)));
    }

    @Test
    public void stairFlightTurnsOntoHighWoodAndKeepsGlassCornersClosed() {
        BlockPos start = new BlockPos(0, 64, 0), first = start.east().above(), goal = first.above().north();
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .solid(start.below(), first.below(), goal.below())
                .state(first.below(), Blocks.OAK_STAIRS.defaultBlockState())
                .state(goal.below(), Blocks.OAK_PLANKS.defaultBlockState());
        List<BlockPos> route = TerrainAStarPathfinder.findPath(access, start, goal);
        assertFalse(route.isEmpty());
        assertTrue(route.contains(first));
        assertEquals(goal, route.get(route.size() - 1));
        BlockPos diagonal = start.offset(1, 0, 1);
        TerrainContextTest.FakeAccess glass = flatWorld(-1, 2, -1, 2, 64).state(start.east(), Blocks.GLASS.defaultBlockState());
        List<BlockPos> detour = TerrainAStarPathfinder.findPath(glass, start, diagonal);
        assertFalse(detour.isEmpty());
        for (int i = 1; i < detour.size(); i++) if (detour.get(i - 1).equals(start)) assertFalse(detour.get(i).equals(diagonal));
    }

    @Test
    public void multiFlightStairsUseFeetNodesAcrossPlatformsInBothDirections() {
        BlockPos start = new BlockPos(0, 64, 0), first = start.east().above(), second = first.east().above();
        BlockPos platform = second.east(), platformEnd = platform.east(), third = platformEnd.east().above(), goal = third.east().above();
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .solid(start.below(), platform.below(), platformEnd.below());
        for (BlockPos stair : List.of(first.below(), second.below(), third.below(), goal.below())) {
            access.solid(stair).state(stair, Blocks.OAK_STAIRS.defaultBlockState());
        }
        List<BlockPos> ascending = TerrainAStarPathfinder.findPath(access, start, goal);
        assertEquals(List.of(start, first, second, platform, platformEnd, third, goal), ascending);
        for (int i = 1; i < ascending.size() - 1; i++) assertFalse(TerrainContext.isStairSupport(access, ascending.get(i)));
        List<BlockPos> descending = TerrainAStarPathfinder.findPath(access, goal, start);
        assertEquals(List.of(goal, third, platformEnd, platform, second, first, start), descending);
        for (int i = 1; i < descending.size() - 1; i++) assertFalse(TerrainContext.isStairSupport(access, descending.get(i)));
    }

    @Test
    public void walledGlassRoomRequiresLongDoorwayDetour() {
        BlockPos start = new BlockPos(-45, 63, 53), goal = new BlockPos(-45, 63, 69);
        TerrainContextTest.FakeAccess access = glassRoom();
        List<BlockPos> route = TerrainAStarPathfinder.findPath(access, start, goal);
        assertTrue(route.size() > 15);
        assertTrue(route.size() >= 21);
        assertEquals(start, route.get(0));
        assertEquals(goal, route.get(route.size() - 1));
        assertTrue(route.contains(new BlockPos(-57, 63, 61)));
        for (int i = 0; i < route.size(); i++) {
            assertTrue(TerrainContext.canStand(access, route.get(i)));
            assertFalse(access.stateAt(route.get(i)).equals(Blocks.GLASS.defaultBlockState()));
            if (i > 0) assertTrue(TerrainContext.canStep(access, route.get(i - 1), route.get(i)));
        }
    }

    private static TerrainContextTest.FakeAccess glassRoom() {
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess();
        List<BlockPos> supports = new ArrayList<>();
        for (int x = -58; x <= -37; x++) for (int z = 53; z <= 60; z++) supports.add(new BlockPos(x, 62, z));
        for (int x = -57; x <= -38; x++) for (int z = 62; z <= 76; z++) supports.add(new BlockPos(x, 62, z));
        supports.add(new BlockPos(-57, 62, 61));
        access.solid(supports.toArray(new BlockPos[0]));
        List<BlockPos> walls = new ArrayList<>();
        for (int x = -58; x <= -37; x++) if (x != -57) walls.add(new BlockPos(x, 63, 61));
        for (int z = 61; z <= 77; z++) { walls.add(new BlockPos(-58, 63, z)); walls.add(new BlockPos(-37, 63, z)); }
        for (int x = -58; x <= -37; x++) walls.add(new BlockPos(x, 63, 77));
        for (BlockPos wall : walls) access.solid(wall, wall.above())
                .state(wall, Blocks.GLASS.defaultBlockState()).state(wall.above(), Blocks.GLASS.defaultBlockState());
        return access;
    }

    private static TerrainContextTest.FakeAccess flatWorld(int minX, int maxX, int minZ, int maxZ,
                                                            int feetY) {
        List<BlockPos> supports = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) for (int z = minZ; z <= maxZ; z++) {
            supports.add(new BlockPos(x, feetY - 1, z));
        }
        return new TerrainContextTest.FakeAccess().solid(supports.toArray(new BlockPos[0]));
    }
}
