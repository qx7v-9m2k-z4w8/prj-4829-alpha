package com.povrax.aicompanion.navigation; import com.povrax.aicompanion.core.CompanionBlackboard; import com.povrax.aicompanion.core.CompanionDebugEvents; import com.povrax.aicompanion.core.CompanionModule; import com.povrax.aicompanion.core.CompanionPlayer; import com.povrax.aicompanion.core.CompanionStance; import com.povrax.aicompanion.navigation.aquatic.AquaticContext; import com.povrax.aicompanion.navigation.aquatic.AquaticMotionController; import com.povrax.aicompanion.navigation.aquatic.AquaticPoseAndTravel; import com.povrax.aicompanion.navigation.aquatic.AquaticRouteBridge; import com.povrax.aicompanion.navigation.terrain.TerrainRouteBridge; import com.povrax.aicompanion.navigation.terrain.TerrainMoveControl; import com.povrax.aicompanion.navigation.terrain.TerrainContext; import net.minecraft.core.BlockPos; import net.minecraft.server.level.ServerLevel; import net.minecraft.server.level.ServerPlayer; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.entity.Pose; import net.minecraft.world.phys.Vec3; import java.util.List; import java.util.UUID; import java.util.function.BooleanSupplier;
public class FollowModule implements CompanionModule {
    static final double NODE_APPROACH_DISTANCE = 1.10, PRE_JUMP_DISTANCE = 1.25;     static final int STUCK_THRESHOLD_TICKS = FollowRouteState.STUCK_THRESHOLD_TICKS, RECOVERY_DURATION_TICKS = FollowRouteState.RECOVERY_DURATION_TICKS;     private final TerrainRouteBridge terrainRoute = new TerrainRouteBridge(); private final AirControlController airControl = new AirControlController();     private final AquaticRouteBridge aquaticRoute = new AquaticRouteBridge(); private final FollowDoorController doorController = new FollowDoorController();     private final FollowRouteState routeState = new FollowRouteState(); private final FollowProximityController proximity = new FollowProximityController();     private List<BlockPos> route = List.of(); private int nodeIndex; private double previousNodeDistance = -1.0; private boolean wasInWater;     private LivingEntity waterTarget; private boolean waterTargetInWater, targetRawWater, targetWater;     private LivingEntity activeTarget;     private int waterDryTicks; private long waterTick = Long.MIN_VALUE;
    @Override public int priority() { return 10; }
    @Override public void tick(CompanionBlackboard board, CompanionPlayer self) { tickInternal(board, self, board.followTarget, false); }
    public void tickCombat(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) { tickInternal(board, self, target, true); }
    private void tickInternal(CompanionBlackboard board, CompanionPlayer self, LivingEntity target, boolean combat) { long perfStarted = System.nanoTime(); DebugLogger.begin(self); try {
        CompanionDebugEvents.heartbeat("FOLLOW_MODULE", "tick");
        if (!combat && board.followTarget != null && !board.sitting && !board.standingHold && board.combatTarget == null && board.forcedAttackTarget == null) { board.combatStand = false; board.busyWithCombat = false; }
        CompanionStance.sync(board, self); activeTarget = target;
        if (!combat) rebindOwner(board, self); board.aiControlledAscent = false; board.aiAscentDirection = Vec3.ZERO; board.aiAscentTarget = null;
        Vec3 targetPos = target == null ? null : target.position(); targetRawWater = AquaticMotionController.isTargetInWater(self.serverLevel(), target);
        targetWater = targetInWater(self, target, targetRawWater); boolean standingBefore = board.aiStandingUnderwater;
        if (board.isKnockbackActive()) {
            CompanionDebugEvents.transition("follow-main", "knockback", "reason=knockback");
            resetRoute(self); aquaticRoute.reset(self); waterTarget = null; waterTargetInWater = targetRawWater = targetWater = false; waterDryTicks = 0; waterTick = Long.MIN_VALUE; proximity.reset(); FollowTunnelController.reset(self);
            if (shouldResetSwimmingOnKnockback(self.isInWater())) AquaticPoseAndTravel.resetSwimming(self);
            AquaticPoseAndTravel.resetSurfacePose(self); airControl.cancel(board); clearInputs(self); return;
        }
        if (board.behavior.isLootSweepActive()) return;
        if (aquaticRoute.tick(board, self, target, targetPos)) {
            if (targetWater && !targetRawWater && standingBefore && AquaticContext.isAquatic(self) && !board.aiMagmaLock && !board.airSurfacing) { board.aiStandingUnderwater = true; board.aiSwimming = false; self.setSwimming(false); self.setPose(Pose.STANDING); self.setJumping(false); }
            CompanionDebugEvents.transition("follow-main", "aquatic", "reason=aquatic-route");
            airControl.cancel(board); resetRoute(self); proximity.reset(); FollowTunnelController.reset(self);
            wasInWater = AquaticContext.isAquatic(self); return;
        }
        if (wasInWater) { aquaticRoute.reset(self); wasInWater = false; }
        if (!canNavigate(board, self, target, combat)) { CompanionDebugEvents.transition("follow-main", "cancel", "reason=target"); cancel(self); return; }
        if (airControl.tick(board, self) && !self.onClimbable() && !board.aiShoreExitActive) {
            CompanionDebugEvents.transition("follow-main", "air-control", "reason=air");
            aquaticRoute.resetRoute(); TerrainMoveControl.resetStall(self); applyAirControl(self, board); AquaticPoseAndTravel.capIfNotSprinting(self); return;
        }
        double distance = self.position().distanceTo(targetPos);
        boolean inWater = AquaticContext.isAquatic(self) || board.aiShoreExitActive;
        if (beyondFollowRange(distance) && (!inWater || distance <= board.followDistance)) { CompanionDebugEvents.transition("follow-main", "range", "reason=range"); cancel(self); return; }
        boolean terrainJump = activeTerrainJump(self);
        boolean verticalMismatch = FollowRouteSafety.verticalMismatch(self.getY(), targetPos.y);
        if (verticalMismatch) proximity.reset();
        boolean proximityHold = !verticalMismatch && shouldHoldProximity(self.onGround(), terrainJump,
                () -> proximity.tick(self, targetPos, board.followDistance));
        if (proximityHold) {
            CompanionDebugEvents.transition("follow-main", "proximity", "reason=hold");
            FollowTunnelController.reset(self); resetRoute(self); AquaticPoseAndTravel.capIfNotSprinting(self); return;
        }
        if (target instanceof ServerPlayer player && FollowTraversal.tryStartElytra(self, player, distance)) {
            CompanionDebugEvents.transition("follow-main", "elytra", "reason=elytra");
            resetRoute(self); face(self, targetPos.subtract(self.position())); clearInputs(self); return;
        }
        tickRoute(board, self, target); if (shouldTrackStall(target != null, proximityHold)) TerrainMoveControl.trackStall(self, target.blockPosition(), route, nodeIndex, TerrainMoveControl.branch());
    } finally { DebugLogger.end(perfStarted); }
    }
    static boolean shouldHoldProximity(boolean onGround, boolean activeTerrainJump, BooleanSupplier hold) { return onGround && !activeTerrainJump && hold.getAsBoolean(); } static boolean shouldTrackStall(boolean following, boolean proximityHold) { return following && !proximityHold; }
    private boolean activeTerrainJump(CompanionPlayer self) {
        if (terrainRoute.isActiveGapEdge(route, nodeIndex)) return true;
        if (!terrainRoute.isFallback() || route == null || nodeIndex < 0 || nodeIndex >= route.size()) return false;
        BlockPos previous = nodeIndex > 0 ? route.get(nodeIndex - 1) : self.blockPosition(), next = route.get(nodeIndex);
        return TerrainRouteBridge.isGapEdge(next.getX() - previous.getX(), next.getZ() - previous.getZ()); }
    static boolean shouldUseWaterRoute(boolean inWater, BooleanSupplier shoreWater) { return AquaticContext.shouldUseWaterRoute(inWater, shoreWater); }
    private boolean targetInWater(CompanionPlayer self, LivingEntity target, boolean raw) {
        long tick = self.serverLevel().getServer().getTickCount();
        if (target != waterTarget || tick < waterTick) { waterTarget = target; waterTargetInWater = raw; waterDryTicks = 0; waterTick = tick; return raw; }
        if (raw) waterDryTicks = 0; else if (waterTargetInWater) waterDryTicks += (int) Math.max(0, Math.min(10, tick - waterTick));
        waterTargetInWater = AquaticMotionController.targetInWaterWithHysteresis(waterTargetInWater, raw, waterDryTicks); waterTick = tick; return waterTargetInWater; }
    private void tickRoute(CompanionBlackboard board, CompanionPlayer self, LivingEntity target) {
        boolean bobbingDry = targetWater && !targetRawWater && AquaticContext.isAquatic(self);
        if (!bobbingDry) {
            List<BlockPos> updated = terrainRoute.update(self, target);
            if (!updated.equals(route)) {
                BlockPos current = nodeIndex < route.size() ? route.get(nodeIndex) : null; route = updated;
                nodeIndex = current != null ? Math.max(0, route.indexOf(current)) : route.size() > 1 && route.get(0).equals(self.blockPosition()) && terrainRoute.isActiveGapEdge(route, 1) ? 1 : 0; previousNodeDistance = -1.0; resetStuck();
            }
        }
        if (ladderStep(self, route, nodeIndex)) { TerrainMoveControl.resetStall(self); CompanionDebugEvents.transition("follow-route", "ladder", "reason=ladder"); return; }
        boolean shore = HazardEvaluator.isNearWaterOrDrop(self);
        if (terrainRoute.tickEdge(self, route, nodeIndex)
                || terrainRoute.isFallback() && FollowTraversal.tickEdgeJump(self, route, nodeIndex)) {
            if (TerrainMoveControl.branch() == null) TerrainMoveControl.branch("terrainGap"); CompanionDebugEvents.transition("follow-route", "terrain-edge", "reason=terrain");
            airControl.cancel(board);
            return;
        }
        advanceNode(self, shore);
        doorController.tickRoute(self, route, nodeIndex);
        if (nodeIndex >= route.size()) {
            if (ladderEntry(self, target)) { TerrainMoveControl.branch("ladder"); CompanionDebugEvents.transition("follow-route", "ladder", "reason=ladder-entry"); airControl.cancel(board); return; }
            if (FollowRouteSafety.verticalMismatch(self.getY(), target.getY())) {
                FollowRouteSafety.tickVerticalFallback(self, target.position());
                CompanionDebugEvents.transition("follow-route", "vertical", "reason=target-height");
                return;
            }
            TerrainMoveControl.branch("routeEmpty"); CompanionDebugEvents.transition("follow-route", "exhausted", "reason=route-end");
            FollowTunnelController.update(self, null);
            if (FollowRouteState.shouldContinueRouteEnd(Math.hypot(target.getX() - self.getX(), target.getZ() - self.getZ()), board.followDistance)) { face(self, target.position().subtract(self.position())); walk(self, false, true); updateStuck(self); return; } clearInputs(self); resetStuck(); return;
        }
        BlockPos next = route.get(nodeIndex); boolean risingNodeHold = FollowRouteState.shouldHoldRisingNode(self.getY(), next.getY()); FollowTunnelController.update(self, next);
        Vec3 nextDelta = next.getBottomCenter().subtract(self.position()); double nextRise = TerrainMoveControl.surfaceRise(self, next);
        BlockPos previous = nodeIndex > 0 ? route.get(nodeIndex - 1) : self.blockPosition();
        int routeRise = next.getY() - previous.getY();
        boolean validGap = routeRise >= 0 && routeRise <= 1 && TerrainRouteBridge.isGapEdge(next.getX() - previous.getX(), next.getZ() - previous.getZ());
        double aheadRise = nodeIndex + 1 < route.size() ? TerrainMoveControl.surfaceRise(self, route.get(nodeIndex + 1)) : Double.NaN;
        boolean collisionJump = FollowTraversal.canJumpCollision(self, next, nextDelta);
        boolean lowCeiling = FollowJumpClearance.isCeilingGuardActive(self.serverLevel(), self.blockPosition(), next,
                self.getY(), collisionJump, nextDelta);
        BlockPos narrowTarget = FollowNarrowPassage.target(self, route, nodeIndex); boolean centerNext = FollowTunnelController.shouldCenterNext(self, self.blockPosition(), next); boolean narrow = narrowTarget != null || centerNext;
        boolean stairOrSlab = FollowTraversal.isStairOrSlab(self.serverLevel(), self.blockPosition()) || FollowTraversal.isStairOrSlab(self.serverLevel(), next); boolean centerNode = narrow || lowCeiling || stairOrSlab || shore;
        boolean edgeGuard = next.getY() <= self.getY() + 0.1 && HazardEvaluator.isNearDropEdge(self);
        boolean downhill = HazardEvaluator.isDownhillSlope(self, next), safeDownhill = downhill && !edgeGuard;
        boolean preJump = !downhill && nodeIndex + 1 < route.size() && FollowTraversal.shouldPreJump(route.get(nodeIndex + 1), self.position(), self.getY(), self.getY() + aheadRise) && !narrow && !lowCeiling
                && FollowJumpClearance.hasClearRisingAhead(self, route, nodeIndex, nodeIndex + 1);
        BlockPos steeringTarget = preJump ? (nodeIndex + 1 < route.size() ? route.get(nodeIndex + 1) : next) : centerNext ? next : narrowTarget != null ? narrowTarget : centerNode ? next : (route.size() > 1 ? next : FollowSteering.selectTarget(self, route, nodeIndex));
        if (FollowSteering.isBehindWithin(self.getDeltaMovement(), steeringTarget.getBottomCenter().subtract(self.position()), FollowSteering.BEHIND_TARGET_RADIUS)) steeringTarget = next;
        Vec3 delta = safeDownhill ? nextDelta : (centerNext ? next.getCenter() : steeringTarget.getBottomCenter()).subtract(self.position());
        double horizontal = delta.horizontalDistance(); double nextHorizontal = nextDelta.horizontalDistance(); Vec3 direction = safeDownhill ? new Vec3(delta.x, 0.0, delta.z) : centerNode ? delta : FollowSteering.separated(self, delta);
        boolean sharpTurn = !safeDownhill && horizontal > 0.1 && FollowSteering.isSharpTurn(FollowSteering.yaw(direction), self.getYRot()); float turnThrottle = sharpTurn ? FollowSteering.forwardThrottle(FollowSteering.yaw(direction), self.getYRot()) : 1.0F; face(self, safeDownhill ? nextDelta : direction, safeDownhill);
        double targetHorizontal = Math.hypot(target.getX() - self.getX(), target.getZ() - self.getZ());
        boolean risingAhead = !downhill && FollowJumpClearance.hasClearRisingAhead(self, route, nodeIndex); boolean currentJump = !downhill && FollowTraversal.shouldJump(self.getY(), self.getY() + nextRise, nextHorizontal, targetHorizontal, board.followDistance, self.onGround(), collisionJump) && !narrow && !lowCeiling;
        boolean preContactStepJump = !downhill && FollowTraversal.canPreContactStepJump(self, steeringTarget.getBottomCenter().subtract(self.position())); boolean forcedRisingStep = !downhill && shouldForceRisingStep(preContactStepJump, self.getY(), self.getY() + nextRise, nextHorizontal);
        double jumpRise = preJump ? Math.max(nextRise, aheadRise) : nextRise;
        boolean jump = TerrainMoveControl.canJump(allowJump(downhill, !bobbingDry && (currentJump || risingAhead || preJump || forcedRisingStep)
                && !edgeGuard && (collisionJump || preJump || forcedRisingStep || FollowTraversal.stairJumpAllowed(stairOrSlab, self.getY(), self.getY() + nextRise))),
                TerrainMoveControl.hasSolidStepOrCollision(self, next) || TerrainMoveControl.hasSolidStepOrCollision(self, steeringTarget), jumpRise, validGap);
        if (routeState.isRecovering()) {
            TerrainMoveControl.branch("recovery"); CompanionDebugEvents.transition("follow-route", "recovery", "reason=recovery");
            if (FollowRouteState.shouldRecoverForward(HazardEvaluator.isNearDropEdge(self), stairOrSlab, collisionJump)) {
                recoverForward(self, next, allowJump(downhill, true), safeDownhill);
            } else {
                recover(self, delta, jump, safeDownhill);
            }
            return;
        }
        if (jump && !board.airLocked) {
            airControl.lock(board, new Vec3(delta.x, 0.0, delta.z));
        }
        boolean continuousSprint = FollowRouteState.shouldContinuousSprint(targetHorizontal, FollowSteering.yawError(FollowSteering.yaw(direction), self.getYRot()), nextRise, self.onGround(), self.isInWater(), self.horizontalCollision, stairOrSlab);
        boolean sprint = !FollowTraversal.isNearTarget(targetHorizontal, board.followDistance) && (continuousSprint || shouldSprint(targetHorizontal, self.onGround(), self.isInWater(), self.horizontalCollision,
                        next.getY() - self.getY(), board.followDistance + FollowTraversal.NEAR_TARGET_MARGIN))
                && (!risingNodeHold || continuousSprint) && !sharpTurn && !edgeGuard && (!downhill || continuousSprint) && !narrow && !lowCeiling
                && (continuousSprint || (!FollowRouteState.hasHeightChangeInNextTwoNodes(route, nodeIndex, self.getY())
                && (!stairOrSlab || earlyJumpMomentum(jump, preJump || forcedRisingStep, horizontal, edgeGuard || downhill || narrow || lowCeiling))));
        TerrainMoveControl.branch("followWalk"); walk(self, jump, sprint, turnThrottle); updateStuck(self);
    }
    static boolean shouldStartLadderEntry(boolean routeEmpty, double goalY, double selfY) { return routeEmpty && Double.isFinite(goalY) && Double.isFinite(selfY) && goalY > selfY + 0.5; }
    static boolean shouldExitLadderTop(boolean ladderHeadPresent, boolean walkableExit, double selfY) { return !ladderHeadPresent && walkableExit && Double.isFinite(selfY) && Math.abs(selfY - 68.7) <= 0.75; }
    private boolean ladderEntry(CompanionPlayer self, LivingEntity target) {
        if (target == null || !shouldStartLadderEntry(nodeIndex >= route.size(), target.getY(), self.getY())) return false;
        BlockPos feet = self.blockPosition();
        for (BlockPos ladder : new BlockPos[]{feet.east(), feet.west(), feet.north(), feet.south()}) {
            if (FollowLadderGraph.climbable(self.serverLevel(), ladder)) { ladderInput(self, ladder.getBottomCenter().subtract(self.position())); return true; }
            if (FollowLadderGraph.climbable(self.serverLevel(), ladder.above())) { ladderInput(self, ladder.above().getBottomCenter().subtract(self.position())); return true; }
        }
        return false;
    }
    private boolean ladderTopExit(CompanionPlayer self, BlockPos next) {
        TerrainContext.Access access = new TerrainContext(self).access(); boolean headPresent = FollowLadderGraph.climbable(self.serverLevel(), next.above());
        for (BlockPos exit : new BlockPos[]{next, next.east(), next.west(), next.north(), next.south()}) {
            Vec3 direction = exit.getBottomCenter().subtract(self.position());
            if (direction.horizontalDistance() > 0.1 && walkableLadderExit(access, exit) && shouldExitLadderTop(headPresent, true, self.getY())) { ladderInput(self, direction); return true; }
        }
        return false;
    }
    private static boolean walkableLadderExit(TerrainContext.Access access, BlockPos pos) { return TerrainContext.canStand(access, pos) || TerrainContext.canStand(access, pos.above()); }
    static void ladderInput(CompanionPlayer self, Vec3 direction) { FollowRotation.faceNode(self, direction); self.zza = 0.98F; self.xxa = 0.0F; self.yya = 0.0F; self.setJumping(true); self.setSprinting(false); }
    private boolean ladderStep(CompanionPlayer self, List<BlockPos> route, int index) {
        if (index >= route.size()) return false;
        BlockPos next = route.get(index);
        BlockPos previous = index == 0 ? self.blockPosition() : route.get(index - 1); boolean ladderRoute = FollowLadderGraph.isLadderStep(self.serverLevel(), previous, next) || self.onClimbable();
        if (!ladderRoute) return false;
        if (ladderTopExit(self, next)) { airControl.cancel(self.getBlackboard()); return true; }
        boolean topExit = FollowLadderGraph.isLadderTopExit(self.onClimbable(), FollowLadderGraph.climbable(self.serverLevel(), next), next.getY(), self.getY());
        Vec3 delta = FollowLadderGraph.ladderDirection(next, self.position(), topExit); double ladderCenterDistance = next.getBottomCenter().subtract(self.position()).horizontalDistance();
        if (topExit ? (ladderCenterDistance <= 0.45 && self.getY() >= next.getY() - 0.05) : delta.length() <= NODE_APPROACH_DISTANCE) { if (!FollowRouteState.shouldHoldRisingNode(self.getY(), next.getY())) nodeIndex++; previousNodeDistance = -1.0; return false; }
        for (BlockPos trapdoor : FollowLadderSearch.trapdoorPositions(next)) doorController.tickTrapdoorAt(self, trapdoor);
        if (next.getY() < self.getY() - 0.1 && self.onClimbable()) { self.setDeltaMovement(FollowLadderDescent.controlledVelocity(delta)); self.resetFallDistance(); descend(self, delta); }
        else if (next.getY() > self.getY() + 0.1 || self.onClimbable()) { climb(self, next); } else { move(self, delta, false); }
        airControl.cancel(self.getBlackboard()); return true;
    }
    private void advanceNode(CompanionPlayer self, boolean shore) {
        if (terrainRoute.isActiveGapEdge(route, nodeIndex) && (self.onGround() && !self.blockPosition().equals(route.get(nodeIndex)) || !self.onGround() && self.blockPosition().equals(route.get(nodeIndex - 1)))) return;
        double approach = shore ? 0.55 : NODE_APPROACH_DISTANCE; boolean allowProjection = !shore && !terrainRoute.isActiveGapEdge(route, nodeIndex);
        while (nodeIndex < route.size()) {
            BlockPos current = route.get(nodeIndex); Vec3 toCurrent = current.getBottomCenter().subtract(self.position());
            Vec3 toNext = nodeIndex + 1 < route.size() ? route.get(nodeIndex + 1).getBottomCenter().subtract(self.position()) : Vec3.ZERO;
            double distance = FollowRouteState.isDownhillNode(self.getY(), current.getY()) ? toCurrent.horizontalDistance() : FollowRouteState.nodeDistance(toCurrent);
            if (allowProjection && FollowRouteState.shouldAdvancePassedNodeImmediate(nodeIndex, route.size(), self.getDeltaMovement(), toCurrent)) { nodeIndex++; previousNodeDistance = -1.0; continue; }
            if (!FollowRouteState.shouldAdvanceLandNode(nodeIndex, route.size(), toCurrent, toNext, previousNodeDistance, approach, self.getY(), current.getY())) { previousNodeDistance = distance; return; }
            nodeIndex++; previousNodeDistance = -1.0;
        }
    }
    private void updateStuck(CompanionPlayer self) { routeState.updateStuck(self.position()); }
    private void recoverForward(CompanionPlayer self, BlockPos next, boolean jump, boolean downhill) {
        Vec3 delta = next.getBottomCenter().subtract(self.position()); face(self, delta, downhill); walk(self, jump, false);
        if (!FollowRouteState.shouldHoldRisingNode(self.getY(), next.getY()) && routeState.updateForwardRecoveryStuck(self.position())) {
            if (nodeIndex + 1 < route.size()) { nodeIndex++; previousNodeDistance = -1.0; routeState.clearRecovery(); } else resetRoute(self);
        } else if (routeState.tickRecovery()) resetRoute(self);
    }
    private void recover(CompanionPlayer self, Vec3 delta, boolean jump, boolean downhill) {
        face(self, delta, downhill);
        self.zza = -1.0F;
        self.xxa = 0.0F;
        self.yya = 0.0F;
        self.setJumping(AquaticPoseAndTravel.allowWaterJump(self, jump));
        self.setSprinting(false);
        if (routeState.tickRecovery()) {
            resetRoute(self);
        }
    }
    private void resetRoute(CompanionPlayer self) {
        TerrainMoveControl.resetStall(self); terrainRoute.cancel(); route = List.of(); nodeIndex = 0; previousNodeDistance = -1.0; routeState.reset();
    }
    private void resetStuck() { routeState.resetStuck(); }
    private void cancel(CompanionPlayer self) { resetRoute(self); aquaticRoute.reset(self); waterTarget = null; waterTargetInWater = targetRawWater = targetWater = false; waterDryTicks = 0; waterTick = Long.MIN_VALUE; proximity.reset(); FollowTunnelController.reset(self); airControl.cancel(self.getBlackboard()); clearInputs(self); AquaticPoseAndTravel.capIfNotSprinting(self); TerrainMoveControl.resetStall(self); }
    /** The only input writer shared with lifecycle and knockback code. */
    public static void clearInputs(CompanionPlayer self) {
        self.zza = 0.0F; self.xxa = 0.0F; self.yya = 0.0F; self.setJumping(false); self.setSprinting(false); self.setShiftKeyDown(false);
    }
    public static void yieldInputs(CompanionPlayer self) { self.zza = 0.0F; self.xxa = 0.0F; }
    public static void afterTravel(CompanionPlayer self, boolean jumping, boolean knockback) { if (self.horizontalCollision && (knockback || !jumping)) self.setSprinting(false); AquaticPoseAndTravel.capIfNotSprinting(self); }
    static void move(CompanionPlayer self, Vec3 direction, boolean jump) { face(self, direction); walk(self, jump, false); }
    static void climb(CompanionPlayer self, BlockPos ladderPos) {
        Vec3 center = new Vec3(ladderPos.getX() + 0.5, self.getY(), ladderPos.getZ() + 0.5), delta = center.subtract(self.position());
        Vec3 velocity = self.getDeltaMovement(); self.setDeltaMovement(new Vec3(delta.x * 0.2, velocity.y, delta.z * 0.2)); move(self, delta, true);
    }
    static void descend(CompanionPlayer self, Vec3 direction) {
        face(self, direction);
        self.zza = 0.0F; self.xxa = 0.0F; self.yya = 0.0F; self.setJumping(false); self.setSprinting(false);
    }
    static boolean shouldForceRisingStep(boolean preContactStepJump, double selfY, double nextY, double nextHorizontal) { return preContactStepJump || nextY > selfY + TerrainMoveControl.AUTO_STEP_HEIGHT && nextHorizontal <= 1.35; }
    static boolean earlyJumpMomentum(boolean jump, boolean early, double horizontal, boolean guarded) { return jump && early && horizontal > 0.1 && !guarded; }
    static boolean allowJump(boolean downhill, boolean requested) { return !downhill && requested; }
    public static void walk(CompanionPlayer self, boolean jump, boolean sprint) { walk(self, jump, sprint, 1.0F); }
    public static void walk(CompanionPlayer self, boolean jump, boolean sprint, float throttle) { CompanionBlackboard board=self.getBlackboard(); boolean boost=false; if (board.isFollowing() && !board.behavior.isLootSweepActive() && self.serverLevel().getServer().getTickCount()%20==0) { LivingEntity target=board.followTarget; Vec3 delta=target.position().subtract(self.position()); TerrainContext.Access access=new TerrainContext(self).access(); Vec3 flatDirection=new Vec3(delta.x,0.0,delta.z); int flatBlocks=0, headroom=0; if (flatDirection.horizontalDistanceSqr()>1.0E-6) { flatDirection=flatDirection.normalize(); for(int i=1;i<=3;i++){ BlockPos p=BlockPos.containing(self.position().add(flatDirection.scale(i))); if(p.getY()==self.blockPosition().getY() && TerrainContext.canStand(access,p)) flatBlocks++; } } for(int i=1;i<=3;i++){ if(access.clearAt(self.blockPosition().above(i))) headroom++; } double yawError=FollowSteering.yawError(FollowSteering.yaw(delta),self.getYRot()); boost=FollowJumpSprintPolicy.shouldBoost(board.behavior.followJumpSprint,delta.horizontalDistance(),yawError,flatBlocks,headroom,self.onGround(),self.isInWater(),self.horizontalCollision); } boolean sprinting=AquaticPoseAndTravel.allowSprint(self,sprint||boost); self.setSprinting(sprinting); self.zza=AquaticContext.isAquatic(self)?AquaticPoseAndTravel.forwardThrottle(self.isSprinting()):sprinting?1.0F:throttle; self.xxa=0.0F; self.yya=0.0F; self.setJumping(AquaticPoseAndTravel.allowWaterJump(self,jump||boost)); }
    private static void applyAirControl(CompanionPlayer self, CompanionBlackboard board) { FollowRotation.faceAirControl(self, board.airLockedYaw); self.zza = AquaticContext.isAquatic(self) ? AquaticPoseAndTravel.forwardThrottle(false) : 1.0F; self.xxa = 0.0F; self.yya = 0.0F; self.setJumping(false); self.setSprinting(false); }
    public static void face(CompanionPlayer self, Vec3 delta) { face(self, delta, false); }
    static void face(CompanionPlayer self, Vec3 delta, boolean downhill) { if (downhill) { FollowRotation.faceDownhill(self, delta); return; } double horizontal = Math.hypot(delta.x, delta.z); if (horizontal > 0.1) FollowRotation.faceTarget(self, delta.x, delta.y, delta.z, horizontal); }
    static boolean shouldResetSwimmingOnKnockback(boolean inWater) { return !inWater; }
    static boolean shouldSprint(double horizontalDistance, boolean onGround, boolean inWater, boolean horizontalCollision, double verticalDifference, double threshold) { return horizontalDistance > threshold && onGround && !inWater && !horizontalCollision && Math.abs(verticalDifference) <= 0.1; }
    static boolean beyondFollowRange(double distance) { return !Double.isFinite(distance) || distance > FollowRangePolicy.MAX_RANGE; }
    private static boolean canNavigate(CompanionBlackboard board, CompanionPlayer self, LivingEntity target, boolean combat) {
        if (target == null || !target.isAlive() || target.isRemoved() || target.level() != self.level()) return false;
        if (target instanceof ServerPlayer player && player.hasDisconnected()) return false;
        return combat ? board.busyWithCombat && board.combatTarget == target : board.isFollowing();
    }
    private static void rebindOwner(CompanionBlackboard board, CompanionPlayer self) {
        UUID ownerUuid = self.getOwner();
        if (ownerUuid == null || self.getServer() == null) return;
        ServerPlayer owner = self.getServer().getPlayerList().getPlayer(ownerUuid);
        if (owner != null) board.followTarget = owner;
        else if (board.followTarget != null && !ownerUuid.equals(board.followTarget.getUUID())) board.followTarget = null;
    }
}
