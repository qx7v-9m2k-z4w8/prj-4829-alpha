package com.povrax.aicompanion.navigation;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FollowRouteSafetyTest {
    @Test
    public void verticalMismatchAlwaysSuppressesProximityArrival() {
        assertTrue(FollowRouteSafety.verticalMismatch(63.0, 64.0));
        assertTrue(FollowRouteSafety.verticalMismatch(65.0, 63.0));
        assertFalse(FollowRouteSafety.verticalMismatch(63.0, 63.99));
        assertFalse(FollowRouteSafety.proximityAllowed(63.0, 64.0));
        assertTrue(FollowRouteSafety.proximityAllowed(63.0, 63.5));
    }

    @Test
    public void upwardFallbackRequiresActualRisingTarget() {
        assertTrue(FollowRouteSafety.upwardStep(63.0, 64.0));
        assertFalse(FollowRouteSafety.upwardStep(64.0, 63.0));
        assertFalse(FollowRouteSafety.upwardStep(63.0, Double.NaN));
    }
}
