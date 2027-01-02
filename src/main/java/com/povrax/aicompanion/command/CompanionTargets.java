package com.povrax.aicompanion.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.povrax.aicompanion.core.CompanionBlackboard;
import com.povrax.aicompanion.core.CompanionManager;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/** Resolves companion names/selectors from the manager and enforces ownership. */
final class CompanionTargets {
    private static final List<String> SELECTORS = List.of("@a", "@e", "@p", "@n", "@r", "@s");

    private CompanionTargets() {
    }

    static List<String> selectors() {
        return SELECTORS;
    }

    static SuggestionProvider<CommandSourceStack> suggestions() {
        return suggestions(false);
    }

    static SuggestionProvider<CommandSourceStack> attackSuggestions() {
        return suggestions(true);
    }

    private static SuggestionProvider<CommandSourceStack> suggestions(boolean includePlayers) {
        return (context, builder) -> {
            String remaining = builder.getRemaining();
            if (remaining.startsWith("@")) {
                for (String selector : SELECTORS) if (selector.startsWith(remaining)) builder.suggest(selector);
                return builder.buildFuture();
            }
            ServerPlayer viewer = context.getSource().getPlayer();
            if (viewer != null) {
                boolean elevated = context.getSource().hasPermission(2);
                for (CompanionPlayer companion : ownedForResolution(viewer, elevated)) {
                    String name = cleanName(companion.getName().getString());
                    CompanionBlackboard.Attitude attitude = companion.getBlackboard().attitudeToward(viewer);
                    builder.suggest(name, Component.literal(name).withStyle(color(attitude)));
                }
                if (includePlayers) {
                    for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
                        builder.suggest(player.getGameProfile().getName());
                    }
                }
            }
            for (String selector : SELECTORS) builder.suggest(selector);
            return builder.buildFuture();
        };
    }

    static ChatFormatting color(CompanionBlackboard.Attitude attitude) {
        return switch (attitude) {
            case AGGRESSIVE -> ChatFormatting.RED;
            case NEUTRAL -> ChatFormatting.YELLOW;
            case PASSIVE -> ChatFormatting.GREEN;
        };
    }

    /** Formatting codes are tooltip metadata only, never command text. */
    static String cleanName(String name) {
        if (name == null) return "";
        StringBuilder clean = new StringBuilder(name.length());
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (c == '§' && i + 1 < name.length()) i++;
            else if (c != '§') clean.append(c);
        }
        return clean.toString();
    }

    static SuggestionProvider<CommandSourceStack> playerSuggestions() {
        return (context, builder) -> {
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
                String name = player.getGameProfile().getName();
                if (name.toLowerCase(Locale.ROOT).startsWith(remaining)) builder.suggest(name);
            }
            return builder.buildFuture();
        };
    }

    static List<CompanionPlayer> resolve(CommandContext<CommandSourceStack> context, String targetArg)
            throws CommandSyntaxException {
        ServerPlayer owner = context.getSource().getPlayerOrException();
        return resolve(owner, targetArg, context.getSource().hasPermission(2));
    }

    /** Owner-only resolution for callers that do not have a command source. */
    static List<CompanionPlayer> resolve(ServerPlayer owner, String targetArg) {
        return resolve(owner, targetArg, false);
    }

    private static List<CompanionPlayer> resolve(ServerPlayer owner, String targetArg, boolean elevated) {
        String normalizedTarget = cleanName(targetArg.replace("\"", "").trim());
        List<CompanionPlayer> ownedList = ownedForResolution(owner, elevated);
        if (ownedList.isEmpty()) return List.of();
        if ("@a".equals(normalizedTarget) || "@e".equals(normalizedTarget)) return List.copyOf(ownedList);
        if ("@p".equals(normalizedTarget) || "@n".equals(normalizedTarget)) return nearest(ownedList, owner);
        if ("@r".equals(normalizedTarget)) {
            return List.of(ownedList.get(ThreadLocalRandom.current().nextInt(ownedList.size())));
        }
        if ("@s".equals(normalizedTarget)) return List.of(ownedList.get(0));
        return ownedList.stream()
                .filter(companion -> cleanName(companion.getName().getString()).equalsIgnoreCase(normalizedTarget))
                .toList();
    }

    /** Resolve a real player or any live companion for an explicit attack order. */
    static List<LivingEntity> resolveAttackTargets(CommandContext<CommandSourceStack> context, String targetArg)
            throws CommandSyntaxException {
        String normalized = cleanName(targetArg.replace("\"", "").trim());
        List<LivingEntity> candidates = attackCandidates(context);
        if (normalized.startsWith("@")) return selectWorldTargets(context, normalized);
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity candidate : candidates) {
            if (entityName(candidate).equalsIgnoreCase(normalized)) result.add(candidate);
        }
        return result;
    }

    static ServerPlayer resolvePlayer(CommandContext<CommandSourceStack> context, String name) {
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            if (player.getGameProfile().getName().equalsIgnoreCase(name)) return player;
        }
        return null;
    }

    private static List<LivingEntity> attackCandidates(CommandContext<CommandSourceStack> context) {
        List<LivingEntity> result = new ArrayList<>();
        for (CompanionPlayer companion : CompanionManager.INSTANCE.all()) {
            if (isLive(companion) && !containsUUID(result, companion.getUUID())) result.add(companion);
        }
        for (ServerPlayer player : context.getSource().getServer().getPlayerList().getPlayers()) {
            if (!containsUUID(result, player.getUUID())) result.add(player);
        }
        return result;
    }

    private static boolean containsUUID(List<LivingEntity> entities, UUID id) {
        for (LivingEntity entity : entities) if (entity.getUUID().equals(id)) return true;
        return false;
    }

    private static String entityName(LivingEntity entity) {
        if (entity instanceof CompanionPlayer companion) return cleanName(companion.getName().getString());
        if (entity instanceof ServerPlayer player) return cleanName(player.getGameProfile().getName());
        return cleanName(entity.getName().getString());
    }

    /** Use vanilla selectors so @e and named world mobs are valid explicit attack targets. */
    private static List<LivingEntity> selectWorldTargets(CommandContext<CommandSourceStack> context,
                                                          String selector) throws CommandSyntaxException {
        net.minecraft.commands.arguments.selector.EntitySelector parsed =
                new net.minecraft.commands.arguments.selector.EntitySelectorParser(
                        new com.mojang.brigadier.StringReader(selector), true).parse();
        List<LivingEntity> result = new ArrayList<>();
        for (net.minecraft.world.entity.Entity entity : parsed.findEntities(context.getSource())) {
            if (entity instanceof LivingEntity living && !containsUUID(result, living.getUUID())) result.add(living);
        }
        return result;
    }

    private static List<CompanionPlayer> nearest(List<CompanionPlayer> companions, ServerPlayer owner) {
        CompanionPlayer nearest = null;
        double bestDistance = Double.MAX_VALUE;
        for (CompanionPlayer companion : companions) {
            double distance = companion.distanceToSqr(owner);
            if (distance < bestDistance) {
                nearest = companion;
                bestDistance = distance;
            }
        }
        return nearest == null ? List.of() : List.of(nearest);
    }

    static List<CompanionPlayer> owned(ServerPlayer owner) {
        return ownedForResolution(owner, false);
    }

    private static List<CompanionPlayer> ownedForResolution(ServerPlayer owner, boolean elevated) {
        List<CompanionPlayer> result = new ArrayList<>();
        for (CompanionPlayer companion : CompanionManager.INSTANCE.all()) {
            if (isLive(companion) && (elevated || owner.getUUID().equals(companion.getOwner()))) result.add(companion);
        }
        result.sort(Comparator.comparing(CompanionTargets::nameKey));
        return result;
    }

    private static boolean isLive(CompanionPlayer companion) {
        return companion.getBlackboard().alive && companion.isAlive() && !companion.isRemoved()
                && !companion.hasDisconnected();
    }

    private static String nameKey(CompanionPlayer companion) {
        return cleanName(companion.getName().getString()).toLowerCase(Locale.ROOT);
    }
}
