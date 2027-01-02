package com.povrax.aicompanion.spawn;

import com.mojang.datafixers.util.Pair;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Broadcasts companion equipment changes only to real players in tracking range. */
public final class CompanionEquipment {

    private static final double TRACKING_RANGE_SQR = 64.0 * 64.0;

    private CompanionEquipment() {
    }

    public static void broadcast(CompanionPlayer player, EquipmentSlot slot, ItemStack stack) {
        if (slot != null) broadcast(player, Map.of(slot, stack == null ? ItemStack.EMPTY : stack));
    }

    public static void broadcast(CompanionPlayer player, Map<EquipmentSlot, ItemStack> changes) {
        if (player == null) return;
        MinecraftServer server = player.getServer();
        if (server == null || changes == null || changes.isEmpty()) {
            return;
        }
        List<Pair<EquipmentSlot, ItemStack>> slots = new ArrayList<>(changes.size());
        changes.forEach((slot, stack) -> slots.add(Pair.of(slot,
                stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copy())));
        if (slots.isEmpty()) {
            return;
        }
        ClientboundSetEquipmentPacket packet = new ClientboundSetEquipmentPacket(player.getId(), slots);
        for (ServerPlayer viewer : server.getPlayerList().getPlayers()) {
            if (viewer instanceof CompanionPlayer) continue;
            if (viewer.serverLevel() == player.serverLevel()
                    && viewer.distanceToSqr(player) <= TRACKING_RANGE_SQR && viewer.connection != null) {
                viewer.connection.send(packet);
            }
        }
    }
}
