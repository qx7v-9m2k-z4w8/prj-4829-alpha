package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/** Verifies that an async candidate is a replacement buffer, never an eraser. */
public class TerrainRouteBridgeRetentionTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void validCandidateReplacesOnlyTheRetentionBuffer() {
        List<BlockPos> current = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0));
        List<BlockPos> candidate = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0),
                new BlockPos(2, 64, 0));
        assertSame(candidate, TerrainRouteBridge.retainRoute(current, candidate, true));
        assertSame(current, TerrainRouteBridge.retainRoute(current, candidate, false));
        assertSame(current, TerrainRouteBridge.retainRoute(current, null, true));
        assertSame(current, TerrainRouteBridge.retainRoute(current, List.of(), true));
    }

    @Test
    public void invalidOrEmptyCandidateCannotEraseAValidRoute() {
        List<BlockPos> current = List.of(new BlockPos(0, 64, 0), new BlockPos(1, 64, 0));
        assertSame(current, TerrainRouteBridge.retainRoute(current, List.of(), false));
        assertTrue(TerrainRouteBridge.retainRoute(List.of(), List.of(), false).isEmpty());
        assertFalse(TerrainRouteBridge.shouldUseQueuedStep(current, true));
        assertTrue(TerrainRouteBridge.shouldUseQueuedStep(List.of(), true));
        assertTrue(TerrainRouteBridge.shouldUseQueuedStep(null, true));
        assertFalse(TerrainRouteBridge.shouldUseQueuedStep(null, false));
        assertFalse(TerrainRouteBridge.shouldUseQueuedStep(current, false));
    }
}
