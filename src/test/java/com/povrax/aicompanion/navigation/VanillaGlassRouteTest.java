package com.povrax.aicompanion.navigation;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

public class VanillaGlassRouteTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void glassStatesRemainNativeInFallbackRegion() {
        for (BlockState state : List.of(Blocks.GLASS.defaultBlockState(),
                Blocks.WHITE_STAINED_GLASS.defaultBlockState(), Blocks.TINTED_GLASS.defaultBlockState())) {
            assertEquals(state, VanillaPathfinder.fallbackState(state));
        }
    }

    @Test
    public void nonGlassTransparentWallsRemainSolid() {
        assertEquals(Blocks.STONE.defaultBlockState(),
                VanillaPathfinder.fallbackState(Blocks.IRON_BARS.defaultBlockState()));
        assertEquals(Blocks.STONE.defaultBlockState(),
                VanillaPathfinder.fallbackState(Blocks.GLASS_PANE.defaultBlockState()));
    }
}
