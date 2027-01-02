package com.povrax.aicompanion.combat;

import com.povrax.aicompanion.core.CompanionDebugEvents;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.Assert.assertTrue;

public class CombatDebugLoggerTest {
    @BeforeClass
    public static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    public void dedicatedFileAndCommonStreamContainXrayAndDecisionFields() throws Exception {
        Path directory = Files.createTempDirectory("combat-log-test");
        Path log = directory.resolve("combat.log");
        String previous = System.getProperty("aicompanion.combat.log");
        System.setProperty("aicompanion.combat.log", log.toString());
        List<String> lines = new ArrayList<>();
        Consumer<String> listener = lines::add;
        CompanionDebugEvents.registerLogListener(listener);
        CombatDebugLogger.reset();
        try {
            CombatDebugLogger.tick(null, null, null, "ENGAGE_APPROACH", "test-reason", 7);
            String text = Files.readString(log);
            assertTrue(text.contains("[COMBAT_XRAY]"));
            assertTrue(text.contains("[COMBAT_DECISION]"));
            assertTrue(text.contains("target=none"));
            assertTrue(text.contains("branch=ENGAGE_APPROACH"));
            assertTrue(text.contains("zza=NaN"));
            assertTrue(text.contains("shieldHoldTicks=7"));
            assertTrue(text.contains("reason=test-reason"));
            assertTrue(lines.stream().anyMatch(line -> line.startsWith("[COMBAT_XRAY]")));
            assertTrue(lines.stream().anyMatch(line -> line.startsWith("[COMBAT_DECISION]")));
            assertTrue(lines.get(0).contains("cooldownPct="));
        } finally {
            CompanionDebugEvents.unregisterLogListener(listener);
            CombatDebugLogger.reset();
            if (previous == null) System.clearProperty("aicompanion.combat.log");
            else System.setProperty("aicompanion.combat.log", previous);
        }
    }

    @Test
    public void formatContainsEveryCombatTickDiagnosticField() {
        String line = CombatDebugLogger.format(null, null, null, "KITE_COOLDOWN", "blocked-by-glass", 7);
        for (String field : List.of("xyz=", "yaw=", "pitch=", "target=none", "hp=", "distance=",
                "attitude=none", "stance=none", "decision=KITE_COOLDOWN", "stall=blocked-by-glass",
                "block=unknown", "cooldownPct=", "shieldHoldTicks=7", "zza=NaN", "yya=NaN",
                "shift=false", "reason=blocked-by-glass")) {
            assertTrue("missing diagnostic field " + field, line.contains(field));
        }
    }
}
