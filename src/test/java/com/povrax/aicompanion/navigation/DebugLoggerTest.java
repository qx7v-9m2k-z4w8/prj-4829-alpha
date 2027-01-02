package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionDebugEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class DebugLoggerTest {
    private final List<String> lines = new ArrayList<>();
    private Consumer<String> listener;
    private boolean previousLogState;

    @Before public void setUp() {
        DebugLogger.reset();
        lines.clear();
        listener = lines::add;
        previousLogState = CompanionDebugEvents.systemLogEnabled;
        CompanionDebugEvents.systemLogEnabled = true;
        CompanionDebugEvents.registerLogListener(listener);
    }

    @After public void tearDown() {
        CompanionDebugEvents.unregisterLogListener(listener);
        CompanionDebugEvents.systemLogEnabled = previousLogState;
        DebugLogger.reset();
    }

    @Test public void perfFormatContainsEveryMeasurement() {
        String line = DebugLogger.format(1.23456, 2.0, 3.0, 4.0, 5.0, 6);
        assertTrue(line.startsWith("totalMs=1.235 | terrainMs=2.000"));
        assertTrue(line.contains("astarMs=3.000"));
        assertTrue(line.contains("vanillaMs=4.000"));
        assertTrue(line.contains("aquaticMs=5.000"));
        assertTrue(line.endsWith("companions=6"));
    }

    @Test public void heartbeatUsesTwentyTickBoundaryAndCompanionCount() {
        DebugLogger.begin(20, "one");
        DebugLogger.record(1_000_000L);
        DebugLogger.begin(20, "two");
        DebugLogger.record(1_000_000L);
        DebugLogger.begin(21, "three");
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("PERF | totalMs=2.000"));
        assertTrue(lines.get(0).contains("companions=2"));
    }

    @Test public void workerElapsedAstarTimeIsRecordedInCallerTelemetry() {
        DebugLogger.begin(20, "one");
        DebugLogger.astarElapsed(3_000_000L);
        DebugLogger.record(1_000_000L);
        DebugLogger.begin(21, "two");
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("astarMs=3.000"));
    }

    @Test public void slowTickEmitsImmediatelyButExactThresholdDoesNot() {
        DebugLogger.begin(1, "one");
        DebugLogger.record(8_000_000L);
        assertTrue(lines.isEmpty());
        DebugLogger.begin(2, "two");
        DebugLogger.record(8_000_001L);
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("PERF | totalMs=8.000"));
    }

    @Test public void aNewTickFlushesThePreviousHeartbeatOnlyOnce() {
        DebugLogger.begin(20, "one");
        DebugLogger.record(1_000_000L);
        DebugLogger.begin(21, "two");
        DebugLogger.begin(22, "three");
        assertEquals(1, lines.size());
    }

    @Test public void routeDiagFormatContainsCompactFields() {
        BlockPos pos = new BlockPos(1, 64, 2), goal = new BlockPos(4, 65, 2), block = new BlockPos(2, 64, 2);
        assertEquals("pos=" + pos + " | goal=" + goal + " | block=" + block + " | reason=empty-route",
                DebugLogger.formatRouteDiag(pos, goal, block, "empty-route"));
    }

    @Test public void routeDiagEmitsCompactLine() {
        BlockPos pos = BlockPos.ZERO, goal = pos.east(), block = pos.south();
        DebugLogger.routeDiag(pos, goal, block, "stalled");
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("ROUTE_DIAG | pos="));
        assertTrue(lines.get(0).endsWith(" | reason=stalled"));
    }

    @Test public void stallXrayFormatContainsEveryDiagnosticField() {
        BlockPos next = new BlockPos(2, 64, 2), goal = new BlockPos(4, 65, 2);
        DebugLogger.StallXray snapshot = new DebugLogger.StallXray("companion-1", new Vec3(1.23456, 64.25, 2.98765), next, goal,
                "wallSlide", "minecraft:glass", "minecraft:stone", "minecraft:air", true, false, 0.85F, 0.0F, false, true);
        String line = DebugLogger.formatStallXray(snapshot);
        assertTrue(line.startsWith("companion=companion-1 | pos=1.23456,64.25,2.98765"));
        assertTrue(line.contains("nextNode=" + next)); assertTrue(line.contains("goal=" + goal));
        assertTrue(line.contains("branch=wallSlide")); assertTrue(line.contains("frontBlock=minecraft:glass"));
        assertTrue(line.contains("belowBlock=minecraft:stone")); assertTrue(line.contains("headBlock=minecraft:air"));
        assertTrue(line.contains("hColl=true")); assertTrue(line.contains("onGround=false"));
        assertTrue(line.endsWith("inputs(zza=0.85, xxa=0.0, jump=false, sprint=true)"));
    }

    @Test public void stallXrayEmitsCompactSystemLogLine() {
        BlockPos goal = BlockPos.ZERO.east();
        DebugLogger.stallXray(new DebugLogger.StallXray("companion-2", new Vec3(0, 64, 0), null, goal, "routeEmpty",
                "minecraft:air", "minecraft:stone", "minecraft:air", false, true, 0.0F, 0.0F, false, false));
        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("STALL_XRAY | companion=companion-2"));
        assertTrue(lines.get(0).contains("nextNode=null")); assertTrue(lines.get(0).contains("branch=routeEmpty"));
    }
}
