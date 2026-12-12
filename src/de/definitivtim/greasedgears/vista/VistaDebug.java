// © 2026 DefinitivTim
package de.definitivtim.greasedgears.vista;

import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Switch vistaFeedDebug (client, default off): at most one log line every 5 seconds with the counters of the Vista
 * fixes since the last line. The line is written from the counted places (origin update, mesh upload, balloon
 * framebuffer), so it only appears while one of them happens. Render thread only.
 */
public final class VistaDebug {
    private VistaDebug() {}

    private static final long INTERVAL_NS = 5_000_000_000L;
    private static long lastLog;

    public static int originHeld, originMoved, meshUploads, fboKept, fboFreed, meshHeld, meshReused, meshExpired;

    public static boolean on() {
        try {
            return PerfConfig.vistaFeedDebug();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Called from the counted places. Writes a line every 5 seconds if the switch is on. */
    public static void maybeLog() {
        if (!on()) {
            return;
        }
        long now = System.nanoTime();
        if (lastLog != 0 && now - lastLog < INTERVAL_NS) {
            return;
        }
        lastLog = now;
        String line = "[Greased Gears] Vista debug (5 s): origin moves held in Vista views " + originHeld
                + ", origin moves (normal) " + originMoved + "; full mesh uploads (Colorwheel) " + meshUploads
                + "; meshes held " + meshHeld + ", taken again " + meshReused + ", released after waiting " + meshExpired
                + " (held now " + MeshGrace.heldNow() + ")"
                + "; balloon framebuffer kept " + fboKept + ", freed " + fboFreed;
        originHeld = originMoved = meshUploads = fboKept = fboFreed = meshHeld = meshReused = meshExpired = 0;
        try {
            Log.info(line);
        } catch (Throwable ignored) {
            // logging must never break the frame
        }
    }
}
