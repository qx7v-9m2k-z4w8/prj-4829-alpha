package com.povrax.aicompanion.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.core.CompanionStance;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;
import java.util.Locale;

/** Command handlers kept separate so CompanionCommand remains below its line budget. */
final class CompanionAttitudeCommands {
    private static final List<String> VALUES = List.of("passive", "neutral", "aggressive");

    private CompanionAttitudeCommands() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> sit() { return command("sit"); }
    static LiteralArgumentBuilder<CommandSourceStack> stand() { return command("stand"); }
    static LiteralArgumentBuilder<CommandSourceStack> follow() { return command("follow"); }
    static LiteralArgumentBuilder<CommandSourceStack> state() { return command("state"); }
    static LiteralArgumentBuilder<CommandSourceStack> playerstate() { return command("playerstate"); }
    static LiteralArgumentBuilder<CommandSourceStack> attackCommand() { return command("attack"); }
    static LiteralArgumentBuilder<CommandSourceStack> stop() { return command("stop"); }

    private static LiteralArgumentBuilder<CommandSourceStack> command(String name) {
        LiteralArgumentBuilder<CommandSourceStack> literal = Commands.literal(name);
        if (name.equals("sit") || name.equals("stand") || name.equals("follow")) {
            literal.executes(ctx -> simple(ctx, "@a", name));
        }
        ArgumentBuilder<CommandSourceStack, ?> targets = Commands.argument("targets", StringArgumentType.string())
                .suggests(CompanionTargets.suggestions());
        addTail(targets, name, null);
        literal.then(targets);
        for (String selector : CompanionTargets.selectors()) {
            LiteralArgumentBuilder<CommandSourceStack> branch = Commands.literal(selector);
            addTail(branch, name, selector);
            literal.then(branch);
        }
        return literal;
    }

    private static void addTail(ArgumentBuilder<CommandSourceStack, ?> node, String command, String selector) {
        switch (command) {
            case "sit", "stand", "follow" -> node.executes(ctx -> simple(ctx, selector, command));
            case "stop" -> node.executes(ctx -> stop(ctx, selector));
            case "state" -> attitudeValues(node, selector, false, false);
            case "playerstate" -> playerStateValues(node, selector);
            case "attack" -> node.then(Commands.argument("target", StringArgumentType.greedyString())
                    .suggests(CompanionTargets.attackSuggestions())
                    .executes(ctx -> attack(ctx, selector)));
            default -> throw new IllegalArgumentException(command);
        }
    }

    private static void playerStateValues(ArgumentBuilder<CommandSourceStack, ?> node, String selector) {
        attitudeValues(node, selector, true, false);
        ArgumentBuilder<CommandSourceStack, ?> player = Commands.argument("player", StringArgumentType.word())
                .suggests(CompanionTargets.playerSuggestions());
        attitudeValues(player, selector, true, true);
        node.then(player);
    }

    private static void attitudeValues(ArgumentBuilder<CommandSourceStack, ?> node, String selector,
                                       boolean player, boolean namedPlayer) {
        for (String value : VALUES) {
            node.then(Commands.literal(value).executes(
                    ctx -> setAttitude(ctx, selector, value, player, namedPlayer)));
        }
    }

    private static int simple(CommandContext<CommandSourceStack> ctx, String selector, String mode)
            throws CommandSyntaxException {
        List<CompanionPlayer> targets = resolve(ctx, selector);
        if (targets.isEmpty()) return noTargets(ctx);
        for (CompanionPlayer companion : targets) {
            switch (mode) {
                case "sit" -> CompanionStance.sit(companion);
                case "stand" -> CompanionStance.stand(companion);
                case "follow" -> {
                    CompanionBlackboard board = companion.getBlackboard();
                    board.standingHold = false;
                    board.sitting = false;
                    CompanionStance.follow(companion);
                }
                default -> throw new IllegalArgumentException(mode);
            }
        }
        message(ctx, mode.substring(0, 1).toUpperCase(Locale.ROOT) + mode.substring(1)
                + " updated for " + targets.size() + " companion(s).");
        return targets.size();
    }

