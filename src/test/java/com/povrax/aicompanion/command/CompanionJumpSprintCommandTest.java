package com.povrax.aicompanion.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.povrax.aicompanion.core.CompanionBlackboard;
import net.minecraft.commands.CommandSourceStack;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CompanionJumpSprintCommandTest {
    @Test
    public void targetFirstCommandParsesForRequiredSelectorsAndNames() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        CompanionCommand.register(dispatcher);
        for (String command : List.of("companion Alex jumpsprint true",
                "companion @a jumpsprint false", "companion @e jumpsprint true",
                "companion @p jumpsprint false", "companion @s jumpsprint true")) {
            ParseResults<CommandSourceStack> result = dispatcher.parse(command, null);
            assertFalse(command + " was not fully parsed", result.getReader().canRead());
        }
    }

    @Test
    public void followSettingDefaultsTrueAndIsIndependentOfCombatState() {
        CompanionBlackboard board = new CompanionBlackboard();
        assertTrue(board.behavior.followJumpSprint);
        board.behavior.followJumpSprint = false;
        assertFalse(board.behavior.followJumpSprint);
        assertFalse(board.busyWithCombat);
    }
}
