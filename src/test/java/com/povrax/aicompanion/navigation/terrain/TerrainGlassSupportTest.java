package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TerrainGlassSupportTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void everyGlassVariantIsWalkableFullTopSupport() {
        BlockPos support = new BlockPos(0, 63, 0);
        for (BlockState state : List.of(Blocks.GLASS.defaultBlockState(),
                Blocks.WHITE_STAINED_GLASS.defaultBlockState(), Blocks.TINTED_GLASS.defaultBlockState())) {
            TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                    .solid(support).state(support, state);
            assertTrue(TerrainContext.canWalkOn(access, support));
            assertFalse(TerrainRouteBridge.hasForbiddenBarrier(access, List.of(support.above())));
        }
    }

    @Test
    public void glassUsesCollisionTopRatherThanOcclusionFlags() {
        BlockPos support = new BlockPos(0, 63, 0);
        for (BlockState state : List.of(Blocks.GLASS.defaultBlockState(),
                Blocks.WHITE_STAINED_GLASS.defaultBlockState(), Blocks.TINTED_GLASS.defaultBlockState())) {
            TerrainContext.Access access = new TerrainContext.Access() {
                @Override public boolean isLoaded(BlockPos pos) { return true; }
                @Override public BlockState stateAt(BlockPos pos) {
                    return pos.equals(support) ? state : Blocks.AIR.defaultBlockState();
                }
                @Override public boolean clearAt(BlockPos pos) { return true; }
                @Override public double supportHeight(BlockPos pos) { return pos.equals(support) ? 1.0 : 0.0; }
                @Override public boolean noCollision(AABB box) { return true; }
            };
            assertTrue(TerrainContext.canWalkOn(access, support));
        }
    }

    @Test
    public void glassLandingPreservesUpwardStepAndGapRoutes() {
        BlockPos previous = new BlockPos(0, 63, 0);
        BlockPos step = previous.east().above();
        BlockPos gap = previous.east(3).above();
        for (BlockPos landing : List.of(step, gap)) {
            TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                    .solid(landing.below()).state(landing.below(), Blocks.GLASS.defaultBlockState());
            assertTrue(TerrainRouteBridge.validFallbackRoute(access, List.of(landing), previous));
            assertTrue(TerrainRoutePrefix.validUpwardStep(previous, landing,
                    pos -> true, pos -> pos.equals(landing.below())));
        }
    }

    @Test
    public void ironBarsRemainBarriers() {
        BlockPos support = new BlockPos(0, 63, 0);
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .solid(support).state(support, Blocks.IRON_BARS.defaultBlockState());
        assertTrue(TerrainRouteBridge.hasForbiddenBarrier(access, List.of(support.above())));
    }
}
