package com.povrax.aicompanion.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.tree.CommandNode;
import com.povrax.aicompanion.core.CompanionBlackboard;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.ChatFormatting;
import org.junit.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class CompanionAttitudeCommandTest {
    @Test
    public void viewerColorsMatchAttitudeGroups() {
        assertEquals(ChatFormatting.RED, CompanionTargets.color(CompanionBlackboard.Attitude.AGGRESSIVE));
        assertEquals(ChatFormatting.YELLOW, CompanionTargets.color(CompanionBlackboard.Attitude.NEUTRAL));
        assertEquals(ChatFormatting.GREEN, CompanionTargets.color(CompanionBlackboard.Attitude.PASSIVE));
    }

    @Test
    public void allAttitudeCommandsAreRegisteredForNamesAndSelectors() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        CompanionCommand.register(dispatcher);
        CommandNode<CommandSourceStack> companion = dispatcher.getRoot().getChild("companion");
        assertNotNull(companion);
        for (String name : List.of("sit", "stand", "follow", "state", "playerstate", "attack", "stop")) {
            assertNotNull(name, companion.getChild(name));
        }
        assertNotNull(companion.getChild("sit").getChild("@a"));
        assertNotNull(companion.getChild("attack").getChild("@s"));
    }

    @Test
    public void stanceCommandsAcceptBareNamesAndUnquotedSelectors() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        CompanionCommand.register(dispatcher);
        for (String command : List.of("companion sit", "companion stand @a", "companion follow @p",
                "companion sit @r", "companion follow \"Alex\"", "companion attack @a @e",
                "companion attack @p @n", "companion attack @r @s",
                "companion Alex jumpsprint true", "companion @a jumpsprint false")) {
            ParseResults<CommandSourceStack> result = dispatcher.parse(command, null);
            assertFalse(command + " was not fully parsed", result.getReader().canRead());
        }
    }

    @Test
    public void stopCommandBaselineClearsCombatAndViewerOverrides() {
        CompanionBlackboard board = new CompanionBlackboard();
        UUID viewer = UUID.randomUUID();
        board.sitting = true;
        board.sitting = false;
        board.busyWithCombat = true;
        board.forcedAttackViewer = viewer;
        board.perPlayerAttitudes.put(viewer, CompanionBlackboard.Attitude.AGGRESSIVE);
        board.stopCombat();
        assertTrue(!board.sitting);
        assertTrue(!board.busyWithCombat);
        assertTrue(board.perPlayerAttitudes.isEmpty());
        assertEquals(null, board.forcedAttackViewer);
    }
}
