package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class DoorwayRegressionTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void woodenDoorsAndTrapdoorsRemainHandOpenableRouteNodes() {
        BlockState door = Blocks.OAK_DOOR.defaultBlockState();
        BlockState trapdoor = Blocks.OAK_TRAPDOOR.defaultBlockState();
        assertTrue(TerrainContext.isTraversableDoorway(door));
        assertTrue(TerrainContext.isTraversableDoorway(trapdoor));
        assertTrue(FollowDoorController.isOpenable(door));
        assertTrue(FollowDoorController.isOpenable(trapdoor));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(door, true));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(trapdoor, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(door, false));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(trapdoor, false));
    }

    @Test
    public void ironDoorsAndTrapdoorsAreBlockedClosedAndWalkableOpen() {
        for (BlockState state : new BlockState[]{Blocks.IRON_DOOR.defaultBlockState(), Blocks.IRON_TRAPDOOR.defaultBlockState()}) {
            assertFalse(TerrainContext.isTraversableDoorway(state));
            assertFalse(FollowDoorController.isOpenable(state));
            assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(state, true));
            BlockState open = state.setValue(state.getBlock() instanceof DoorBlock ? DoorBlock.OPEN : TrapDoorBlock.OPEN, true);
            assertTrue(TerrainContext.isTraversableDoorway(open));
            assertFalse(FollowDoorController.isOpenable(open));
            assertEquals(PathType.WALKABLE, FollowPathEvaluator.closedBlockType(open, true));
        }
    }
}
