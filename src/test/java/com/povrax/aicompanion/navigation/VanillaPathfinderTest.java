package com.povrax.aicompanion.navigation;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class VanillaPathfinderTest {
    private static final Vec3 ORIGIN = new Vec3(0, 64, 0);

    @BeforeClass public static void bootstrapBlocks() { SharedConstants.tryDetectVersion(); Bootstrap.bootStrap(); }
    @Test public void fallbackStateRejectsIronDoorwaysButPreservesGlass() {
        BlockState ironDoor = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, false);
        assertEquals(Blocks.STONE.defaultBlockState(), VanillaPathfinder.fallbackState(ironDoor));
        assertEquals(Blocks.GLASS.defaultBlockState(), VanillaPathfinder.fallbackState(Blocks.GLASS.defaultBlockState()));
        assertEquals(Blocks.OAK_DOOR.defaultBlockState(), VanillaPathfinder.fallbackState(Blocks.OAK_DOOR.defaultBlockState()));
    }
    @Test public void fallbackValidationPreservesExteriorDetour() {
        BlockPos start = new BlockPos(0, 64, -2), goal = new BlockPos(0, 64, 2);
        List<BlockPos> detour = List.of(new BlockPos(1,64,-2), new BlockPos(1,64,0), new BlockPos(1,64,2), goal);
        assertTrue(start.distSqr(goal) < detour.get(0).distSqr(goal));
        assertTrue(VanillaPathfinder.validFallbackRoute(detour, start, pos -> true, pos -> true));
    }

    @Test
    public void refreshesForNewTargetMovedTargetOrFifteenTicks() {
        assertTrue(VanillaPathfinder.shouldRefresh(null, ORIGIN, 0, 0));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 114));
        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 115));
        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN.add(3, 0, 0), 100, 101));
    }

    @Test
    public void targetMovementMustExceedTwoPointFiveBlocks() {
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN.add(2.5, 0, 0), 100, 101));
        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN.add(2.5001, 0, 0), 100, 101));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN.add(2, 1, 1), 100, 101));
        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN.add(2, 1, 2), 100, 101));
    }

    @Test
    public void partialRouteNearLastNodeRefreshesBeforeTheInterval() {
        List<BlockPos> route = List.of(new BlockPos(0, 64, 0), new BlockPos(2, 64, 0));
        Vec3 lastNode = route.get(1).getBottomCenter();

        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, false, route, lastNode));
        assertTrue(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, false, route, lastNode.add(3.5, 0, 0)));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, false, route, lastNode.add(3.51, 0, 0)));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, true, route, lastNode));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, false, List.of(), lastNode));
        assertFalse(VanillaPathfinder.shouldRefresh(ORIGIN, ORIGIN, 100, 101, false, null, lastNode));
    }

    @Test
    public void localHorizonCapsRegionDistanceVerticalWindowAndNodeBudget() {
        assertEquals(16, VanillaPathfinder.LOCAL_HORIZONTAL_RADIUS);
        assertEquals(32, VanillaPathfinder.LOCAL_VERTICAL_RADIUS);
        assertEquals(2500, VanillaPathfinder.MAX_VISITED_NODES);
        assertEquals(16, VanillaPathfinder.regionRadius(32.0F));
        assertEquals(16, VanillaPathfinder.regionRadius(64.0F));
        BlockPos start = new BlockPos(0, 64, 0);
        assertEquals(18, VanillaPathfinder.regionRadius(start, start.offset(18, 0, 0)));
        assertEquals(16, VanillaPathfinder.regionRadius(start, start.offset(19, 0, 0)));
        assertEquals(16, VanillaPathfinder.regionRadius(start, start.offset(64, 0, 0)));
        assertEquals(48.0F, VanillaPathfinder.pathDistance(32.0F), 0.0F);
        assertEquals(48.0F, VanillaPathfinder.pathDistance(64.0F), 0.0F);
        assertEquals(3.5, VanillaPathfinder.PARTIAL_ROUTE_REFRESH_DISTANCE, 0.0);
    }

    @Test
    public void doorFallbackRunsOnlyWhenDoorAwareRouteIsEmpty() {
        assertTrue(VanillaPathfinder.shouldUseDoorFallback(List.of()));
        assertFalse(VanillaPathfinder.shouldUseDoorFallback(List.of(BlockPos.ZERO)));
    }

    @Test
    public void airborneGoalResolvesToFirstSolidGroundAbove() {
        BlockPos target = new BlockPos(4, 80, -2);
        BlockPos goal = VanillaPathfinder.resolveGroundGoal(target, true, pos -> pos.getY() == 72);
        assertEquals(new BlockPos(4, 73, -2), goal);
    }

    @Test
    public void groundGoalHonorsDepthAndLeavesGroundedOrMissingGoalsUnchanged() {
        BlockPos target = new BlockPos(0, 40, 0);
        assertEquals(target, VanillaPathfinder.resolveGroundGoal(target, false, pos -> true));
        assertEquals(target, VanillaPathfinder.resolveGroundGoal(target, true, pos -> false));
        BlockPos immediate = target.below(3);
        assertEquals(immediate.above(), VanillaPathfinder.resolveGroundGoal(target, true,
                pos -> pos.equals(immediate)));
        BlockPos fallback = target.below(4);
        assertEquals(fallback.above(), VanillaPathfinder.resolveGroundGoal(target, true,
                pos -> pos.equals(fallback)));
        BlockPos deepest = VanillaPathfinder.resolveGroundGoal(target, true, pos -> pos.getY() == 8);
        assertEquals(new BlockPos(0, 9, 0), deepest);
        assertEquals(target, VanillaPathfinder.resolveGroundGoal(target, true, pos -> pos.getY() == 7));
    }

    @Test
    public void airborneGoalChecksBoundingBoxCornerSupportBeforeLowerCenter() {
        BlockPos target = new BlockPos(4, 80, -2);
        AABB box = new AABB(3.8, 79.0, -2.2, 4.2, 81.0, -1.8);
        List<BlockPos> columns = VanillaPathfinder.groundColumns(target, box);
        BlockPos corner = new BlockPos(3, 80, -3);
        assertTrue(columns.contains(target));
        assertTrue(columns.contains(corner));
        BlockPos cornerSupport = corner.below(5);
        BlockPos goal = VanillaPathfinder.resolveGroundGoal(target, columns, true,
                pos -> pos.equals(cornerSupport) || pos.equals(target.below(20)));
        assertEquals(cornerSupport.above(), goal);
        assertEquals(target, VanillaPathfinder.resolveGroundGoal(target, columns, false, pos -> true));
    }

    @Test
    public void routeSnapshotCopiesMutablePositionsAndCannotBeChanged() {
        BlockPos.MutableBlockPos mutable = new BlockPos(1, 2, 3).mutable();
        List<BlockPos> source = new ArrayList<>();
        source.add(mutable);

        List<BlockPos> route = VanillaPathfinder.immutableRoute(source);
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
    public void emptyRouteIsSharedImmutableEmptyList() {
        assertTrue(VanillaPathfinder.immutableRoute(null).isEmpty());
        assertTrue(VanillaPathfinder.immutableRoute(List.of()).isEmpty());
    }

    @Test
    public void fallbackValidationRejectsWallCrossingsAndKeepsDoorwayDetours() {
        BlockPos start = new BlockPos(0, 64, 0), wall = start.east(), behind = wall.east();
        BlockPos doorway = start.north(), detour = doorway.east(), detour2 = detour.east();
        Function<BlockPos, Boolean> passable = pos -> !pos.equals(wall), supported = pos -> true;
        assertFalse(VanillaPathfinder.validFallbackRoute(List.of(behind), start, passable, supported));
        assertFalse(VanillaPathfinder.validFallbackRoute(List.of(wall, behind), start, passable, supported));
        assertTrue(VanillaPathfinder.validFallbackRoute(List.of(doorway, detour, detour2, behind), start, passable, supported));
    }

    @Test
    public void partialRoutesHaveFortyEightNodeBoundaryWithoutTruncatingCompleteRoutes() {
        BlockPos start = new BlockPos(0, 64, 0);
        for (int size : new int[]{47, 48, 49}) {
            List<BlockPos> nodes = new ArrayList<>();
            for (int i = 0; i < size; i++) nodes.add(start.offset(i, 0, 0));
            List<BlockPos> partial = VanillaPathfinder.emittedRoute(nodes, false);
            assertEquals(Math.min(size, 48), partial.size());
            assertEquals(nodes.get(partial.size() - 1), partial.get(partial.size() - 1));
            assertEquals(size, VanillaPathfinder.emittedRoute(nodes, true).size());
        }
        assertEquals(48, VanillaPathfinder.MAX_PARTIAL_ROUTE_NODES);
    }

    @Test
    public void incompleteDoorwayDetourKeepsLongUturnPrefix() {
        BlockPos start = new BlockPos(0, 64, 0), goal = start.offset(0, 0, -8), wall = start.north();
        List<BlockPos> nodes = new ArrayList<>();
        BlockPos cursor = start;
        nodes.add(cursor);
        for (int i = 0; i < 6; i++) { cursor = cursor.east(); nodes.add(cursor); }
        for (int i = 0; i < 6; i++) { cursor = cursor.north(); nodes.add(cursor); }
        for (int i = 0; i < 6; i++) { cursor = cursor.west(); nodes.add(cursor); }
        for (int i = 0; i < 12; i++) { cursor = cursor.east(); nodes.add(cursor); }
        List<BlockPos> emitted = VanillaPathfinder.emittedRoute(nodes, false);
        assertTrue(nodes.size() > 20);
        assertTrue(nodes.contains(start.offset(0, 0, -6)));
        assertTrue(start.distSqr(goal) < start.east().distSqr(goal));
        assertEquals(nodes, emitted);
        assertEquals(cursor, emitted.get(emitted.size() - 1));
        Function<BlockPos, Boolean> passable = pos -> !pos.equals(wall), supported = pos -> true;
        assertTrue(VanillaPathfinder.validFallbackRoute(nodes, start, passable, supported));
    }

    @Test
    public void swimModeZeroesWaterMalusAndLandKeepsItsFallback() {
        assertEquals(0.0F, VanillaPathfinder.waterMalus(true, 8.0F), 0.0F);
        assertEquals(0.0F, VanillaPathfinder.waterMalus(true, 3.0F), 0.0F);
        assertEquals(8.0F, VanillaPathfinder.waterMalus(false, 8.0F), 0.0F);
    }
}
