package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.navigation.terrain.TerrainContext;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CombatMovementPlannerTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void sectorSelectionAvoidsThreatsAndBreaksFullSurround() {
        double[] threat = new double[8];
        int[] openness = new int[8];
        Arrays.fill(openness, 0);
        openness[2] = 3;
        threat[0] = 10;
        assertEquals(2, CombatMovementPlanner.selectSector(threat, openness));
        Arrays.fill(openness, 0);
        Arrays.fill(threat, 5);
        threat[3] = 1;
        assertEquals(3, CombatMovementPlanner.selectSector(threat, openness));
    }

    @Test
    public void radialAnglesAndLowHealthBoundaryAreStable() {
        assertEquals(0, CombatMovementPlanner.sector(new Vec3(1, 0, 0)));
        assertEquals(2, CombatMovementPlanner.sector(new Vec3(0, 0, 1)));
        assertEquals(4, CombatMovementPlanner.sector(new Vec3(-1, 0, 0)));
        assertEquals(6, CombatMovementPlanner.sector(new Vec3(0, 0, -1)));
        assertTrue(CombatMovementPlanner.lowHealth(7.0F));
        assertFalse(CombatMovementPlanner.lowHealth(7.01F));
        assertFalse(CombatMovementPlanner.lowHealth(0));
    }

    @Test
    public void complexCombatTargetsRequireThreeDimensionalRouting() {
        assertFalse(CombatMovementPlanner.needs3D(4.5, 0.0, false, false, true, false));
        assertTrue(CombatMovementPlanner.needs3D(4.51, 0.0, false, false, true, false));
        assertTrue(CombatMovementPlanner.needs3D(2.0, 1.0, false, false, true, false));
        assertTrue(CombatMovementPlanner.needs3D(2.0, 0.0, true, false, true, false));
        assertTrue(CombatMovementPlanner.needs3D(2.0, 0.0, false, false, true, true));
    }

    @Test
    public void threeDimensionalReachUsesPythagoreanDistance() {
        assertEquals(5.0, CombatMovementPlanner.distance3D(Vec3.ZERO, new Vec3(3.0, 4.0, 0.0)), 0.000001);
        assertEquals(13.0, CombatMovementPlanner.distance3D(Vec3.ZERO, new Vec3(3.0, 4.0, 12.0)), 0.000001);
        assertTrue(Double.isNaN(CombatMovementPlanner.distance3D(null, Vec3.ZERO)));
    }

    @Test
    public void cooldownKiteAndSprintJumpWindowsAreInclusive() {
        assertTrue(CombatMovementPlanner.shouldKite(2.4, false));
        assertFalse(CombatMovementPlanner.shouldKite(2.41, false));
        assertFalse(CombatMovementPlanner.shouldKite(2.4, true));
        assertTrue(CombatMovementPlanner.shouldSprintJump(3.0, true));
        assertTrue(CombatMovementPlanner.shouldSprintJump(5.5, true));
        assertFalse(CombatMovementPlanner.shouldSprintJump(2.99, true));
        assertFalse(CombatMovementPlanner.shouldSprintJump(5.51, true));
        assertFalse(CombatMovementPlanner.shouldSprintJump(3.0, false));
    }

    @Test
    public void jumpingAirborneExcludesFallingAndGroundedTargets() {
        assertTrue(CombatMovementPlanner.jumpingAirborne(false, 0.1));
        assertTrue(CombatMovementPlanner.jumpingAirborne(false, 0.0));
        assertFalse(CombatMovementPlanner.jumpingAirborne(true, 0.1));
        assertFalse(CombatMovementPlanner.jumpingAirborne(false, -0.1));
        assertFalse(CombatMovementPlanner.jumpingAirborne(false, Double.NaN));
    }

    @Test
    public void rearWallChoosesAnOpenFortyFiveDegreeSide() {
        Vec3 self = new Vec3(0.5, 64.0, 0.5), forward = new Vec3(0, 0, 1);
        Vec3[] probes = CombatMovementPlanner.rearProbeDirections(forward);
        BlockPos center = BlockPos.containing(self.add(probes[0].scale(CombatMovementPlanner.REAR_PROBE_DISTANCE)));
        BlockPos left = BlockPos.containing(self.add(probes[1].scale(CombatMovementPlanner.REAR_PROBE_DISTANCE)));
        BlockPos right = BlockPos.containing(self.add(probes[2].scale(CombatMovementPlanner.REAR_PROBE_DISTANCE)));
        FakeAccess wall = new FakeAccess().solid(center).solid(left.below(), right.below());
        assertEquals(probes[1], CombatMovementPlanner.chooseRearEscape(wall, self, forward));
        FakeAccess open = new FakeAccess().solid(center.below(), left.below(), right.below());
        assertEquals(Vec3.ZERO, CombatMovementPlanner.chooseRearEscape(open, self, forward));
    }

    @Test
    public void terrainProbeRejectsPitsAndLowDeadEnds() {
        BlockPos pos = new BlockPos(0, 64, 0);
        BlockPos support = new BlockPos(0, 63, 0);
        BlockPos nowhere = new BlockPos(100, 100, 100);
        assertTrue(CombatMovementPlanner.safePosition(new FakeAccess(support, nowhere), pos));
        assertFalse(CombatMovementPlanner.safePosition(new FakeAccess(nowhere, nowhere), pos));
        assertFalse(CombatMovementPlanner.safePosition(new FakeAccess(support, new BlockPos(0, 66, 0)), pos));
    }

    @Test
    public void coverPeekChoosesANonzeroPerpendicularStrafe() {
        Vec3 forward = new Vec3(0.0, 0.0, 1.0);
        Vec3 left = CombatMovementPlanner.coverPeekDirection(forward, true, false);
        Vec3 right = CombatMovementPlanner.coverPeekDirection(forward, false, true);
        assertEquals(-1.0, left.x, 0.000001);
        assertEquals(0.0, left.z, 0.000001);
        assertEquals(1.0, right.x, 0.000001);
        assertEquals(Vec3.ZERO, CombatMovementPlanner.coverPeekDirection(forward, false, false));
        assertEquals(Vec3.ZERO, CombatMovementPlanner.coverPeekDirection(Vec3.ZERO, true, true));
    }

    @Test
    public void flankEscapeScoresEightProbeDirectionsAndRejectsClosedRoutes() {
        Vec3 self = new Vec3(0.5, 64.0, 0.5), threat = new Vec3(0.5, 64.0, 10.5);
        FakeAccess open = new FakeAccess();
        for (int sector = 0; sector < CombatMovementPlanner.SECTORS; sector++) {
            Vec3 direction = CombatMovementPlanner.direction(sector);
            for (double step = 1.0; step <= CombatMovementPlanner.ESCAPE_PROBE_DISTANCE; step++) {
                open.solid(BlockPos.containing(self.add(direction.scale(step))).below());
            }
        }
        Vec3 selected = CombatMovementPlanner.flankEscape(open, self, threat);
        assertTrue(selected.horizontalDistanceSqr() > 0.99);
        assertTrue(selected.z < 0.0);
        assertEquals(Vec3.ZERO, CombatMovementPlanner.flankEscape(new FakeAccess(), self, threat));
    }

    private static final class FakeAccess implements TerrainContext.Access {
        private final BlockPos support;
        private final BlockPos ceiling;
        private final java.util.Set<BlockPos> solidBlocks = new java.util.HashSet<>();

        private FakeAccess(BlockPos... positions) {
            this.support = positions.length > 0 ? positions[0] : null;
            this.ceiling = positions.length > 1 ? positions[1] : null;
            solidBlocks.addAll(java.util.Arrays.asList(positions));
        }

        private FakeAccess solid(BlockPos... positions) {
            solidBlocks.addAll(java.util.Arrays.asList(positions));
            return this;
        }

        @Override public boolean isLoaded(BlockPos pos) { return true; }
        @Override public BlockState stateAt(BlockPos pos) {
            return solidBlocks.contains(pos) || pos.equals(support) || pos.equals(ceiling) ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        @Override public boolean clearAt(BlockPos pos) { return stateAt(pos).isAir(); }
        @Override public double supportHeight(BlockPos pos) { return stateAt(pos).isAir() ? 0 : 1; }
        @Override public boolean noCollision(AABB box) { return true; }
    }
}
