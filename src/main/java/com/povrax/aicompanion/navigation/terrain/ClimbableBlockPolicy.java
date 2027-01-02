package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

/** Shared climbable-block recognition for direct movement and terrain route search. */
public final class ClimbableBlockPolicy {
    private static final Set<Block> VANILLA_CLIMBABLE = Set.of(
            Blocks.LADDER, Blocks.SCAFFOLDING, Blocks.VINE,
            Blocks.CAVE_VINES, Blocks.CAVE_VINES_PLANT,
            Blocks.TWISTING_VINES, Blocks.TWISTING_VINES_PLANT,
            Blocks.WEEPING_VINES, Blocks.WEEPING_VINES_PLANT);

    private ClimbableBlockPolicy() {
    }

    /** Includes vanilla climbables explicitly because lightweight JUnit bootstrap does not load tag files. */
    public static boolean isClimbable(BlockState state) {
        return state != null && (state.is(BlockTags.CLIMBABLE) || VANILLA_CLIMBABLE.contains(state.getBlock()));
    }
}
