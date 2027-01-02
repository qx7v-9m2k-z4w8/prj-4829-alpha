package com.povrax.aicompanion.navigation;

import com.povrax.aicompanion.core.CompanionDebugEvents;
import com.povrax.aicompanion.core.CompanionPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Collects server-thread follow timings and publishes them through the existing system log. */
public final class DebugLogger {
    public static final double IMMEDIATE_MS = 8.0;
    private static final ThreadLocal<State> STATE = ThreadLocal.withInitial(State::new);
    private static BufferedWriter xrayWriter;
    private static boolean xrayFailed;

    static {
        initializeXray();
    }

    private DebugLogger() {
    }

    private static final class State {
        long tick = Long.MIN_VALUE, lastHeartbeat = Long.MIN_VALUE, lastSlow = Long.MIN_VALUE;
        final Set<Object> companions = new HashSet<>();
        double totalMs, terrainMs, astarMs, vanillaMs, aquaticMs;
    }

    public static void begin(CompanionPlayer self) {
        begin(self.serverLevel().getServer().getTickCount(), self.getUUID());
    }

    public static void begin(long tick, Object companion) {
        initializeXray();
        State state = STATE.get();
        if (state.tick != tick) {
            heartbeat(state);
            state.tick = tick;
            state.totalMs = state.terrainMs = state.astarMs = state.vanillaMs = state.aquaticMs = 0.0;
            state.companions.clear();
        }
        if (companion != null) state.companions.add(companion);
    }

    public static void end(long startedNanos) {
        record(System.nanoTime() - startedNanos);
    }

    /** Record an already measured duration; useful for deterministic policy tests. */
    public static void record(long elapsedNanos) {
        State state = STATE.get();
        if (state.tick == Long.MIN_VALUE) begin(CompanionDebugEvents.currentTick(), null);
        state.totalMs += elapsedNanos / 1.0E6;
        if (state.totalMs > IMMEDIATE_MS && state.lastSlow != state.tick) {
            emit(state);
            state.lastSlow = state.tick;
        }
    }

    public static void terrain(long startedNanos) {
        STATE.get().terrainMs += elapsedMs(startedNanos);
    }

    public static void astar(long startedNanos) {
        STATE.get().astarMs += elapsedMs(startedNanos);
    }

    /** Records a worker-measured duration in the calling (normally server) thread's telemetry state. */
    public static void astarElapsed(long elapsedNanos) {
        STATE.get().astarMs += Math.max(0L, elapsedNanos) / 1.0E6;
    }

    public static void vanilla(long startedNanos) {
        STATE.get().vanillaMs += elapsedMs(startedNanos);
    }

    public static void aquatic(long startedNanos) {
        STATE.get().aquaticMs += elapsedMs(startedNanos);
    }

    private static double elapsedMs(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1.0E6;
    }

    private static void heartbeat(State state) {
        if (state.tick != Long.MIN_VALUE && state.tick % 20 == 0 && state.lastHeartbeat != state.tick) {
            emit(state);
            state.lastHeartbeat = state.tick;
        }
    }

    private static void emit(State state) {
        CompanionDebugEvents.trace("PERF", format(state.totalMs, state.terrainMs, state.astarMs,
                state.vanillaMs, state.aquaticMs, state.companions.size()));
    }

    public static String format(double totalMs, double terrainMs, double astarMs, double vanillaMs,
                                double aquaticMs, int companions) {
        return String.format(Locale.ROOT,
                "totalMs=%.3f | terrainMs=%.3f | astarMs=%.3f | vanillaMs=%.3f | aquaticMs=%.3f | companions=%d",
                totalMs, terrainMs, astarMs, vanillaMs, aquaticMs, companions);
    }

    /** Compact route-stall diagnostic using deterministic block coordinates. */
    public static String formatRouteDiag(BlockPos pos, BlockPos goal, BlockPos block, String reason) {
        return "pos=" + pos + " | goal=" + goal + " | block=" + block + " | reason=" + reason;
    }

    public static void routeDiag(BlockPos pos, BlockPos goal, BlockPos block, String reason) {
        CompanionDebugEvents.trace("ROUTE_DIAG", formatRouteDiag(pos, goal, block, reason));
    }

    /** Immutable snapshot used by the stall diagnostic; block values are registry IDs. */
    public record StallXray(String companion, Vec3 pos, BlockPos nextNode, BlockPos goal, String branch,
                            String frontBlock, String belowBlock, String headBlock, boolean hColl, boolean onGround,
                            float zza, float xxa, boolean jump, boolean sprint) {
    }

    public static String formatStallXray(StallXray snapshot) {
        return "companion=" + snapshot.companion() + " | pos=" + vector(snapshot.pos())
                + " | nextNode=" + snapshot.nextNode() + " | goal=" + snapshot.goal() + " | branch=" + snapshot.branch()
                + " | frontBlock=" + snapshot.frontBlock() + " | belowBlock=" + snapshot.belowBlock()
                + " | headBlock=" + snapshot.headBlock() + " | hColl=" + snapshot.hColl() + " | onGround=" + snapshot.onGround()
                + " | inputs(zza=" + snapshot.zza() + ", xxa=" + snapshot.xxa() + ", jump=" + snapshot.jump()
                + ", sprint=" + snapshot.sprint() + ")";
    }

    public static void stallXray(StallXray snapshot) {
        CompanionDebugEvents.trace("STALL_XRAY", formatStallXray(snapshot));
    }

    private static String vector(Vec3 pos) {
        return pos == null ? "null" : pos.x + "," + pos.y + "," + pos.z;
    }

    /** Open the automatic X-Ray sink once; no command or manual logging setup is required. */
    public static synchronized void initializeXray() {
        if (xrayFailed) return;
        try {
            xrayWriter();
        } catch (IOException | RuntimeException ignored) {
            xrayFailed = true;
        }
    }

    private static BufferedWriter xrayWriter() throws IOException {
        if (xrayWriter == null) {
            String configured = System.getProperty("aicompanion.xray.log",
                    System.getProperty("aicompanion.combat.log", "logs/companion-xray.log"));
            Path path = Path.of(configured).toAbsolutePath();
            Path parent = path.getParent();
            if (parent != null) Files.createDirectories(parent);
            xrayWriter = Files.newBufferedWriter(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        return xrayWriter;
    }

    public static synchronized void writeXray(String tag, String message) {
        if (xrayFailed) return;
        try {
            BufferedWriter output = xrayWriter();
            output.write(tag + " " + message);
            output.newLine();
            output.flush();
        } catch (IOException | RuntimeException ignored) {
            xrayFailed = true;
        }
    }

    public static synchronized void resetXray() {
        if (xrayWriter != null) {
            try {
                xrayWriter.close();
            } catch (IOException ignored) {
                // Reset must remain safe during test and server shutdown.
            }
        }
        xrayWriter = null;
        xrayFailed = false;
    }

    public static void reset() {
        STATE.remove();
    }
}
