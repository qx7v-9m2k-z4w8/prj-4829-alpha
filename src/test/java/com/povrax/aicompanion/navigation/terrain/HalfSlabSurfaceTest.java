package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.shapes.Shapes;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HalfSlabSurfaceTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void surfaceHeightComesFromTheCollisionShapeMaximum() {
        BlockPos pos = new BlockPos(4, 64, -2);
        VoxelShape bottom = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.5, 1.0);
        VoxelShape top = Shapes.box(0.0, 0.5, 0.0, 1.0, 1.0, 1.0);
        VoxelShape full = Shapes.box(0.0, 0.0, 0.0, 1.0, 1.0, 1.0);
        VoxelShape stairLike = Shapes.box(0.0, 0.0, 0.0, 1.0, 0.75, 1.0);
        assertEquals(64.5, TerrainContext.surfaceY(pos, bottom), 0.0);
        assertEquals(65.0, TerrainContext.surfaceY(pos, top), 0.0);
        assertEquals(65.0, TerrainContext.surfaceY(pos, full), 0.0);
        assertEquals(64.75, TerrainContext.surfaceY(pos, stairLike), 0.0);
        assertEquals(64.0, TerrainContext.surfaceY(pos, Shapes.empty()), 0.0);
    }

    @Test
    public void bottomSlabAndStairNodesRemainWalkable() {
        BlockPos slab = new BlockPos(0, 64, 0), stair = slab.east(), top = slab.south();
        TerrainContextTest.FakeAccess access = new TerrainContextTest.FakeAccess()
                .state(slab, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM))
                .state(stair, Blocks.OAK_STAIRS.defaultBlockState())
                .solid(top)
                .state(top, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
        assertTrue(TerrainContext.canWalkOn(access, slab));
        assertTrue(TerrainContext.canWalkOn(access, stair));
        assertTrue(TerrainContext.canWalkOn(access, top));
        assertTrue(TerrainContext.canStand(access, slab));
        assertTrue(TerrainContext.canStand(access, top.above()));
        assertEquals(64.5, TerrainContext.surfaceYAt(access, slab), 0.0);
        assertEquals(65.0, TerrainContext.surfaceYAt(access, top.above()), 0.0);
    }
}
