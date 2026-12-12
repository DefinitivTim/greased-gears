// © 2026 DefinitivTim
package de.definitivtim.greasedgears.flush;

import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import java.util.HashMap;
import java.util.Map;

/**
 * Switch flushGuardDebug (client, default off): per guard at most one log line every 5 seconds, how often the flush was
 * skipped or kept since the last line, and why it was kept the last time. For the generic guard (0.11.1) one line per
 * trigger: render stage plus the class that called endBatch(). Render thread only.
 */
public final class FlushDebug {
    private FlushDebug() {}

    private static final long INTERVAL_NS = 5_000_000_000L;

    /** Index per guard. */
    public static final int OVERPRESSURE = 0, COASTERS = 1, SEEU = 2, COASTERS_ENGINEERED = 3;
    private static final String[] NAMES = {"Overpressure", "Simulated Coasters", "SeeU", "Coasters Engineered"};

    private static final long[] lastLog = new long[4];
    private static final int[] skipped = new int[4];
    private static final int[] kept = new int[4];
    private static final String[] lastKeptReason = {"", "", "", ""};
    private static final String[] lastSkipReason = {"", "", "", ""};

    public static void report(int guard, boolean skip, String reason) {
        boolean on;
        try {
            on = PerfConfig.flushGuardDebug();
        } catch (Throwable t) {
            on = false;
        }
        if (!on) {
            return;
        }
        if (skip) {
            skipped[guard]++;
            lastSkipReason[guard] = reason;
        } else {
            kept[guard]++;
            lastKeptReason[guard] = reason;
        }
        long now = System.nanoTime();
        if (lastLog[guard] != 0 && now - lastLog[guard] < INTERVAL_NS) {
            return;
        }
        lastLog[guard] = now;
        StringBuilder b = new StringBuilder("[Greased Gears] flush guard debug, ").append(NAMES[guard]).append(": ")
                .append(skipped[guard]).append(" skipped, ").append(kept[guard]).append(" flushed");
        if (kept[guard] > 0) {
            b.append("; last flush kept because: ").append(lastKeptReason[guard]);
        }
        if (skipped[guard] > 0) {
            b.append("; last skip: ").append(lastSkipReason[guard]);
        }
        b.append(skip ? " [now: skipped]" : " [now: flushed]");
        skipped[guard] = 0;
        kept[guard] = 0;
        try {
            Log.info(b.toString());
        } catch (Throwable ignored) {
            // logging must never break the frame
        }
    }

    // ---- generic guard: one counter set per trigger (stage + caller) ----

    private static final Map<String, long[]> GENERIC = new HashMap<>();
    private static final Map<String, String> GENERIC_KEPT = new HashMap<>();

    public static void reportGeneric(String stage, boolean skip, String reason) {
        boolean on;
        try {
            on = PerfConfig.flushGuardDebug();
        } catch (Throwable t) {
            on = false;
        }
        if (!on) {
            return;
        }
        try {
            String key = stage + " / " + caller();
            long[] c = GENERIC.computeIfAbsent(key, k -> new long[3]);
            if (skip) {
                c[0]++;
            } else {
                c[1]++;
                GENERIC_KEPT.put(key, reason);
            }
            long now = System.nanoTime();
            if (c[2] != 0 && now - c[2] < INTERVAL_NS) {
                return;
            }
            c[2] = now;
            StringBuilder b = new StringBuilder("[Greased Gears] flush guard debug, generic ").append(key).append(": ")
                    .append(c[0]).append(" skipped, ").append(c[1]).append(" flushed");
            if (c[1] > 0) {
                b.append("; last flush kept because: ").append(GENERIC_KEPT.get(key));
            }
            b.append(skip ? " [now: skipped]" : " [now: flushed]");
            c[0] = 0;
            c[1] = 0;
            Log.info(b.toString());
        } catch (Throwable ignored) {
            // debug output must never break the frame
        }
    }

    /** First caller outside Iris, Mixin, Minecraft's buffer source and this mod. Only used with the debug switch on. */
    private static String caller() {
        return StackWalker.getInstance().walk(frames -> frames
                .filter(f -> {
                    String c = f.getClassName();
                    return !c.startsWith("de.definitivtim.") && !c.startsWith("net.irisshaders.") && !c.startsWith("org.spongepowered.")
                            && !c.startsWith("java.") && !c.startsWith("jdk.") && !c.startsWith("com.llamalad7.")
                            && !c.startsWith("net.minecraft.client.renderer.MultiBufferSource");
                })
                .findFirst()
                .map(f -> {
                    String c = f.getClassName();
                    return c.substring(c.lastIndexOf('.') + 1) + "." + f.getMethodName();
                })
                .orElse("?"));
    }
}
