package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TerrainSurfacePolicyTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void voxelShapeMaximumSupportsFractionalAndAboveBlockTops() {
        BlockPos pos = new BlockPos(4, 64, -2);
        VoxelShape stonecutter = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5625, 1.0);
        VoxelShape table = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);
        VoxelShape tall = Shapes.box(0.0, 0.0, 0.0, 1.0, 1.5, 1.0);
        assertEquals(64.5625, TerrainContext.surfaceY(pos, stonecutter), 0.0);
        assertEquals(64.75, TerrainContext.surfaceY(pos, table), 0.0);
        assertEquals(65.5, TerrainContext.surfaceY(pos, tall), 0.0);
    }

    @Test
    public void fullCubeFallbackDoesNotHideNamedPhysicalTops() {
        BlockPos pos = new BlockPos(0, 64, 0);
        assertSurface(Blocks.STONECUTTER, pos, 0.5625);
        assertSurface(Blocks.ENCHANTING_TABLE, pos, 0.75);
        assertSurface(Blocks.CAMPFIRE, pos, 0.4375);
        assertSurface(Blocks.SCULK_SENSOR, pos, 0.5);
        assertSurface(Blocks.CHEST, pos, 0.875);
        assertSurface(Blocks.END_PORTAL_FRAME, pos, 0.8125);
    }

    private static void assertSurface(net.minecraft.world.level.block.Block block, BlockPos pos, double height) {
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .solid(pos).state(pos, block.defaultBlockState());
        assertEquals(pos.getY() + height, TerrainContext.surfaceY(access, pos), 0.0);
        assertTrue(TerrainContext.canWalkOn(access, pos));
    }

    @Test
    public void emptyShapeAndSlabTypeRemainDistinct() {
        BlockPos pos = new BlockPos(0, 64, 0);
        TerrainContextTest.FakeAccess empty = new TerrainContextTest.FakeAccess()
                .state(pos, Blocks.STONECUTTER.defaultBlockState());
        assertFalse(TerrainContext.canWalkOn(empty, pos));
        TerrainContextTest.FakeAccess bottom = new TerrainContextTest.FakeAccess()
                .state(pos, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM));
        TerrainContextTest.FakeAccess top = new TerrainContextTest.FakeAccess().solid(pos)
                .state(pos, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        assertEquals(64.5, TerrainContext.surfaceY(bottom, pos), 0.0);
        assertEquals(65.0, TerrainContext.surfaceY(top, pos), 0.0);
    }

    @Test
    public void stepGapAndCostBoundariesAreExplicit() {
        assertTrue(TerrainMoveControl.isAutoStep(0.60));
        assertFalse(TerrainMoveControl.isAutoStep(0.6001));
        assertFalse(TerrainMoveControl.shouldJumpForRise(0.60, false));
        assertTrue(TerrainMoveControl.shouldJumpForRise(0.61, false));
        assertTrue(TerrainMoveControl.shouldJumpForRise(1.25, false));
        assertFalse(TerrainMoveControl.shouldJumpForRise(1.2501, false));
        assertTrue(TerrainMoveControl.shouldEarlyJump(1, 0, 0, 0.61, 0.8));
        assertTrue(TerrainMoveControl.shouldEarlyJump(1, 0, 0, 1.25, 0.8));
        assertFalse(TerrainMoveControl.shouldEarlyJump(1, 0, 0, 1.2501, 0.8));
        assertTrue(TerrainSurfacePolicy.isOpenSubBlockGap(0.62));
        assertFalse(TerrainSurfacePolicy.isOpenSubBlockGap(0.6199));
        assertEquals(0.75, TerrainSurfacePolicy.stepCost(Blocks.OAK_STAIRS.defaultBlockState(), 0.5, 10.0), 0.0);
        assertEquals(2.4, TerrainSurfacePolicy.stepCost(Blocks.STONE.defaultBlockState(), 1.0, 10.0), 0.0);
        assertTrue(Double.isInfinite(TerrainSurfacePolicy.stepCost(Blocks.STONE.defaultBlockState(), 1.2501, 10.0)));
    }
}
