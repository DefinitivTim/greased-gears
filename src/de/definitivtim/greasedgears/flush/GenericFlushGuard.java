// © 2026 DefinitivTim
package de.definitivtim.greasedgears.flush;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Switch genericFlushGuard (client, default on), 0.11.1.
 *
 * Many mods draw into the main buffer source in a render stage event and then call endBatch() on it. With Iris that
 * flush draws everything buffered so far as a pass of its own. If the handler wrote nothing, the flush only draws the
 * content of others earlier than without that mod. The per-mod guards (Overpressure, Coasters, SeeU) handle three such
 * mods. This guard handles the rest in a generic way:
 *
 * A window is open while a NeoForge render stage event runs (listeners with the highest and the lowest priority; Veil's
 * stage events are posted from inside the NeoForge event, so they are inside the window too). Inside the window every
 * BufferBuilder that Iris' FullyBufferedMultiBufferSource hands out is noted with its vertex count. At endBatch() of
 * that buffer source the flush is skipped only if none of these builders got a single new vertex since the window
 * opened or since the last real flush. The skipped content is drawn at the next regular flush, which comes before the
 * translucent terrain.
 *
 * Safety:
 * - Only the stages AFTER_ENTITIES and AFTER_BLOCK_ENTITIES. In later stages mods often draw translucent things of their
 *   own right after the flush (Loconautics' late particles at AFTER_WEATHER), there the order matters.
 * - Only Iris' FullyBufferedMultiBufferSource and only its endBatch() without arguments. Without Iris nothing changes.
 * - If getBuffer hands out anything else than a BufferBuilder (a wrapper), the flush is always kept.
 * - The flush calls of the per-mod guards always pass: their decision stands.
 * - Nested stage events (a view rendered inside a stage) close the window until the outer event is done.
 * - A frame start closes everything, in case a handler threw.
 *
 * Render thread only.
 */
public final class GenericFlushGuard {
    private GenericFlushGuard() {}

    private static final String[] ALLOWED_STAGES = {"AFTER_ENTITIES", "AFTER_BLOCK_ENTITIES"};
    private static final int MAX_TRACKED = 48;

    /** Read in every getBuffer call of Iris' buffer source, so it is a plain static field. */
    private static boolean window;
    private static int depth;
    private static String stageName = "";
    private static int passThrough;
    private static boolean unknownWrite;

    private static final Object[] builders = new Object[MAX_TRACKED];
    private static final int[] startCounts = new int[MAX_TRACKED];
    private static int tracked;

    private static Set<Object> allowed;
    private static boolean loggedActive;

    // ---- window -----------------------------------------------------------------------------------------------

    /** Highest priority listener of the render stage event. */
    public static void stageStart(Object stage) {
        depth++;
        clearTracking();
        if (depth != 1) {
            // A view rendered inside a stage handler: stay closed until the outer event is done.
            window = false;
            return;
        }
        boolean open;
        try {
            open = stage != null && allowedStages().contains(stage) && enabled();
        } catch (Throwable t) {
            open = false;
        }
        window = open;
        if (open) {
            stageName = String.valueOf(stage);
        }
    }

    /** Lowest priority listener of the render stage event. */
    public static void stageEnd() {
        if (depth > 0) {
            depth--;
        }
        window = false;
        clearTracking();
    }

    /** Start of a game frame: nothing can be open here. */
    public static void frameStart() {
        depth = 0;
        window = false;
        passThrough = 0;
        clearTracking();
    }

    private static boolean enabled() {
        return HookStatus.genericFlushComplete && HookStatus.vertexCountReady && PerfConfig.genericFlushGuard();
    }

    /** The stage objects AFTER_ENTITIES and AFTER_BLOCK_ENTITIES, looked up by field name once. Missing ones are left out. */
    private static Set<Object> allowedStages() {
        Set<Object> s = allowed;
        if (s != null) {
            return s;
        }
        s = Collections.newSetFromMap(new IdentityHashMap<>());
        try {
            Class<?> c = Class.forName("net.neoforged.neoforge.client.event.RenderLevelStageEvent$Stage", false,
                    GenericFlushGuard.class.getClassLoader());
            for (String name : ALLOWED_STAGES) {
                try {
                    Object v = c.getField(name).get(null);
                    if (v != null) {
                        s.add(v);
                    }
                } catch (Throwable ignored) {
                    // stage not present in this NeoForge version
                }
            }
        } catch (Throwable t) {
            try {
                Log.info("[Greased Gears] render stages could not be read, genericFlushGuard stays off: " + t);
            } catch (Throwable ignored) {
                // logging must never break the frame
            }
        }
        allowed = s;
        return s;
    }

    // ---- getBuffer ----------------------------------------------------------------------------------------------

    /** End of getBuffer of Iris' buffer source. Must stay cheap: outside a window it is a single field read. */
    public static void onBuffer(Object consumer) {
        if (!window) {
            return;
        }
        if (!(consumer instanceof VertexCount)) {
            unknownWrite = true;
            return;
        }
        for (int i = 0; i < tracked; i++) {
            if (builders[i] == consumer) {
                return;
            }
        }
        if (tracked == MAX_TRACKED) {
            unknownWrite = true;
            return;
        }
        builders[tracked] = consumer;
        startCounts[tracked] = ((VertexCount) consumer).greasedgears$vertexCount();
        tracked++;
    }

    private static void clearTracking() {
        for (int i = 0; i < tracked; i++) {
            builders[i] = null;
        }
        tracked = 0;
        unknownWrite = false;
    }

    // ---- endBatch -----------------------------------------------------------------------------------------------

    /** Head of endBatch() of Iris' buffer source. True means: skip this flush. */
    public static boolean maySkip() {
        if (passThrough > 0 || !window) {
            clearTracking();
            return false;
        }
        boolean skip;
        String reason;
        try {
            if (!enabled()) {
                skip = false;
                reason = "switch off or hooks missing";
            } else if (unknownWrite) {
                skip = false;
                reason = "a buffer that cannot be counted was handed out";
            } else {
                int wrote = -1;
                for (int i = 0; i < tracked; i++) {
                    if (((VertexCount) builders[i]).greasedgears$vertexCount() != startCounts[i]) {
                        wrote = i;
                        break;
                    }
                }
                skip = wrote < 0;
                reason = skip ? (tracked == 0 ? "nothing requested" : "nothing written") : "vertices written";
            }
        } catch (Throwable t) {
            skip = false;
            reason = "error: " + t;
        }
        if (!skip) {
            clearTracking();
        } else if (!loggedActive) {
            loggedActive = true;
            try {
                Log.info("[Greased Gears] generic flush guard is active");
            } catch (Throwable ignored) {
                // logging must never break the frame
            }
        }
        FlushDebug.reportGeneric(stageName, skip, reason);
        return skip;
    }

    /** Used by the per-mod guards when they decided to flush: that flush always happens. */
    public static void passThroughEndBatch(net.minecraft.client.renderer.MultiBufferSource.BufferSource source) {
        passThrough++;
        try {
            source.endBatch();
        } finally {
            passThrough--;
        }
    }
}
