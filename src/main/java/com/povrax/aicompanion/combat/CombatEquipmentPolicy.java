package com.povrax.aicompanion.combat;

import java.util.List;

/** Item-agnostic equipment selection and combat swap timing. */
public final class CombatEquipmentPolicy {
    public static final int SHIELD_BREAK_TICKS = CombatPvpPolicy.SHIELD_BREAK_TICKS;
    public static final float MACE_FALL_DISTANCE = CombatPvpPolicy.MACE_FALL_DISTANCE;

    private CombatEquipmentPolicy() {
    }

    public enum Kind { AXE, SWORD, MACE }

    public record Candidate(int slot, Kind kind, double damage, double speed, double reach, double durability) {
    }

    /** Select the highest damage/speed/reach/durability score, breaking ties by slot. */
    public static int best(List<Candidate> candidates, Kind kind) {
        if (candidates == null || kind == null) return -1;
        int best = -1;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Candidate candidate : candidates) {
            if (candidate == null || candidate.kind() != kind || !finite(candidate)) continue;
            double score = score(candidate);
            if (score > bestScore || score == bestScore && (best < 0 || candidate.slot() < best)) {
                best = candidate.slot();
                bestScore = score;
            }
        }
        return best;
    }

    public static double score(Candidate candidate) {
        return candidate.damage() * 100.0 + candidate.speed() * 10.0
                + candidate.reach() * 5.0 + candidate.durability() * 10.0;
    }

    private static boolean finite(Candidate candidate) {
        return Double.isFinite(candidate.damage()) && Double.isFinite(candidate.speed())
                && Double.isFinite(candidate.reach()) && Double.isFinite(candidate.durability());
    }

    public static boolean shouldUseAxe(boolean targetBlocking, int elapsedTicks) {
        return targetBlocking && CombatPvpPolicy.shieldBreakWindow(elapsedTicks);
    }

    public static boolean shouldRestoreSword(int elapsedTicks) {
        return CombatPvpPolicy.restoreWeapon(elapsedTicks);
    }

    /** The caller predicts impact; the mace is equipped only on that final falling tick. */
    public static boolean shouldUseMace(float fallDistance, boolean impactNextTick) {
        return impactNextTick && CombatPvpPolicy.maceSwap(fallDistance);
    }

    public static boolean shouldRestoreAfterMace(boolean grounded) {
        return grounded;
    }

    public static boolean canSwap(boolean usingItem) {
        return !usingItem;
    }
}
