package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionDebugEvents;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Performs route-aware vanilla interactions and closes only blocks opened by this controller. */
final class FollowDoorController {
    static final long COOLDOWN_TICKS = 20;
    static final double INTERACTION_DISTANCE = 2.2;
    static final double OPEN_MIN_DISTANCE = 1.0;
    private BlockPos lastInteraction;
    private long lastInteractionTick = Long.MIN_VALUE;
    private boolean lastInteractionOpening = true;
    private final Map<BlockPos, Boolean> openedBlocks = new HashMap<>();
    /** Ladder interactions retain their direct, close-range behavior. */
    boolean tick(CompanionPlayer self, BlockPos next, Vec3 direction) { CompanionDebugEvents.heartbeat("DOOR", "opened=" + openedBlocks.size());
        BlockPos pos = findInteraction(self, next, direction);
        long tick = self.serverLevel().getServer().getTickCount();
        if (pos == null || isRepeatedInteraction(pos, true, tick)) return false;
        interact(self, pos, true);
        markInteraction(pos, true, tick);
        return true;
    }

    /** Ladder trapdoors retain their direct close-range interaction. */
    boolean tickTrapdoorAt(CompanionPlayer self, BlockPos pos) {
        ServerLevel level = self.serverLevel();
        if (level.isLoaded(pos) && level.getBlockState(pos).getBlock() instanceof TrapDoorBlock) {
            return tick(self, pos, pos.getBottomCenter().subtract(self.position()));
        }
        return false;
    }

    /** Opens route blocks before entry and closes tracked blocks only after a safe exit. */
    boolean tickRoute(CompanionPlayer self, List<BlockPos> route, int nodeIndex) { CompanionDebugEvents.heartbeat("DOOR_ROUTE", "opened=" + openedBlocks.size());
        markEntered(self);
        if (tickClose(self)) return true;
        BlockPos pos = FollowTrapdoorScanner.find(self); if (pos != null && isClosedFloorTrapdoor(self.serverLevel().getBlockState(pos))) pos = null;
        if (pos == null) pos = findRouteInteraction(self, route, nodeIndex);
        if (pos == null) return false;
        long tick = self.serverLevel().getServer().getTickCount();
        if (isRepeatedInteraction(pos, true, tick)) return false;
        interact(self, pos, true);
        markInteraction(pos, true, tick);
        if (isOpen(self.serverLevel().getBlockState(pos))) openedBlocks.put(pos.immutable(), false);
        return true;
    }

    private void markEntered(CompanionPlayer self) {
        BlockPos feet = self.blockPosition();
        for (BlockPos pos : openedBlocks.keySet()) {
            if ((feet.equals(pos) || feet.equals(pos.above()))
                    && self.position().subtract(pos.getBottomCenter()).horizontalDistance() <= 0.75) {
                openedBlocks.put(pos, true);
            }
        }
    }

    private boolean tickClose(CompanionPlayer self) {
        ServerLevel level = self.serverLevel();
        long tick = level.getServer().getTickCount();
        for (BlockPos pos : Set.copyOf(openedBlocks.keySet())) {
            if (!level.isLoaded(pos)) {
                openedBlocks.remove(pos);
                continue;
            }
            if (FollowDoorReach.beyond(self.position(), pos)) {
                openedBlocks.remove(pos);
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!isOpen(state) || !isOpenable(state)) {
                openedBlocks.remove(pos);
                continue;
            }
            boolean door = state.getBlock() instanceof DoorBlock;
            if (!openedBlocks.get(pos) || !canCloseFrom(self.position(), self.getBoundingBox(), pos, door)
                    || !FollowBarrierClearance.hasRearClearance(self, level, pos)
                    || isRepeatedInteraction(pos, false, tick)) continue;
            interact(self, pos, false);
            markInteraction(pos, false, tick);
            if (!isOpen(level.getBlockState(pos))) openedBlocks.remove(pos);
            return true;
        }
        return false;
    }
    private static void interact(CompanionPlayer self, BlockPos pos, boolean opening) {
        BlockState state = self.serverLevel().getBlockState(pos);
        Vec3 center = pos.getCenter();
        faceBlock(self, center);
        self.swing(InteractionHand.MAIN_HAND, true);
        Direction face = horizontalFace(center, self.position());
        state.useWithoutItem(self.serverLevel(), self, new BlockHitResult(center, face, pos, false));
        CompanionDebugEvents.trace(opening ? "OPEN" : "CLOSE", "block=" + state.getBlock() + " pos=" + pos + " open=" + isOpen(self.serverLevel().getBlockState(pos)));
    }

    private static BlockPos findInteraction(CompanionPlayer self, BlockPos next, Vec3 direction) {
        ServerLevel level = self.serverLevel();
        BlockPos front = front(self.blockPosition(), next, direction);
        BlockPos[] candidates = {next, front};
        for (BlockPos candidate : candidates) {
            BlockPos pos = interactionPosition(level, candidate);
            if (pos != null && canRouteInteract(self, level, pos, direction)) return pos;
        }
        return null;
    }

    private static BlockPos findRouteInteraction(CompanionPlayer self, List<BlockPos> route, int nodeIndex) {
        if (route.isEmpty()) return null;
        ServerLevel level = self.serverLevel();
        int start = Math.max(0, nodeIndex);
        int end = Math.min(route.size() - 1, nodeIndex + 2);
        for (int index = start; index <= end; index++) {
            BlockPos node = route.get(index);
            BlockPos previous = index == 0 ? self.blockPosition() : route.get(index - 1);
            BlockPos front = front(previous, node, node.getBottomCenter().subtract(previous.getBottomCenter()));
            BlockPos[] candidates = {node, front};
            for (BlockPos candidate : candidates) {
                BlockPos pos = interactionPosition(level, candidate);
                Vec3 direction = node.getBottomCenter().subtract(previous.getBottomCenter());
                if (pos != null && canRouteInteract(self, level, pos, direction)) return pos;
            }
        }
        return null;
    }

