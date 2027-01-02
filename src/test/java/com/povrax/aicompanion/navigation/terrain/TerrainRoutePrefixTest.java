package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.core.BlockPos;
import org.junit.Test;

import java.util.List;
import java.util.function.Predicate;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class TerrainRoutePrefixTest {
    private static final Predicate<BlockPos> PASS = pos -> true;

    @Test
    public void upwardStepAndGapRemainValidPrefixEdges() {
        BlockPos previous = new BlockPos(0, 63, 0);
        BlockPos step = previous.east().above();
        BlockPos gap = previous.east(3).above();
        assertTrue(TerrainRoutePrefix.isUpwardParkourStep(previous, step));
        assertTrue(TerrainRoutePrefix.validUpwardStep(previous, step, PASS, PASS));
        assertTrue(TerrainRoutePrefix.validUpwardStep(previous, gap, PASS, PASS));
        assertTrue(TerrainRoutePrefix.validRoute(List.of(step, gap), previous, PASS, PASS));
    }

    @Test
    public void upwardPrefixStillRequiresLandingSupportAndHeadroom() {
        BlockPos previous = new BlockPos(0, 63, 0);
        BlockPos step = previous.east().above();
        assertFalse(TerrainRoutePrefix.validUpwardStep(previous, step, PASS, pos -> false));
        assertFalse(TerrainRoutePrefix.validUpwardStep(previous, step,
                pos -> !pos.equals(step.above()), PASS));
    }
}
