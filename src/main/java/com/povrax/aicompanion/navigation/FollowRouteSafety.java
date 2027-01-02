package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.world.phys.Vec3;

/** Vertical arrival guards shared by follow and combat route handoff. */
public final class FollowRouteSafety {
    public static final double VERTICAL_ARRIVAL_EPSILON = 1.0;

    private FollowRouteSafety() {
    }

    public static boolean verticalMismatch(double selfY, double targetY) {
        return Double.isFinite(selfY) && Double.isFinite(targetY)
                && Math.abs(targetY - selfY) >= VERTICAL_ARRIVAL_EPSILON;
    }

    public static boolean proximityAllowed(double selfY, double targetY) {
        return !verticalMismatch(selfY, targetY);
    }

    public static boolean upwardStep(double selfY, double targetY) {
        return Double.isFinite(selfY) && Double.isFinite(targetY) && targetY > selfY + 0.1;
    }

    /** Last-resort input only after normal terrain, ladder and aquatic routing had a chance. */
    public static void tickVerticalFallback(CompanionPlayer self, Vec3 targetPosition) {
        if (self == null || targetPosition == null || !verticalMismatch(self.getY(), targetPosition.y)) return;
        Vec3 delta = targetPosition.subtract(self.position());
        FollowModule.face(self, delta);
        FollowModule.walk(self, upwardStep(self.getY(), targetPosition.y), false);
    }
}