    private static BlockPos interactionPosition(ServerLevel level, BlockPos candidate) {
        if (!level.isLoaded(candidate)) return null;
        BlockState state = level.getBlockState(candidate);
        if (state.getBlock() instanceof DoorBlock && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER) {
            BlockPos lower = candidate.below();
            if (level.isLoaded(lower) && level.getBlockState(lower).getBlock() instanceof DoorBlock) return lower;
        }
        return candidate;
    }

    static boolean canRouteInteract(CompanionPlayer self, ServerLevel level, BlockPos pos, Vec3 direction) {
        if (!level.isLoaded(pos)) return false;
        BlockState state = level.getBlockState(pos);
        boolean trapdoor = state.getBlock() instanceof TrapDoorBlock;
        if (isClosedFloorTrapdoor(state)) return false;
        return isClosedOpenable(state) && (trapdoor
                ? FollowTrapdoorPolicy.canInteract(self.position(), self.getBoundingBox(), pos, state)
                : canInteractFrom(self.position(), self.getBoundingBox(), pos, state.getBlock() instanceof DoorBlock))
                && FollowBarrierClearance.hasRearClearance(self, level, pos, direction);
    }

    private static boolean isClosedFloorTrapdoor(BlockState state) { return state.getBlock() instanceof TrapDoorBlock && !state.getValue(TrapDoorBlock.OPEN) && state.getValue(TrapDoorBlock.HALF) == Half.BOTTOM; }
    static boolean isClosedOpenable(BlockState state) {
        return isOpenable(state) && !isOpen(state);
    }

    /** Iron doors/trapdoors are excluded; all other supported types use vanilla hand interaction. */
    static boolean isOpenable(BlockState state) {
        if (state.is(Blocks.IRON_DOOR) || state.is(Blocks.IRON_TRAPDOOR)) return false;
        if (state.getBlock() instanceof DoorBlock door) return door.type().canOpenByHand();
        return state.getBlock() instanceof TrapDoorBlock || state.getBlock() instanceof FenceGateBlock;
    }

    static boolean isOpen(BlockState state) {
        if (state.getBlock() instanceof DoorBlock) return state.getValue(DoorBlock.OPEN);
        if (state.getBlock() instanceof TrapDoorBlock) return state.getValue(TrapDoorBlock.OPEN);
        if (state.getBlock() instanceof FenceGateBlock) return state.getValue(FenceGateBlock.OPEN);
        return false;
    }

    static boolean canInteractFrom(Vec3 playerPos, AABB playerBox, BlockPos pos, boolean door) {
        double distance = playerPos.distanceToSqr(pos.getCenter());
        return distance >= OPEN_MIN_DISTANCE * OPEN_MIN_DISTANCE
                && distance <= INTERACTION_DISTANCE * INTERACTION_DISTANCE
                && !playerBox.intersects(FollowBarrierClearance.blockBox(pos, door));
    }

    static boolean canCloseFrom(Vec3 playerPos, AABB playerBox, BlockPos pos, boolean door) {
        return FollowDoorReach.canClose(playerPos, playerBox, pos, door);
    }

    static boolean withinRange(Vec3 playerPos, BlockPos pos, double range) {
        return playerPos.distanceToSqr(pos.getCenter()) <= range * range;
    }

    /** The hit face points from the block toward the player and is always horizontal. */
    static Direction horizontalFace(Vec3 center, Vec3 playerPos) {
        return FollowBarrierClearance.horizontalFace(center, playerPos);
    }

    static BlockPos front(BlockPos self, BlockPos next, Vec3 direction) {
        double dx = next.getX() - self.getX();
        double dz = next.getZ() - self.getZ();
        if (Math.abs(dx) < 1.0E-6 && Math.abs(dz) < 1.0E-6) {
            dx = direction.x;
            dz = direction.z;
        }
        if (Math.abs(dx) >= Math.abs(dz) && Math.abs(dx) > 1.0E-6) {
            return self.offset(dx >= 0.0 ? 1 : -1, 0, 0);
        }
        if (Math.abs(dz) > 1.0E-6) return self.offset(0, 0, dz >= 0.0 ? 1 : -1);
        return next;
    }

    static boolean isRepeatedInteraction(BlockPos last, BlockPos current, long lastTick, long tick) {
        if (!current.equals(last)) return false;
        long elapsed = tick - lastTick;
        return elapsed >= 0 && elapsed < COOLDOWN_TICKS;
    }

    private boolean isRepeatedInteraction(BlockPos current, boolean opening, long tick) {
        return opening == lastInteractionOpening
                && isRepeatedInteraction(lastInteraction, current, lastInteractionTick, tick);
    }

    private void markInteraction(BlockPos pos, boolean opening, long tick) {
        lastInteraction = pos.immutable();
        lastInteractionTick = tick;
        lastInteractionOpening = opening;
    }

    private static void faceBlock(CompanionPlayer self, Vec3 center) {
        Vec3 delta = center.subtract(self.getEyePosition());
        double horizontal = Math.hypot(delta.x, delta.z);
        if (horizontal <= 1.0E-6) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, horizontal));
        self.setYRot(yaw);
        self.yBodyRot = yaw;
        self.yHeadRot = yaw;
        self.setXRot(pitch);
    }
}
