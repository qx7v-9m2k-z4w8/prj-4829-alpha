package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Bounded body/path and head/target rotation shared by follow traversal modes. */
final class FollowRotation {
    private static final float TURN_LIMIT = 45.0F;
    static final float CLOSE_RANGE_YAW_STEP = 18.0F;
    static final float CLOSE_RANGE_PITCH_STEP = 18.0F;
    static final float HEAD_YAW_LIMIT = 55.0F;
    static final float HEAD_TURN_STEP = 18.0F;

    private FollowRotation() {
    }

    static void faceTarget(CompanionPlayer self, double dx, double dy, double dz, double horizontal) {
        float bodyYaw = turn(self.getYRot(), yaw(dx, dz), TURN_LIMIT);
        self.setYRot(bodyYaw);
        self.yBodyRot = bodyYaw;
        LivingEntity target = self.getBlackboard().busyWithCombat && self.getBlackboard().combatTarget != null
                ? self.getBlackboard().combatTarget : self.getBlackboard().followTarget;
        Vec3 look = target == null ? new Vec3(dx, dy, dz)
                : target.getEyePosition().subtract(self.getEyePosition());
        double lookHorizontal = target == null ? horizontal : Math.hypot(look.x, look.z);
        float desiredHeadYaw = lookHorizontal > 1.0E-6 ? yaw(look.x, look.z) : bodyYaw;
        self.yHeadRot = headYaw(self.yHeadRot, bodyYaw, desiredHeadYaw, HEAD_TURN_STEP);
        self.setXRot(headPitch(self.getXRot(), look.y, lookHorizontal));
    }

    /** Descent keeps the head on the forward body yaw instead of chasing the player's eyes. */
    static void faceDownhill(CompanionPlayer self, Vec3 delta) {
        double horizontal = Math.hypot(delta.x, delta.z);
        if (horizontal <= 0.1) return;
        float bodyYaw = turn(self.getYRot(), yaw(delta.x, delta.z), TURN_LIMIT);
        self.setYRot(bodyYaw);
        self.yBodyRot = bodyYaw;
        self.yHeadRot = downhillHeadYaw(self.yHeadRot, bodyYaw);
        self.setXRot(headPitch(self.getXRot(), delta.y, horizontal));
    }

    static float downhillHeadYaw(float currentHeadYaw, float bodyYaw) {
        return turn(currentHeadYaw, bodyYaw, HEAD_TURN_STEP);
    }

    /** Close-range facing uses bounded yaw and pitch steps. */
    static void faceTargetSoft(CompanionPlayer self, double dx, double dy, double dz, double horizontal) {
        float desiredYaw = yaw(dx, dz);
        float bodyYaw = turn(self.getYRot(), desiredYaw, CLOSE_RANGE_YAW_STEP);
        self.setYRot(bodyYaw);
        self.yBodyRot = bodyYaw;
        self.yHeadRot = headYaw(self.yHeadRot, bodyYaw, desiredYaw, CLOSE_RANGE_YAW_STEP);
        self.setXRot(softPitch(self.getXRot(), dy, horizontal));
    }

    static void faceTargetSoft(CompanionPlayer self, LivingEntity target) {
        if (target == null) return;
        Vec3 look = targetLook(self.getEyePosition(), target.getEyePosition());
        double horizontal = Math.hypot(look.x, look.z);
        faceTargetSoft(self, look.x, look.y, look.z, horizontal);
    }

    /** Faces an underwater route node without borrowing the player's eye direction. */
    static void faceNode(CompanionPlayer self, Vec3 delta) {
        if (delta.lengthSqr() <= 1.0E-6) return;
        double horizontal = Math.hypot(delta.x, delta.z);
        float yaw = nodeYaw(delta.x, delta.z, self.getYRot());
        self.setYRot(yaw);
        self.yBodyRot = yaw;
        self.yHeadRot = yaw;
        self.setXRot(nodePitch(delta.y, horizontal));
    }

    static float nodeYaw(double dx, double dz, float currentYaw) {
        return Math.hypot(dx, dz) > 1.0E-6 ? yaw(dx, dz) : currentYaw;
    }

    static float nodePitch(double dy, double horizontal) {
        return (float) -Math.toDegrees(Math.atan2(dy, Math.max(horizontal, 1.0E-6)));
    }

    static Vec3 targetLook(Vec3 selfEye, Vec3 targetEye) {
        return targetEye.subtract(selfEye);
    }

    /** Keep the locked air-control body yaw while allowing the head to track the player. */
    static void faceAirControl(CompanionPlayer self, float bodyYaw) {
        self.setYRot(bodyYaw);
        self.yBodyRot = bodyYaw;
        LivingEntity target = self.getBlackboard().busyWithCombat && self.getBlackboard().combatTarget != null
                ? self.getBlackboard().combatTarget : self.getBlackboard().followTarget;
        if (target == null) {
            return;
        }
        Vec3 look = target.getEyePosition().subtract(self.getEyePosition());
        double horizontal = Math.hypot(look.x, look.z);
        float desiredYaw = horizontal > 1.0E-6 ? yaw(look.x, look.z) : bodyYaw;
        self.yHeadRot = headYaw(self.yHeadRot, bodyYaw, desiredYaw, HEAD_TURN_STEP);
        self.setXRot(headPitch(self.getXRot(), look.y, horizontal));
    }

    static float headYaw(float currentHeadYaw, float bodyYaw, float desiredYaw, float step) {
        float relativeDesired = clampDeg(wrapDeg(desiredYaw - bodyYaw), HEAD_YAW_LIMIT);
        float boundedDesired = wrapDeg(bodyYaw + relativeDesired);
        float next = wrapDeg(currentHeadYaw + clampDeg(wrapDeg(boundedDesired - currentHeadYaw), step));
        return wrapDeg(bodyYaw + clampDeg(wrapDeg(next - bodyYaw), HEAD_YAW_LIMIT));
    }

    static float headPitch(float currentPitch, double dy, double horizontal) {
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.max(horizontal, 1.0E-6)));
        float pitchStep = clampDeg(desiredPitch - currentPitch, CLOSE_RANGE_PITCH_STEP);
        return clampDeg(currentPitch + pitchStep, 90.0F);
    }

    static float softPitch(float currentPitch, double dy, double horizontal) {
        float desiredPitch = (float) -Math.toDegrees(Math.atan2(dy, Math.max(horizontal, 1.0E-6)));
        float pitchStep = clampDeg(desiredPitch - currentPitch, CLOSE_RANGE_PITCH_STEP);
        return clampDeg(currentPitch + pitchStep, TURN_LIMIT);
    }

    private static float yaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float turn(float current, float desired, float step) {
        return wrapDeg(current + clampDeg(wrapDeg(desired - current), step));
    }

    private static float wrapDeg(float value) {
        while (value > 180.0F) {
            value -= 360.0F;
        }
        while (value < -180.0F) {
            value += 360.0F;
        }
        return value;
    }

    private static float clampDeg(float value, float maxAbsolute) {
        return Math.max(-maxAbsolute, Math.min(maxAbsolute, value));
    }
}
