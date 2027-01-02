package com.povrax.aicompanion.combat;

/** Pure PvP timing and movement policy; entity equipment is handled by its owner. */
public final class CombatPvpPolicy {
    public static final double OPENING_RANGE = 3.1, FOLLOW_UP_MIN = 3.0, FOLLOW_UP_MAX = 5.2;
    public static final float CRIT_FALL_DISTANCE = 0.08F, CRIT_COOLDOWN = 0.90F;
    public static final float MACE_FALL_DISTANCE = 2.5F, STRAFE_INPUT = 0.85F;
    public static final int STRAFE_MIN_TICKS = 12, STRAFE_MAX_TICKS = 16;
    public static final int SHIELD_BREAK_TICKS = 100;

    private CombatPvpPolicy() {
    }

    public static boolean opening(double distance, boolean grounded) {
        return grounded && Double.isFinite(distance) && distance >= 0.0 && distance <= OPENING_RANGE;
    }

    public static boolean followUp(double distance, boolean knockedBack, boolean targetBusy) {
        return knockedBack || targetBusy || Double.isFinite(distance)
                && distance >= FOLLOW_UP_MIN && distance <= FOLLOW_UP_MAX;
    }

    public static boolean fallingCrit(float fallDistance, float cooldown, boolean falling) {
        return falling && fallDistance > CRIT_FALL_DISTANCE && cooldown + 1.0E-6F >= CRIT_COOLDOWN;
    }

    public static boolean hurtJumpPulse(int hurtTime, boolean grounded) {
        return grounded && hurtTime == 10;
    }

    public static boolean shieldBreakWindow(int elapsedTicks) {
        return elapsedTicks >= 0 && elapsedTicks < SHIELD_BREAK_TICKS;
    }

    public static boolean restoreWeapon(int elapsedTicks) {
        return elapsedTicks >= SHIELD_BREAK_TICKS;
    }

    public static boolean maceSwap(float fallDistance) {
        return Float.isFinite(fallDistance) && fallDistance > MACE_FALL_DISTANCE;
    }

    public static int strafeDuration(int cycle) {
        return STRAFE_MIN_TICKS + Math.floorMod(cycle, STRAFE_MAX_TICKS - STRAFE_MIN_TICKS + 1);
    }

    public static float strafeInput(int cycle, boolean reverse) {
        return (reverse ? -1.0F : 1.0F) * STRAFE_INPUT;
    }

    public static boolean reverseComboBait(int tick, int duration) {
        return duration >= 2 && duration <= 3 && tick >= 0 && tick < duration;
    }

    /** Alternating A/D input with 12, 13, 14, 15 and 16 tick segments. */
    public static final class Strafe {
        private int ticks;
        private int cycle;
        private boolean reverse;

        public float tick() {
            if (ticks <= 0) ticks = strafeDuration(cycle++);
            float input = strafeInput(cycle - 1, reverse);
            ticks--;
            if (ticks == 0) reverse = !reverse;
            return input;
        }

        public void reset() {
            ticks = 0;
            cycle = 0;
            reverse = false;
        }
    }
}
