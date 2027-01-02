package com.povrax.aicompanion.navigation;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.aquatic.AquaticContext; import com.povrax.aicompanion.navigation.terrain.TerrainMoveControl;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.List;
/** Server-side water, climbing and elytra decisions used by the follow module. */
public final class FollowTraversal {
    public static final double WATERLINE_DEPTH = 0.15;
    public static final double WATER_TURN_LOOK_AHEAD = 5.0;
    static final double WATER_EXIT_DIRECT_DISTANCE = 4.5;
    public static final double ELYTRA_DISTANCE = 8.0;
    public static final double WATER_EXIT_MAX_HEIGHT = 0.65;
    private FollowTraversal() {
    }
    /** At the waterline, level pitch instead of chasing a bobbing surface target. */
    public static float stabilizeWaterPitch(CompanionPlayer self, float desiredPitch) {
        return waterPitch(desiredPitch, self.getFluidHeight(FluidTags.WATER));
    }
    static float waterPitch(float desiredPitch, double waterDepth) {
        return waterDepth > 0.0 && waterDepth <= WATERLINE_DEPTH ? 0.0F : desiredPitch;
    }
    /** Aim from a speed-scaled look-ahead point so water turns start before overshoot. */
    public static Vec3 waterTurnDirection(CompanionPlayer self, Vec3 targetPos) {
        return waterTurnDirection(self, targetPos, false);
    }
    public static Vec3 waterTurnDirection(CompanionPlayer self, Vec3 targetPos, boolean waterExit) {
        return waterTurnDirection(self.position(), self.getDeltaMovement(), targetPos, waterExit);
    }
    static Vec3 waterTurnDirection(Vec3 selfPos, Vec3 velocity, Vec3 targetPos) {
        return waterTurnDirection(selfPos, velocity, targetPos, false);
    }
    static Vec3 waterTurnDirection(Vec3 selfPos, Vec3 velocity, Vec3 targetPos, boolean waterExit) {
        Vec3 direct = targetPos.subtract(selfPos);
        if (waterExit || direct.horizontalDistance() < WATER_EXIT_DIRECT_DISTANCE) {
            return direct;
        }
        double horizontalSpeed = Math.sqrt(velocity.horizontalDistanceSqr());
        if (horizontalSpeed <= 1.0E-6) {
            return direct;
        }
        Vec3 flatVelocity = new Vec3(velocity.x, 0.0, velocity.z).normalize();
        Vec3 lookAhead = selfPos.add(flatVelocity.scale(horizontalSpeed * WATER_TURN_LOOK_AHEAD));
        return targetPos.subtract(lookAhead);
    }
    /** Detect a low, collision-backed shoreline in the dominant forward column. */
    public static boolean canWaterExit(CompanionPlayer self, LivingEntity target) {
        if (!self.isInWater() || AquaticContext.isTargetInWater(self.serverLevel(), target)) {
            return false;
        }
        Vec3 delta = target.position().subtract(self.position());
        if (delta.horizontalDistanceSqr() < 1.0E-6) {
            return false;
        }
        int[] direction = dominantDirection(delta);
        BlockPos ahead = self.blockPosition().offset(direction[0], 0, direction[1]);
        ServerLevel level = self.serverLevel();
        if (!self.horizontalCollision && !hasFrontGround(level, ahead)) {
            return false;
        }
        boolean higherTarget = target.getY() > self.getY() + 0.15;
        return exitShape(level, ahead, self, higherTarget)
                || exitShape(level, ahead.below(), self, higherTarget);
    }
    private static boolean exitShape(ServerLevel level, BlockPos pos, CompanionPlayer self,
                                     boolean higherTarget) {
        if (!level.isLoaded(pos)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        VoxelShape shape = state.getCollisionShape(level, pos);
        if (shape.isEmpty() || shape.max(Direction.Axis.Y) > WATER_EXIT_MAX_HEIGHT) {
            return false;
        }
        if (higherTarget) {
            return true;
        }
        double top = pos.getY() + shape.max(Direction.Axis.Y);
        double waterSurface = self.blockPosition().getY() + self.getFluidHeight(FluidTags.WATER);
        return top >= waterSurface - 0.10 && top <= self.getY() + WATER_EXIT_MAX_HEIGHT;
    }
    static final double NEAR_TARGET_MARGIN = 2.5; static final double MAX_STEP_HEIGHT = 1.25;
    static boolean isLowStep(double rise) { return rise <= TerrainMoveControl.AUTO_STEP_HEIGHT; }
    /** Unknown distances use the conservative near-player policy instead of auto-sprint jumping. */
    static boolean isNearTarget(double targetHorizontal, double followDistance) {
        return !Double.isFinite(targetHorizontal) || !Double.isFinite(followDistance)
                || targetHorizontal <= followDistance + NEAR_TARGET_MARGIN;
    }
    static boolean shouldJump(double selfY, double nextY, double horizontalDistance,
                              double targetHorizontal, double followDistance, boolean grounded,
                              boolean collisionJump) {
        if (isLowStep(nextY - selfY)) return false;
        if (collisionJump) return true;
        if (!isNearTarget(targetHorizontal, followDistance)) {
            return Double.isFinite(horizontalDistance) && (grounded || horizontalDistance <= FollowModule.PRE_JUMP_DISTANCE);
        }
        return true;
    }
    static final double PRE_JUMP_LOOKAHEAD_DISTANCE = 1.35;
    static boolean shouldPreJump(List<BlockPos> route, int nodeIndex, Vec3 selfPos, double selfY) {
        if (nodeIndex < 0 || nodeIndex + 1 >= route.size()) return false;
        return shouldPreJump(route.get(nodeIndex + 1), selfPos, selfY, route.get(nodeIndex + 1).getY());
    }
    static boolean shouldPreJump(BlockPos next, Vec3 selfPos, double selfY, double nextSurfaceY) {
        return nextSurfaceY > selfY + TerrainMoveControl.AUTO_STEP_HEIGHT && next.getBottomCenter().subtract(selfPos).horizontalDistance() <= PRE_JUMP_LOOKAHEAD_DISTANCE;
    }
    static boolean isJumpableStepHeight(double selfY, double topY) { return Double.isFinite(topY) && topY > selfY + TerrainMoveControl.AUTO_STEP_HEIGHT && topY <= selfY + MAX_STEP_HEIGHT; }
    static final double PRE_CONTACT_LOOK_AHEAD = 0.85, PRE_CONTACT_STEP_HEIGHT = 1.05;
    static final double PRE_CONTACT_MIN_STEP_HEIGHT = 0.55, EDGE_EPSILON = 1.0E-6;
    static Vec3 preContactLookAhead(Vec3 pos, Vec3 velocity) {
        double horizontal = Math.sqrt(velocity.horizontalDistanceSqr());
        return !Double.isFinite(horizontal) || horizontal <= EDGE_EPSILON ? null : pos.add(new Vec3(velocity.x / horizontal, 0.0, velocity.z / horizontal).scale(PRE_CONTACT_LOOK_AHEAD));
    }
    static Vec3 preContactLookAhead(Vec3 pos, Vec3 moveDirection, Vec3 velocity) {
        Vec3 direction = moveDirection != null && moveDirection.horizontalDistanceSqr() > EDGE_EPSILON ? moveDirection : velocity;
        return preContactLookAhead(pos, direction);
    }
    static boolean isPreContactStepHeight(double selfY, double topY) {
        return Double.isFinite(topY) && topY >= selfY + PRE_CONTACT_MIN_STEP_HEIGHT && topY <= selfY + PRE_CONTACT_STEP_HEIGHT;
    }
    static boolean canPreContactStepJump(CompanionPlayer self, Vec3 moveDirection) {
        if (!self.onGround() || self.isInWater() || self.isEyeInFluid(FluidTags.WATER)) return false;
        Vec3 ahead = preContactLookAhead(self.position(), moveDirection, self.getDeltaMovement());
        if (ahead == null) return false;
        ServerLevel level = self.serverLevel(); BlockPos step = BlockPos.containing(ahead);
        if (isPreContactStep(self, level, step)) return true;
        Direction facing = horizontalFacing(ahead.subtract(self.position())); BlockPos front = self.blockPosition().relative(facing);
        return onBlockEdge(ahead) && !front.equals(step) && isPreContactStep(self, level, front);
    }
    private static boolean isPreContactStep(CompanionPlayer self, ServerLevel level, BlockPos step) {
        if (!level.isLoaded(step) || !level.isLoaded(step.above()) || !level.isLoaded(step.above(2))) return false;
        VoxelShape shape = level.getBlockState(step).getCollisionShape(level, step); if (shape.isEmpty()) return false;
        double top = step.getY() + shape.max(Direction.Axis.Y);
        return top > self.getY() + TerrainMoveControl.AUTO_STEP_HEIGHT && isPreContactStepHeight(self.getY(), top) && !hasCollision(level, step.above()) && !hasCollision(level, step.above(2));
    }
    private static Direction horizontalFacing(Vec3 direction) { return Math.abs(direction.x) >= Math.abs(direction.z) ? direction.x >= 0.0 ? Direction.EAST : Direction.WEST : direction.z >= 0.0 ? Direction.SOUTH : Direction.NORTH; }
    static boolean onBlockEdge(Vec3 pos) { return onEdge(pos.x) || onEdge(pos.z); }
    private static boolean onEdge(double value) { double fraction = value - Math.floor(value); return fraction <= EDGE_EPSILON || fraction >= 1.0 - EDGE_EPSILON; }
    static boolean canJumpCollision(CompanionPlayer self, BlockPos next, Vec3 direction) {
        if (!self.horizontalCollision) return false;
        ServerLevel level = self.serverLevel();
        BlockPos front = FollowDoorController.front(self.blockPosition(), next, direction);
        if (!level.isLoaded(front)) return false;
        VoxelShape shape = level.getBlockState(front).getCollisionShape(level, front);
        if (shape.isEmpty()) return false;
        double top = front.getY() + shape.max(Direction.Axis.Y);
        return isJumpableStepHeight(self.getY(), top)
                && FollowJumpClearance.hasTargetClearance(front, pos -> hasCollision(level, pos));
    }
    static boolean hasLowCeiling(ServerLevel level, BlockPos pos) {
        return hasCollision(level, pos.above(2));
    }
    /** A doorway or collision-backed 2×1 entrance requires exact center steering. */
    static boolean isNarrowPassage(CompanionPlayer self, BlockPos next) {
        return FollowNarrowPassage.isNarrowPassage(self, next);
    }
    static boolean isStairOrSlab(ServerLevel level, BlockPos pos) {
        return isStairOrSlabAt(level, pos) || isStairOrSlabAt(level, pos.below());
    }
    private static boolean isStairOrSlabAt(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && isStairOrSlab(level.getBlockState(pos));
    }
    static boolean isStairOrSlab(BlockState state) {
        return state.getBlock() instanceof StairBlock || state.getBlock() instanceof SlabBlock;
    }
    static boolean stairJumpAllowed(boolean stairOrSlab, double selfY, double nextY) {
        return !stairOrSlab || !isLowStep(nextY - selfY) && nextY > selfY + TerrainMoveControl.AUTO_STEP_HEIGHT;
    }
    private static boolean hasFrontGround(ServerLevel level, BlockPos pos) {
        return hasCollision(level, pos) || hasCollision(level, pos.below());
    }
    private static boolean hasCollision(ServerLevel level, BlockPos pos) {
        return level.isLoaded(pos) && !level.getBlockState(pos).getCollisionShape(level, pos).isEmpty();
    }
    private static int[] dominantDirection(Vec3 direction) {
        if (Math.abs(direction.x) >= Math.abs(direction.z)) {
            return new int[]{direction.x >= 0.0 ? 1 : -1, 0};
        }
        return new int[]{0, direction.z >= 0.0 ? 1 : -1};
    }
    /** Stateless W + sprint + edge-jump inputs for the active cardinal route edge. */
    static boolean tickEdgeJump(CompanionPlayer self, List<BlockPos> route, int index) {
        if (route == null || index < 0 || index >= route.size() || self.isInWater()) return false;
        BlockPos prev = index > 0 ? route.get(index - 1) : self.blockPosition();
        BlockPos next = route.get(index);
        int dx = next.getX() - prev.getX(), dz = next.getZ() - prev.getZ();
        int dist = Math.abs(dx) + Math.abs(dz);
        boolean diagonal = FollowParkour.isDiagonalStep(dx, dz);
        if (dist < 2 || (!diagonal && dx != 0 && dz != 0)
                || self.onGround() && self.blockPosition().equals(next)) return false;
        FollowModule.face(self, next.getBottomCenter().subtract(self.position()));
        self.zza = 1.0F; self.xxa = 0.0F; self.yya = 0.0F;
        self.setSprinting(diagonal || edgeJumpSprint(dist, prev, next));
        if (!self.onGround()) {
            if (next.getBottomCenter().subtract(self.position()).horizontalDistance() <= 0.55) {
                self.setSprinting(false); self.zza = 0.25F;
            }
            self.setJumping(false); return true;
        }
        self.setJumping(diagonal
                ? FollowParkour.diagonalJumpReady(self.position(), prev, dx, dz, self.onGround())
                : edgeJumpLip(self.blockPosition(), self.position(), prev, next, dist));
        return true;
    }
    static boolean edgeJumpSprint(int dist, BlockPos prev, BlockPos next) {
        return dist >= 3 || next.getY() > prev.getY();
    }
    static boolean edgeJumpLip(BlockPos current, Vec3 position, BlockPos prev, BlockPos next, int dist) {
        double distance = position.subtract(prev.getBottomCenter()).horizontalDistance();
        boolean flatThree = dist == 3 && next.getY() == prev.getY();
        return next.getY() > prev.getY() && distance >= 0.05 - 1.0E-9
                || distance >= 0.32 - 1.0E-9 || !flatThree && !current.equals(prev);
    }
    /** Starts gliding only for a distant target with a usable chest elytra and open sky. */
    public static boolean tryStartElytra(CompanionPlayer self, LivingEntity target, double distance) {
        if (self.onGround() || self.isFallFlying() || self.isInWater()
                || AquaticContext.isTargetInWater(self.serverLevel(), target)) {
            return false;
        }
        if (!shouldGlide(distance, openSky(self, target), hasUsableElytra(self))) {
            return false;
        }
        self.startFallFlying();
        return true;
    }
    private static boolean openSky(CompanionPlayer self, LivingEntity target) {
        return self.serverLevel().canSeeSky(self.blockPosition())
                && self.serverLevel().canSeeSky(target.blockPosition());
    }
    private static boolean hasUsableElytra(CompanionPlayer self) {
        ItemStack stack = self.getItemBySlot(EquipmentSlot.CHEST);
        return stack.is(Items.ELYTRA) && ElytraItem.isFlyEnabled(stack);
    }
    static boolean shouldGlide(double distance, boolean openSky, boolean usableElytra) {
        return distance > ELYTRA_DISTANCE && openSky && usableElytra;
    }
}
