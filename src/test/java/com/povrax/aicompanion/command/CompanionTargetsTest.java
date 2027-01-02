package com.povrax.aicompanion.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import net.minecraft.commands.CommandSourceStack;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

public class CompanionTargetsTest {

    @Test
    public void suggestionsUseCleanNamesWithoutFormattingCodes() {
        assertEquals("sphagetti", CompanionTargets.cleanName("§a§lsphagetti"));
        assertEquals("Alex", CompanionTargets.cleanName("§eAlex"));
        assertEquals("", CompanionTargets.cleanName(null));
    }

    @Test
    public void followDistanceAcceptsUnquotedSelectorAndValue() {
        assertFullyParsed(dispatcher(), "companion followdistance @a 10");
    }

    @Test
    public void followRangeAcceptsUnquotedSelectorAndValue() {
        assertFullyParsed(dispatcher(), "companion followrange @e 12");
    }

    @Test
    public void changeSkinAcceptsUnquotedSelectorAndPlayer() {
        assertFullyParsed(dispatcher(), "companion changeskin @p Alex");
    }

    @Test
    public void changeModelAcceptsUnquotedSelectorAndModel() {
        assertFullyParsed(dispatcher(), "companion changemodel @n wide");
    }

    @Test
    public void killAcceptsUnquotedRandomSelector() {
        assertFullyParsed(dispatcher(), "companion kill @r");
    }

    @Test
    public void killAcceptsUnquotedSelfSelector() {
        assertFullyParsed(dispatcher(), "companion kill @s");
    }

    @Test
    public void quotedNamesRemainParseableWithStringArgumentType() {
        assertFullyParsed(dispatcher(), "companion kill \"Alex\"");
        assertFullyParsed(dispatcher(), "companion changeskin \"Alex Smith\" Alex");
    }

    private static CommandDispatcher<CommandSourceStack> dispatcher() {
        CommandDispatcher<CommandSourceStack> dispatcher = new CommandDispatcher<>();
        CompanionCommand.register(dispatcher);
        return dispatcher;
    }

    private static void assertFullyParsed(CommandDispatcher<CommandSourceStack> dispatcher, String command) {
        ParseResults<CommandSourceStack> result = dispatcher.parse(command, null);
        assertFalse(command + " was not fully parsed: " + result.getExceptions(), result.getReader().canRead());
    }
}
