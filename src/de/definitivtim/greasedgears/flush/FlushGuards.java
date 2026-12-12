// © 2026 DefinitivTim
package de.definitivtim.greasedgears.flush;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * The flush guards for Create: Simulated Coasters and SeeU. Both keep their flush whenever their handler drew
 * something, exactly as before. Only a flush after a handler that drew nothing is skipped, see FlushWatch.
 */
public final class FlushGuards {
    private FlushGuards() {}

    private static boolean loggedCoasters;
    private static boolean loggedSeeu;

    /** Replaces endBatch() at the end of Simulated Coasters' onRenderLevelAfterBlockEntities. */
    public static void coastersEndBatch(MultiBufferSource.BufferSource source) {
        boolean on;
        try {
            on = HookStatus.coastersComplete && PerfConfig.coastersFlushGuard();
        } catch (Throwable t) {
            on = false;
        }
        boolean skip = FlushWatch.maySkip(source, on);
        FlushDebug.report(FlushDebug.COASTERS, skip, on ? FlushWatch.lastReason : reason(HookStatus.coastersComplete));
        if (skip) {
            if (!loggedCoasters) {
                loggedCoasters = true;
                log("[Greased Gears] Simulated Coasters flush guard is active");
            }
            return;
        }
        GenericFlushGuard.passThroughEndBatch(source);
    }

    /** Replaces endBatch() in SeeU's FarPlayerRenderer.render. */
    public static void seeuEndBatch(MultiBufferSource.BufferSource source) {
        boolean on;
        try {
            on = HookStatus.seeuComplete && PerfConfig.seeuFlushGuard();
        } catch (Throwable t) {
            on = false;
        }
        boolean skip = FlushWatch.maySkip(source, on);
        FlushDebug.report(FlushDebug.SEEU, skip, on ? FlushWatch.lastReason : reason(HookStatus.seeuComplete));
        if (skip) {
            if (!loggedSeeu) {
                loggedSeeu = true;
                log("[Greased Gears] SeeU flush guard is active");
            }
            return;
        }
        GenericFlushGuard.passThroughEndBatch(source);
    }

    private static boolean loggedCoastersEngineered;

    /**
     * Replaces endBatch() at the end of Coasters Engineered's LinearMotorFinRenderer.onRenderLevelStage (0.11.2).
     *
     * The handler runs at AFTER_BLOCK_ENTITIES and draws the linear motor fins near the camera with RenderType.cutout()
     * into the main buffer source, then always flushes. With Iris that flush draws everything buffered so far as a pass
     * of its own. The generic guard keeps it whenever fins were drawn (vertices written), which near a motor is every
     * frame. Here it is skipped with Iris regardless: the fins are opaque cutout geometry, drawn with the depth test,
     * and Iris' regular flush at the start of the translucent part of the frame (OPAQUE, OPAQUE_DECAL, WATER_MASK,
     * then the rest) draws them together with everything else, still before the translucent terrain. Without Iris
     * the flush is kept.
     */
    public static void coastersEngineeredEndBatch(MultiBufferSource.BufferSource source) {
        boolean on;
        try {
            on = HookStatus.coastersEngineeredComplete && PerfConfig.coastersEngineeredFlushGuard();
        } catch (Throwable t) {
            on = false;
        }
        boolean iris = source != null && FlushWatch.IRIS_BUFFER_SOURCE.equals(source.getClass().getName());
        boolean skip = on && iris;
        FlushDebug.report(FlushDebug.COASTERS_ENGINEERED, skip,
                skip ? "fins deferred to Iris' regular flush" : (!on ? reason(HookStatus.coastersEngineeredComplete) : "no Iris buffer source"));
        if (skip) {
            if (!loggedCoastersEngineered) {
                loggedCoastersEngineered = true;
                log("[Greased Gears] Coasters Engineered flush guard is active");
            }
            return;
        }
        GenericFlushGuard.passThroughEndBatch(source);
    }

    static String reason(boolean hooksComplete) {
        return hooksComplete ? "switch off" : "hooks missing, guard disabled";
    }

    private static void log(String line) {
        try {
            Log.info(line);
        } catch (Throwable ignored) {
            // logging must never break the frame
        }
    }
}
