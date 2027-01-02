package com.povrax.aicompanion.navigation.terrain;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Objects;

/** Immutable, main-thread terrain capture; workers receive no live world access. */
public final class TerrainVoxelSnapshot implements TerrainContext.Access {
    public static final int WIDTH = 64, HEIGHT = 32, DEPTH = 64;
    private static final int LOADED = 1, WALKABLE = 1 << 1, PASSABLE = 1 << 2, WATER = 1 << 3;
    private static final int HAZARD = 1 << 4, AIR = 1 << 5, COLLISION = 1 << 6, SPECIAL = 1 << 7;
    private final BlockPos origin;
    private final byte[] flags, support;
    private final BlockState[] states;
    private final long capturedTick;

    private TerrainVoxelSnapshot(BlockPos origin, long capturedTick) {
        this.origin = origin.immutable();
        this.capturedTick = capturedTick;
        this.flags = new byte[WIDTH * HEIGHT * DEPTH];
        this.support = new byte[flags.length];
        this.states = new BlockState[flags.length];
    }

    /** Must be called on the server thread. The returned object retains no Access reference. */
    public static TerrainVoxelSnapshot capture(TerrainContext.Access access, BlockPos center, long tick) {
        Objects.requireNonNull(access, "access");
        Objects.requireNonNull(center, "center");
        BlockPos origin = center.offset(-WIDTH / 2, -HEIGHT / 2, -DEPTH / 2).immutable();
        TerrainVoxelSnapshot snapshot = new TerrainVoxelSnapshot(origin, tick);
        for (int y = 0; y < HEIGHT; y++) for (int z = 0; z < DEPTH; z++) for (int x = 0; x < WIDTH; x++) {
            BlockPos pos = new BlockPos(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
            if (!access.isLoaded(pos)) continue;
            BlockState state = access.stateAt(pos);
            if (state == null) continue;
            int index = snapshot.index(pos), mask = LOADED;
            snapshot.states[index] = state;
            boolean hazard = TerrainContext.isHazard(state), water = !state.getFluidState().isEmpty();
            boolean clear = access.clearAt(pos);
            double top = access.supportHeight(pos);
            if (!state.isAir() && !hazard && !water && !Double.isNaN(top) && top >= 0.875) mask |= WALKABLE;
            if (!hazard && !water && clear) mask |= PASSABLE;
            if (water) mask |= WATER;
            if (hazard) mask |= HAZARD;
            if (state.isAir()) mask |= AIR;
            if (!clear) mask |= COLLISION;
            if (special(state)) mask |= SPECIAL;
            snapshot.flags[index] = (byte) mask;
            double clamped = Double.isNaN(top) ? 0.0 : Math.max(0.0, Math.min(1.0, top));
            snapshot.support[index] = (byte) Math.round(clamped * 255.0);
        }
        return snapshot;
    }

    private static boolean special(BlockState state) {
        return state.getBlock() instanceof DoorBlock || state.getBlock() instanceof TrapDoorBlock
                || state.getBlock() instanceof FenceGateBlock || state.getBlock() instanceof LadderBlock
                || ClimbableBlockPolicy.isClimbable(state);
    }

    private int index(BlockPos pos) {
        int x = pos.getX() - origin.getX(), y = pos.getY() - origin.getY(), z = pos.getZ() - origin.getZ();
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT || z < 0 || z >= DEPTH) return -1;
        return (y * DEPTH + z) * WIDTH + x;
    }

    private boolean loaded(int index) { return index >= 0 && (flags[index] & LOADED) != 0; }

    @Override public boolean isLoaded(BlockPos pos) { return loaded(index(pos)); }

    @Override public BlockState stateAt(BlockPos pos) {
        int index = index(pos);
        return loaded(index) ? states[index] : null;
    }

    @Override public boolean clearAt(BlockPos pos) {
        int index = index(pos);
        return loaded(index) && (flags[index] & COLLISION) == 0;
    }

    @Override public double supportHeight(BlockPos pos) {
        int index = index(pos);
        return loaded(index) ? (support[index] & 255) / 255.0 : Double.NaN;
    }

    @Override public boolean noCollision(AABB box) { return noCollisionExcept(box); }
    @Override public boolean noCollisionExcept(AABB box, BlockPos... ignored) {
        if (box == null) return false;
        int minX = (int) Math.floor(box.minX), maxX = (int) Math.floor(box.maxX);
        int minY = (int) Math.floor(box.minY), maxY = (int) Math.floor(box.maxY);
        int minZ = (int) Math.floor(box.minZ), maxZ = (int) Math.floor(box.maxZ);
        if (minX > maxX || minY > maxY || minZ > maxZ) return false;
        if (minX < origin.getX() || maxX >= origin.getX() + WIDTH
                || minY < origin.getY() || maxY >= origin.getY() + HEIGHT
                || minZ < origin.getZ() || maxZ >= origin.getZ() + DEPTH) return false;
        java.util.List<BlockPos> ignoredPositions = java.util.Arrays.asList(ignored);
        for (int y = minY; y <= maxY; y++) for (int z = minZ; z <= maxZ; z++) for (int x = minX; x <= maxX; x++) {
            BlockPos pos = new BlockPos(x, y, z); int index = index(pos);
            boolean ignoredDoor = TerrainContext.isTraversableDoorway(stateAt(pos)) && ignoredPositions.contains(pos);
            if (!loaded(index) || (flags[index] & COLLISION) != 0 && !ignoredDoor) return false;
        }
        return true;
    }

    public TerrainContext.Access access() { return this; }
    public BlockPos origin() { return origin.immutable(); }
    public long capturedTick() { return capturedTick; }
    public int volume() { return flags.length; }
    public boolean contains(BlockPos pos) { return index(pos) >= 0; }
    public boolean isWalkable(BlockPos pos) { int i = index(pos); return loaded(i) && (flags[i] & WALKABLE) != 0; }
    public boolean isPassable(BlockPos pos) { int i = index(pos); return loaded(i) && (flags[i] & PASSABLE) != 0; }
    public boolean isWater(BlockPos pos) { int i = index(pos); return loaded(i) && (flags[i] & WATER) != 0; }
    public boolean isHazard(BlockPos pos) { int i = index(pos); return loaded(i) && (flags[i] & HAZARD) != 0; }
    public boolean isSpecial(BlockPos pos) { int i = index(pos); return loaded(i) && (flags[i] & SPECIAL) != 0; }
}
