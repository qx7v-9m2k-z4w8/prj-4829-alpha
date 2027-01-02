package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Route-level regressions for cost selection and corner-safe diagonal movement. */
public class TerrainRoutingTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void stairRouteRemainsReachableWithFinalEdgeCosts() {
        BlockPos start = new BlockPos(0, 64, 0), first = start.east().above(), goal = first.east();
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .solid(start.below(), first.below(), goal.below())
                .state(first.below(), Blocks.OAK_STAIRS.defaultBlockState());
        List<BlockPos> route = TerrainAStarPathfinder.findPath(access, start, goal);
        assertFalse(route.isEmpty());
        assertEquals(start, route.get(0));
        assertEquals(goal, route.get(route.size() - 1));
        assertTrue(route.contains(first));
    }

    @Test
    public void eitherSolidOrthogonalShoulderRejectsDiagonal() {
        BlockPos current = new BlockPos(0, 64, 0), next = current.offset(1, 0, 1);
        for (BlockPos shoulder : new BlockPos[]{current.east(), current.south()}) {
            TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                    .solid(current.below(), next.below()).solid(shoulder);
            assertFalse(TerrainContext.canDiagonalStep(access, current, next));
            assertFalse(TerrainContext.canStep(access, current, next));
        }
        TerrainContextTest.FakeAccess open = new TerrainContextTest.FakeAccess()
                .solid(current.below(), next.below());
        assertTrue(TerrainContext.canDiagonalStep(open, current, next));
    }

    @Test
    public void openSubBlockGapDoesNotRelaxTheTopStepLimit() {
        assertTrue(TerrainSurfacePolicy.isOpenSubBlockGap(0.62));
        assertTrue(TerrainSurfacePolicy.isJumpableRise(1.25, false));
        assertFalse(TerrainSurfacePolicy.isJumpableRise(1.2501, false));
        assertTrue(Double.isInfinite(TerrainSurfacePolicy.stepCost(Blocks.STONE.defaultBlockState(), 1.5, 1.0)));
    }
}
