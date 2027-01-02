package com.povrax.aicompanion.navigation.terrain;
import com.povrax.aicompanion.core.CompanionDebugEvents; import com.povrax.aicompanion.navigation.DebugLogger;
import com.povrax.aicompanion.core.CompanionPlayer;
import com.povrax.aicompanion.navigation.FollowModule;
import net.minecraft.core.BlockPos; import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.phys.Vec3;
import java.util.HashMap; import java.util.List; import java.util.Map; import java.util.UUID;
/** Gap-edge movement policy kept separate from route selection and replanning. */
public final class TerrainMoveControl {
    public static final double TAKEOFF_SPRINT_DISTANCE = 0.9, GAP_JUMP_DISTANCE = 1.25;
    public static final double AUTO_STEP_HEIGHT = TerrainSurfacePolicy.AUTO_STEP_HEIGHT, MAX_JUMP_RISE = TerrainSurfacePolicy.MAX_JUMP_RISE;
    public static final double LANDING_CENTER_DISTANCE = 0.45;
    public static final double LANDING_Y_TOLERANCE = 0.15, TARGET_BOB_BAND = 0.55;
    public static final float WALL_SLIDE_THROTTLE = 0.85F, STAIR_LANDING_THROTTLE = 0.98F;
    private static final double STALL_SPEED_SQR = 0.025, FORWARD_PROGRESS_STALL = 0.04;
    private static final ThreadLocal<String> BRANCH = new ThreadLocal<>();
    private static final Map<UUID, StallWindow> STALLS = new HashMap<>();
    private TerrainMoveControl() {}
    public static boolean shouldEarlyJump(int dx, int dy, int dz, double rise, double edgeDistance) { if (!Double.isFinite(edgeDistance) || edgeDistance < 0.0 || edgeDistance > TerrainSurfacePolicy.EARLY_JUMP_LOOKAHEAD || dx == 0 && dz == 0) return false; if (TerrainRouteBridge.isGapEdge(dx, dz)) { int gap = TerrainRouteBridge.gapSize(dx, dz); return dy >= 0 && dy <= 1 && Double.isFinite(rise) && rise >= 0.0 && rise <= MAX_JUMP_RISE && (gap == 1 ? edgeDistance <= 0.45 : edgeDistance <= GAP_JUMP_DISTANCE); } return dy >= 0 && TerrainSurfacePolicy.isEarlyJump(rise, edgeDistance); }
    public static boolean isAutoStep(double rise) { return TerrainSurfacePolicy.isAutoStep(rise); }
    public static boolean shouldJumpForRise(double rise, boolean validGap) { return TerrainSurfacePolicy.isJumpableRise(rise, validGap); }
    public static double surfaceRise(CompanionPlayer self, BlockPos next) { if (self == null || next == null) return Double.NaN; return TerrainContext.surfaceYAt(new TerrainContext(self).access(), next) - self.getY(); }
    public static void branch(String value) { if (value == null) BRANCH.remove(); else BRANCH.set(value); }
    public static String branch() { return BRANCH.get(); }
    public static void resetStall(CompanionPlayer self) { if (self != null) STALLS.remove(self.getUUID()); BRANCH.remove(); }
    /** Ordinary step jumps need block-backed evidence; gap takeoff keeps its separate policy. */
    public static boolean canJump(boolean requested, boolean solidStep) { return requested && solidStep; }
    public static boolean canJump(boolean requested, boolean solidStep, double rise, boolean validGap) { return requested && solidStep && shouldJumpForRise(rise, validGap); }
    public static boolean shouldWallSlide(boolean horizontalCollision, boolean canJump, boolean stalled) { return horizontalCollision && !canJump && stalled; }
    public static float wallSlideX(boolean leftOpen, boolean rightOpen) { return leftOpen ? WALL_SLIDE_THROTTLE : rightOpen ? -WALL_SLIDE_THROTTLE : 0.0F; }
    public static float stairLandingThrottle(boolean stairRise, boolean grounded) { return stairRise && grounded ? STAIR_LANDING_THROTTLE : 1.0F; }
    public static boolean shouldIgnoreVerticalBobbing(double previousY, double currentY) {
        return Double.isFinite(previousY) && Double.isFinite(currentY) && Math.abs(currentY - previousY) <= TARGET_BOB_BAND;
    }
    /** Only same-level targets can be bobbing; a one-block rise remains a real elevation change. */
    public static boolean isVerticalBobbingStep(double selfY, BlockPos current, BlockPos next) {
        return current != null && next != null && next.getY() == current.getY()
                && shouldIgnoreVerticalBobbing(selfY, next.getBottomCenter().y);
    }
    public static boolean hasSolidStepOrCollision(CompanionPlayer self, BlockPos next) {
        if (self == null) return false;
        BlockPos current = self.blockPosition(); TerrainContext.Access access = new TerrainContext(self).access();
        if (next != null && isVerticalBobbingStep(self.getY(), current, next)
                && !TerrainContext.isStairTransition(access, current, next)) return false;
        return hasSolidStepOrCollision(access, current, next);
    }
    static boolean hasSolidStepOrCollision(TerrainContext.Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null) return false;
        int dx = next.getX() - current.getX(), dz = next.getZ() - current.getZ();
        if (Math.abs(dx) == 1 && Math.abs(dz) == 1 && !TerrainContext.canDiagonalStep(access, current, next)) return false;
        if (TerrainContext.isStairTransition(access, current, next)) return TerrainContext.canStep(access, current, next);
        if (next.getY() == current.getY() + 1 && Math.abs(dx) + Math.abs(dz) == 1
                && isStairSupport(access, next.below())) return isConsecutiveStairRise(access, current, next);
        if (next.getY() > current.getY() && TerrainContext.canWalkOn(access, next.below())
                && TerrainContext.canWalkThrough(access, next) && TerrainContext.canWalkThrough(access, next.above())
                && access.noCollision(TerrainContext.bodyBox(next))) return true;
        return access.isLoaded(next) && access.stateAt(next) != null && !access.clearAt(next);
    }
    /** A cardinal stair/platform step is safe only when the shared step and headroom checks pass. */
    public static boolean isStairStep(TerrainContext.Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null) return false;
        int dx = next.getX() - current.getX(), dy = next.getY() - current.getY(), dz = next.getZ() - current.getZ();
        return Math.abs(dx) + Math.abs(dz) == 1 && Math.abs(dy) <= 1
                && (isStairSupport(access, next.below()) || TerrainContext.isStairTransition(access, current, next))
                && TerrainContext.canStep(access, current, next);
    }
    /** A stair hop is limited to one cardinal rise and must have takeoff/landing headroom. */
    public static boolean isConsecutiveStairRise(TerrainContext.Access access, BlockPos current, BlockPos next) {
        if (access == null || current == null || next == null) return false;
        int dx = next.getX() - current.getX(), dz = next.getZ() - current.getZ();
        return next.getY() == current.getY() + 1 && Math.abs(dx) + Math.abs(dz) == 1
                && isStairSupport(access, next.below()) && TerrainContext.canWalkOn(access, current.below())
                && TerrainContext.bodyClear(access, current) && TerrainContext.bodyClear(access, next)
                && TerrainContext.bodyClear(access, current.above(2)) && TerrainContext.bodyClear(access, next.above(2))
                && access.noCollision(TerrainContext.bodyBox(next)) && access.noCollision(TerrainContext.bodyBox(next.above()));
    }
    private static boolean isStairSupport(TerrainContext.Access access, BlockPos pos) {
        return access != null && pos != null && access.isLoaded(pos) && access.stateAt(pos) != null
                && access.stateAt(pos).getBlock() instanceof StairBlock && TerrainContext.canWalkOn(access, pos);
    }
    /** Long gaps retain their sprint policy; short gaps sprint in the takeoff window and in air. */
    public static boolean shouldSprintGap(int dx, int dz, boolean airborne, double takeoffDistance) {
        return shouldSprintGap(dx, dz, airborne, takeoffDistance, false);
    }

    public static boolean shouldSprintGap(int dx, int dz, boolean airborne, double takeoffDistance, boolean takeOff) {
        if (TerrainAStarPathfinder.isRejectedGap(dx, dz) || !TerrainRouteBridge.isGapEdge(dx, dz)) return false;
        boolean approach = Double.isFinite(takeoffDistance) && takeoffDistance >= 0.0
                && takeoffDistance <= TAKEOFF_SPRINT_DISTANCE;
        return takeOff || airborne || TerrainRouteBridge.edgeSprint(dx, dz) || approach;
    }

    /** Distance to the leading edge; positions beyond the takeoff edge are not approach candidates. */
    public static double distanceToTakeoffEdge(Vec3 position, BlockPos previous, int dx, int dz) {
        if (position == null || previous == null || dx == 0 && dz == 0) return Double.NaN;
        double scale = 0.5 / Math.max(Math.abs(dx), Math.abs(dz)), edgeX = dx * scale, edgeZ = dz * scale;
        Vec3 center = previous.getBottomCenter(); double rx = position.x - center.x, rz = position.z - center.z;
        double along = rx * edgeX + rz * edgeZ, edgeLengthSqr = edgeX * edgeX + edgeZ * edgeZ;
        return along > edgeLengthSqr + 1.0E-9 ? Double.NaN : Math.hypot(rx - edgeX, rz - edgeZ);
    }

    public static boolean shouldGapJump(Vec3 position, BlockPos previous, int dx, double dy, int dz, boolean grounded) {
        double distance = distanceToTakeoffEdge(position, previous, dx, dz);
        return grounded && dy >= 0.0 && dy <= MAX_JUMP_RISE && TerrainRouteBridge.gapSize(dx, dz) >= 2
                && TerrainRouteBridge.isGapEdge(dx, dz) && Double.isFinite(distance) && distance <= GAP_JUMP_DISTANCE;
    }

    public static float gapForward(int dx, int dz, boolean takeOff) {
        return TerrainRouteBridge.gapSize(dx, dz) >= 2 ? 1.0F : TerrainRouteBridge.gapThrottle(dx, dz, takeOff);
    }

    /** Damping is restricted to the landing-center volume, never to the gap interior. */
    public static boolean shouldDampLanding(Vec3 position, BlockPos landing) {
        if (position == null || landing == null) return false;
        double dx = position.x - landing.getCenter().x, dz = position.z - landing.getCenter().z;
        return dx * dx + dz * dz <= LANDING_CENTER_DISTANCE * LANDING_CENTER_DISTANCE
                && position.y >= landing.getY() - LANDING_Y_TOLERANCE;
    }

    public static boolean tickEdge(CompanionPlayer self, List<BlockPos> route, int index, boolean fallbackMode) {
        branch(null);
        if (fallbackMode || self.isInWater() || route == null || index < 0 || index >= route.size()) return false;
        BlockPos prev = index > 0 ? route.get(index - 1) : self.blockPosition();
        BlockPos next = route.get(index);
        int dx = next.getX() - prev.getX(), dy = next.getY() - prev.getY();
        int dz = next.getZ() - prev.getZ(); TerrainContext.Access access = new TerrainContext(self).access();
        double surfaceRise = TerrainContext.surfaceYAt(access, next) - self.getY();
        Vec3 delta = next.getBottomCenter().subtract(self.position());
        if (stairStep(self, prev, next, access)) { branch("stairStep"); return true; }
        if (wallSlide(self, prev, next, delta, access)) { branch("wallSlide"); return true; }
        if (dy < 0 || TerrainAStarPathfinder.isRejectedGap(dx, dz) || !TerrainRouteBridge.isGapEdge(dx, dz)
                || TerrainRouteBridge.isStepUp(dx, dy, dz)) return false;
        boolean longGap = TerrainRouteBridge.gapSize(dx, dz) >= 2; double edgeDistance = distanceToTakeoffEdge(self.position(), prev, dx, dz);
        CompanionDebugEvents.heartbeat("TERRAIN_GAP", "index=" + index + " delta=" + dx + "," + dy + "," + dz + " gapDistance=" + TerrainRouteBridge.gapSize(dx, dz));
        boolean grounded = self.onGround();
        if (grounded && self.blockPosition().equals(next)) return false;
        branch("terrainGap"); FollowModule.face(self, delta);
        if (!grounded && shouldDampLanding(self.position(), next)) return dampLanding(self);
        double takeoffDistance = self.position().subtract(prev.getBottomCenter()).horizontalDistance();
        boolean stairTransition = TerrainContext.isStairTransition(access, prev, next);
        boolean bobbing = !longGap && isVerticalBobbingStep(self.position().y, prev, next) && !stairTransition;
        boolean jump = grounded && !bobbing && (shouldEarlyJump(dx, dy, dz, surfaceRise, edgeDistance) || longGap && dy <= 1 && shouldGapJump(self.position(), prev, dx, surfaceRise, dz, grounded) || !longGap && TerrainRouteBridge.shouldTakeOff(self.position(), prev, dx, dz));
        boolean sprint = shouldSprintGap(dx, dz, !grounded, takeoffDistance, jump);
        float approach = gapForward(dx, dz, false), takeoff = gapForward(dx, dz, true);
        if (!self.blockPosition().equals(prev)
                && TerrainRouteBridge.shouldSuppressGapInput(self.blockPosition(), prev, dx, dy, dz)) {
            FollowModule.walk(self, jump, sprint, !grounded ? takeoff : approach);
            return true;
        }
        if (!grounded) {
            FollowModule.walk(self, false, sprint, takeoff);
            return true;
        }
        FollowModule.walk(self, jump, sprint, jump ? takeoff : approach);
        return true;
    }

    private static boolean stairStep(CompanionPlayer self, BlockPos prev, BlockPos next, TerrainContext.Access access) {
        int dy = next.getY() - prev.getY();
        if (self.blockPosition().equals(next) || !isStairStep(access, prev, next)
                || dy >= 0 && !self.onGround()) return false;
        // Entering the next block releases this early return so FollowModule can advance normally.
        Vec3 delta = next.getCenter().subtract(self.position());
        FollowModule.face(self, delta);
        float throttle = dy == 1 ? stairLandingThrottle(true, self.onGround()) : STAIR_LANDING_THROTTLE;
        FollowModule.walk(self, false, false, throttle);
        return true;
    }

    private static boolean wallSlide(CompanionPlayer self, BlockPos prev, BlockPos next, Vec3 delta, TerrainContext.Access access) {
        int dx = next.getX() - prev.getX(), dy = next.getY() - prev.getY(), dz = next.getZ() - prev.getZ();
        if (dy < 0 || dx == 0 && dz == 0 || TerrainRouteBridge.isGapEdge(dx, dz) || self.blockPosition().equals(next)) return false;
        Vec3 direction = new Vec3(delta.x, 0.0, delta.z);
        if (direction.lengthSqr() < 1.0E-6) return false;
        direction = direction.normalize();
        double rise = TerrainContext.surfaceRise(access, prev, next);
        boolean jump = canJump(dy > 0, TerrainContext.canStep(access, prev, next), rise, false);
        if (!shouldWallSlide(self.horizontalCollision, jump, isStalled(self, direction))) return false;
        Vec3 left = new Vec3(direction.z, 0.0, -direction.x);
        float xxa = wallSlideX(sideOpen(self, left), sideOpen(self, left.scale(-1.0)));
        if (xxa == 0.0F) return false;
        FollowModule.face(self, delta); self.zza = 0.0F; self.xxa = xxa; self.yya = 0.0F;
        self.setJumping(false); self.setSprinting(false); return true;
    }

    static boolean isStalled(double speedSquared, double forwardProgress) {
        return Double.isFinite(speedSquared) && Double.isFinite(forwardProgress)
                && speedSquared <= STALL_SPEED_SQR && forwardProgress < FORWARD_PROGRESS_STALL;
    }
    private static boolean isStalled(CompanionPlayer self, Vec3 direction) {
        Vec3 velocity = self.getDeltaMovement();
        return isStalled(velocity.horizontalDistanceSqr(), velocity.x * direction.x + velocity.z * direction.z);
    }

    private static boolean sideOpen(CompanionPlayer self, Vec3 direction) {
        Vec3 offset = direction.scale(WALL_SLIDE_THROTTLE);
        return self.serverLevel().noCollision(self.getBoundingBox().move(offset.x, offset.y, offset.z));
    }

    /** Five consecutive observations with less than 0.05 blocks of displacement; emits at most once per 10 ticks. */
    public static final class StallWindow {
        private Vec3 anchor;
        private long previousTick = Long.MIN_VALUE, lastEmit = Long.MIN_VALUE;
        private int ticks;
        public boolean observe(long tick, Vec3 pos) {
            if (pos == null) { anchor = null; previousTick = Long.MIN_VALUE; ticks = 0; return false; }
            if (tick == previousTick) return false;
            if (anchor == null || tick != previousTick + 1) { anchor = pos; previousTick = tick; ticks = 1; return false; }
            double distance = pos.distanceToSqr(anchor);
            if (!Double.isFinite(distance) || distance >= 0.0025) { anchor = pos; previousTick = tick; ticks = 1; return false; }
            ticks++; previousTick = tick;
            if (ticks < 5 || lastEmit != Long.MIN_VALUE && tick - lastEmit < 10) return false;
            lastEmit = tick; anchor = pos; previousTick = tick; ticks = 1;
            return true;
        }
    }

    public static void trackStall(CompanionPlayer self, BlockPos goal, List<BlockPos> route, int index, String branch) {
        if (self == null || goal == null || branch == null) return;
        StallWindow window = STALLS.computeIfAbsent(self.getUUID(), key -> new StallWindow());
        if (window.observe(self.serverLevel().getServer().getTickCount(), self.position())) emitStall(self, goal, route, index, branch);
    }

    private static void emitStall(CompanionPlayer self, BlockPos goal, List<BlockPos> route, int index, String branch) {
        BlockPos next = route != null && index >= 0 && index < route.size() ? route.get(index) : null;
        BlockPos current = self.blockPosition();
        BlockPos front = next == null ? current : current.offset(Integer.signum(next.getX() - current.getX()), 0, Integer.signum(next.getZ() - current.getZ()));
        DebugLogger.stallXray(new DebugLogger.StallXray(self.getUUID().toString(), self.position(), next, goal, branch,
                blockId(self, front), blockId(self, current.below()), blockId(self, current.above()), self.horizontalCollision,
                self.onGround(), self.zza, self.xxa, self.companionJumping(), self.isSprinting()));
    }

    private static String blockId(CompanionPlayer self, BlockPos pos) {
        return self.serverLevel().isLoaded(pos) ? BuiltInRegistries.BLOCK.getKey(self.serverLevel().getBlockState(pos).getBlock()).toString() : "unloaded";
    }

    private static boolean dampLanding(CompanionPlayer self) {
        Vec3 before = self.getDeltaMovement();
        self.setDeltaMovement(TerrainRouteBridge.dampedLandingVelocity(before));
        CompanionDebugEvents.trace("GAP_DAMPING", "before=" + before + " after=" + self.getDeltaMovement());
        self.zza = 0.25F;
        self.xxa = 0.0F;
        self.yya = 0.0F;
        self.setJumping(false);
        self.setSprinting(false);
        return true;
    }
}
