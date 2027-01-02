package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionManager;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Pure steering decisions plus the world collision checks used by FollowModule. */
final class FollowSteering {
    static final double LOOK_AHEAD_DISTANCE = 3.0;
    static final double SAME_PLANE_TOLERANCE = 0.1;
    static final double SHARP_TURN_DEGREES = 45.0;
    static final double BEHIND_TARGET_RADIUS = 1.2;
    static final double TURN_DAMPING = 0.65;

    private FollowSteering() {
    }

    /** Select the clean same-plane node nearest the three-block pursuit lookahead. */
    static BlockPos selectTarget(CompanionPlayer self, List<BlockPos> route, int nodeIndex) {
        return selectTarget(self.position(), route, nodeIndex, self.getY(), target -> clearLine(self, target));
    }

    /** Predicate-based overload keeps target selection independently unit-testable. */
    static BlockPos selectTarget(List<BlockPos> route, int nodeIndex, double selfY,
                                 Predicate<Vec3> clearLine) {
        return selectTarget(route.get(nodeIndex).getBottomCenter(), route, nodeIndex, selfY, clearLine);
    }

    static BlockPos selectTarget(Vec3 selfPos, List<BlockPos> route, int nodeIndex, double selfY,
                                 Predicate<Vec3> clearLine) {
        BlockPos selected = route.get(nodeIndex);
        Vec3 origin = selfPos == null ? selected.getBottomCenter() : selfPos;
        double bestDistance = -1.0;
        for (int i = nodeIndex; i < route.size(); i++) {
            BlockPos node = route.get(i); Vec3 center = node.getBottomCenter();
            double distance = center.subtract(origin).horizontalDistance();
            if (!Double.isFinite(distance) || distance > LOOK_AHEAD_DISTANCE
                    || Math.abs(node.getY() - selfY) > SAME_PLANE_TOLERANCE || !clearLine.test(center)) continue;
            if (distance >= bestDistance) { selected = node; bestDistance = distance; }
        }
        return selected;
    }

    /** Sample the entity box along the direct segment, including the destination. */
    static boolean clearLine(CompanionPlayer self, Vec3 target) {
        ServerLevel level = self.serverLevel();
        Vec3 from = self.position();
        Vec3 delta = target.subtract(from);
        int steps = Math.max(1, (int) Math.ceil(from.distanceTo(target) * 4.0));
        for (int i = 1; i <= steps; i++) {
            Vec3 sample = from.add(delta.scale((double) i / steps));
            AABB box = self.getBoundingBox().move(sample.x - self.getX(), sample.y - self.getY(),
                    sample.z - self.getZ());
            if (!level.isLoaded(BlockPos.containing(sample)) || !level.noCollision(self, box)) {
                return false;
            }
        }
        return true;
    }

    /** True only for a nearby node behind the horizontal travel direction. */
    static boolean isBehindWithin(Vec3 travelDir, Vec3 toNode, double maxDistance) {
        if (travelDir == null || toNode == null || maxDistance < 0.0
                || travelDir.horizontalDistanceSqr() < 1.0E-6) return false;
        double distance = toNode.horizontalDistance();
        return distance > 1.0E-6 && distance <= maxDistance
                && new Vec3(travelDir.x, 0.0, travelDir.z).dot(new Vec3(toNode.x, 0.0, toNode.z)) < 0.0;
    }

    static float yaw(Vec3 direction) {
        return (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
    }

    static double yawError(double desiredYaw, double currentYaw) {
        double difference = (desiredYaw - currentYaw) % 360.0;
        if (difference > 180.0) difference -= 360.0;
        if (difference < -180.0) difference += 360.0;
        return Math.abs(difference);
    }

    static boolean isSharpTurn(double desiredYaw, double currentYaw) {
        return yawError(desiredYaw, currentYaw) > SHARP_TURN_DEGREES;
    }

    static float cosineThrottle(double yawError) {
        double error = Math.abs(yawError) % 360.0;
        if (error > 180.0) error = 360.0 - error;
        return (float) Math.max(0.0, Math.cos(Math.toRadians(error)));
    }

    static float forwardThrottle(double desiredYaw, double currentYaw) {
        return isSharpTurn(desiredYaw, currentYaw) ? cosineThrottle(yawError(desiredYaw, currentYaw)) : 1.0F;
    }

    static Vec3 dampHorizontal(Vec3 velocity) {
        return new Vec3(velocity.x * TURN_DAMPING, velocity.y, velocity.z * TURN_DAMPING);
    }

    /** Keep separation steering with the other pure follow steering decisions. */
    static Vec3 separated(CompanionPlayer self, Vec3 direction) {
        if (direction.horizontalDistanceSqr() < 1.0E-6) {
            return direction;
        }
        List<Vec3> neighbours = new ArrayList<>();
        for (CompanionPlayer other : CompanionManager.INSTANCE.all()) {
            if (other != self && other.isAlive() && !other.isRemoved()
                    && other.serverLevel() == self.serverLevel()) {
                neighbours.add(other.position());
            }
        }
        Vec3 separation = BoidsSeparation.separation(self.position(), neighbours);
        Vec3 combined = direction.add(separation.scale(0.35));
        return separation == Vec3.ZERO || combined.horizontalDistanceSqr() < 1.0E-6
                ? direction : combined.normalize();
    }
}
