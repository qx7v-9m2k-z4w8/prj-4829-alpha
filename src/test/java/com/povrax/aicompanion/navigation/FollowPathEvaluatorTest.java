package com.povrax.aicompanion.navigation;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;

public class FollowPathEvaluatorTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void openWoodenTrapdoorIsWalkableButIronOrClosedStaysExcluded() {
        BlockState wooden = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true);
        BlockState iron = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true);
        assertTrue(FollowPathEvaluator.isOpenWoodenTrapdoor(wooden));
        assertFalse(FollowPathEvaluator.isOpenWoodenTrapdoor(wooden.setValue(TrapDoorBlock.OPEN, false)));
        assertFalse(FollowPathEvaluator.isOpenWoodenTrapdoor(iron));
    }

    @Test
    public void swimmingTunnelUsesWalkableOnlyWithClearFeetAndBlockedHead() {
        assertTrue(FollowPathEvaluator.shouldUseSwimmingTunnelType(true, true, false));
        assertFalse(FollowPathEvaluator.shouldUseSwimmingTunnelType(false, true, false));
        assertFalse(FollowPathEvaluator.shouldUseSwimmingTunnelType(true, false, false));
        assertFalse(FollowPathEvaluator.shouldUseSwimmingTunnelType(true, true, true));
    }

    @Test
    public void dryTunnelHorizontalEdgeRequiresClearFeetBlockedHeadAndSupport() {
        BlockPos from = new BlockPos(0, 64, 0);
        BlockPos to = new BlockPos(1, 64, 0);
        assertTrue(FollowPathEvaluator.isDryTunnelHorizontalTransition(from, to,
                pos -> !pos.equals(to.above()), pos -> pos.equals(to.below())));
        assertFalse(FollowPathEvaluator.isDryTunnelHorizontalTransition(from, to,
                pos -> true, pos -> pos.equals(to.below())));
        assertFalse(FollowPathEvaluator.isDryTunnelHorizontalTransition(from, to,
                pos -> !pos.equals(to.above()), pos -> false));
        assertFalse(FollowPathEvaluator.isDryTunnelHorizontalTransition(from, to,
                pos -> pos.equals(to.above()), pos -> pos.equals(to.below())));
        assertFalse(FollowPathEvaluator.isDryTunnelHorizontalTransition(from, new BlockPos(1, 65, 1),
                pos -> !pos.equals(to.above()), pos -> pos.equals(to.below())));
    }

    @Test
    public void swimBoxClearanceChecksEveryOverlappedBlock() {
        AABB inside = new AABB(0.2, 64.2, 0.2, 0.8, 64.8, 0.8);
        AABB crossing = new AABB(0.2, 64.2, 0.2, 1.1, 64.8, 0.8);
        assertTrue(FollowPathEvaluator.hasClearBox(inside, pos -> pos.equals(new BlockPos(1, 64, 0))));
        assertFalse(FollowPathEvaluator.hasClearBox(crossing, pos -> pos.equals(new BlockPos(1, 64, 0))));
        assertFalse(FollowPathEvaluator.hasClearBox(inside, pos -> pos.equals(new BlockPos(0, 64, 0))));
    }

    @Test
    public void floatModeClassifiesClearWaterAsWaterPathType() {
        assertEquals(PathType.WATER, FollowPathEvaluator.waterPathType(true, true, true, PathType.BLOCKED));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.waterPathType(false, true, true, PathType.BLOCKED));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.waterPathType(true, false, true, PathType.BLOCKED));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.waterPathType(true, true, false, PathType.BLOCKED));
    }

    @Test
    public void closedTrapdoorsRequireFallbackClearanceAndExcludeIron() {
        BlockState wooden = Blocks.OAK_TRAPDOOR.defaultBlockState();
        BlockState iron = Blocks.IRON_TRAPDOOR.defaultBlockState();
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(wooden, false));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(iron, false));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(iron, true));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(wooden, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(wooden, true, false));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(wooden, true, true));
    }

    @Test
    public void closedWoodenBottomTrapdoorUsesDoorAwareRoute() {
        BlockState bottom = Blocks.OAK_TRAPDOOR.defaultBlockState();
        assertEquals(Half.BOTTOM, bottom.getValue(TrapDoorBlock.HALF));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(bottom, true, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(bottom, false, true));
        BlockState top = bottom.setValue(TrapDoorBlock.HALF, Half.TOP);
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(top, true, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(top, true, false));
    }

    @Test
    public void closedWoodenDoorsUseWalkableDoorOnlyInDoorAwarePass() {
        BlockState wooden = Blocks.OAK_DOOR.defaultBlockState();
        BlockState iron = Blocks.IRON_DOOR.defaultBlockState();
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(wooden, false));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(wooden, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(iron, true));
    }

    @Test
    public void openIronDoorsAreWalkableAndObstructedTrapdoorsRemainBlocked() {
        BlockState ironDoor = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.OPEN, true);
        BlockState ironTrapdoor = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true);
        BlockState woodenTrapdoor = Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true);
        assertEquals(PathType.WALKABLE, FollowPathEvaluator.closedBlockType(ironDoor, true));
        assertEquals(PathType.WALKABLE, FollowPathEvaluator.closedBlockType(ironTrapdoor, true));
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(woodenTrapdoor, true, false));
        assertNull(FollowPathEvaluator.closedBlockType(woodenTrapdoor, true, true));
    }

    @Test
    public void closedFenceGatesUseTheSameHandOpenableFallback() {
        BlockState gate = Blocks.OAK_FENCE_GATE.defaultBlockState();
        assertEquals(PathType.BLOCKED, FollowPathEvaluator.closedBlockType(gate, false));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(gate, true));
        assertEquals(PathType.WALKABLE_DOOR, FollowPathEvaluator.closedBlockType(gate, true, false));
        assertNull(FollowPathEvaluator.closedBlockType(gate.setValue(FenceGateBlock.OPEN, true), true));
    }
}