    private static int stop(CommandContext<CommandSourceStack> ctx, String selector) throws CommandSyntaxException {
        List<CompanionPlayer> targets = resolve(ctx, selector);
        if (targets.isEmpty()) return noTargets(ctx);
        for (CompanionPlayer companion : targets) {
            companion.getBlackboard().stopCombat();
            companion.stopCompanionMotion();
        }
        message(ctx, "Combat stopped for " + targets.size() + " companion(s).");
        return targets.size();
    }

    private static int setAttitude(CommandContext<CommandSourceStack> ctx, String selector, String value,
                                   boolean player, boolean namedPlayer) throws CommandSyntaxException {
        CompanionBlackboard.Attitude attitude = CompanionBlackboard.Attitude.valueOf(value.toUpperCase(Locale.ROOT));
        if (namedPlayer) {
            ServerPlayer viewer = CompanionTargets.resolvePlayer(ctx, StringArgumentType.getString(ctx, "player"));
            if (viewer == null) return noTargets(ctx);
            return setPlayerOverride(ctx, selector, viewer, attitude);
        }
        List<CompanionPlayer> targets = resolve(ctx, selector);
        if (targets.isEmpty()) return noTargets(ctx);
        for (CompanionPlayer companion : targets) {
            CompanionBlackboard board = companion.getBlackboard();
            if (player) board.playerState = attitude;
            else board.state = attitude;
        }
        message(ctx, "Attitude updated for " + targets.size() + " companion(s).");
        return targets.size();
    }

    private static int setPlayerOverride(CommandContext<CommandSourceStack> ctx, String selector,
                                         ServerPlayer viewer, CompanionBlackboard.Attitude attitude)
            throws CommandSyntaxException {
        List<CompanionPlayer> targets = resolve(ctx, selector);
        if (targets.isEmpty()) return noTargets(ctx);
        int changed = 0;
        for (CompanionPlayer companion : targets) {
            CompanionBlackboard board = companion.getBlackboard();
            if (viewer.getUUID().equals(companion.getOwner()) || viewer.getUUID().equals(board.ownerUuid)) continue;
            board.perPlayerAttitudes.put(viewer.getUUID(), attitude);
            changed++;
        }
        message(ctx, "Player attitude updated for " + changed + " companion(s).");
        return changed;
    }

    private static int attack(CommandContext<CommandSourceStack> ctx, String selector) throws CommandSyntaxException {
        List<CompanionPlayer> attackers = resolve(ctx, selector);
        if (attackers.isEmpty()) return noTargets(ctx);
        List<LivingEntity> targets = CompanionTargets.resolveAttackTargets(ctx,
                StringArgumentType.getString(ctx, "target"));
        if (targets.isEmpty()) return noTargets(ctx);
        int changed = 0;
        for (CompanionPlayer attacker : attackers) {
            LivingEntity target = nearest(attacker, targets);
            if (target != null) {
                attacker.getBlackboard().setForcedAttack(target);
                changed++;
            }
        }
        message(ctx, "Attack order issued to " + changed + " companion(s).");
        return changed;
    }

    private static LivingEntity nearest(CompanionPlayer attacker, List<LivingEntity> targets) {
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity target : targets) {
            if (target == attacker || !target.isAlive()) continue;
            double distance = attacker.distanceToSqr(target);
            if (distance < bestDistance) {
                best = target;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static List<CompanionPlayer> resolve(CommandContext<CommandSourceStack> ctx, String selector)
            throws CommandSyntaxException {
        String target = selector == null ? StringArgumentType.getString(ctx, "targets") : selector;
        return CompanionTargets.resolve(ctx, target);
    }

    private static int noTargets(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        message(ctx, "No matching companion or attack target.");
        return 0;
    }

    private static void message(CommandContext<CommandSourceStack> ctx, String text) throws CommandSyntaxException {
        ctx.getSource().getPlayerOrException().sendSystemMessage(Component.literal(text));
    }
}
