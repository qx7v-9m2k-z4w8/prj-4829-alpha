package com.povrax.aicompanion.core;

import java.util.UUID;

/** Per-companion Follow and loot settings kept separate from the module pipeline. */
public final class CompanionBehaviorState {
    public boolean followJumpSprint = true;
    public int lootSweepTicks;
    public UUID lootTargetId;

    public void startLootSweep(UUID target, int ticks) {
        lootTargetId = target;
        lootSweepTicks = Math.max(0, ticks);
    }

    public void tickLootSweep() {
        if (lootSweepTicks <= 0) return;
        lootSweepTicks--;
        if (lootSweepTicks == 0) lootTargetId = null;
    }

    public boolean isLootSweepActive() {
        return lootSweepTicks > 0 && lootTargetId != null;
    }

    public void reset() {
        followJumpSprint = true;
        lootSweepTicks = 0;
        lootTargetId = null;
    }
}
