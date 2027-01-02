package com.povrax.aicompanion.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

import java.util.List;

/** Target-first Follow-only jump-sprint setting command. */
final class CompanionJumpSprintCommand {
    private CompanionJumpSprintCommand() {
    }

    static void addTo(LiteralArgumentBuilder<CommandSourceStack> root) {
        ArgumentBuilder<CommandSourceStack, ?> targets = Commands.argument("targets", StringArgumentType.string())
                .suggests(CompanionTargets.suggestions())
                .then(jumpSprint(null));
        root.then(targets);
        for (String selector : CompanionTargets.selectors()) {
            root.then(Commands.literal(selector).then(jumpSprint(selector)));
        }
    }

    private static ArgumentBuilder<CommandSourceStack, ?> jumpSprint(String selector) {
        return Commands.literal("jumpsprint")
                .then(Commands.argument("value", BoolArgumentType.bool())
                        .executes(context -> apply(context, selector)));
    }

    private static int apply(CommandContext<CommandSourceStack> context, String selector)
            throws CommandSyntaxException {
        String target = selector == null ? StringArgumentType.getString(context, "targets") : selector;
        List<CompanionPlayer> targets = CompanionTargets.resolve(context, target);
        if (targets.isEmpty()) {
            context.getSource().getPlayerOrException().sendSystemMessage(
                    Component.literal("No owned companions matched the target."));
            return 0;
        }
        boolean enabled = BoolArgumentType.getBool(context, "value");
        for (CompanionPlayer companion : targets) {
            companion.getBlackboard().behavior.followJumpSprint = enabled;
        }
        context.getSource().getPlayerOrException().sendSystemMessage(Component.literal(
                "Follow jump-sprint updated for " + targets.size() + " companion(s)."));
        return targets.size();
    }
}
