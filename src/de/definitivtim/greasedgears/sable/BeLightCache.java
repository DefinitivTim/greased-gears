// © 2026 DefinitivTim
package de.definitivtim.greasedgears.sable;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.scope.Scopes;

/**
 * Switch sableBeLightCache (client, default on), 0.11.2.
 *
 * Minecraft asks LevelRenderer.getLightColor(level, pos) once for every block entity it draws
 * (BlockEntityRenderDispatcher.setupAndRender); Sable wraps that call for block entities on sub-levels
 * (sable$getLightColor: find the sub-level, ask Minecraft, scale the result). With a shader pack every block entity is
 * drawn in the shadow pass and in the main pass, and Vista views draw them again, each time with the same light.
 *
 * Inside one game frame the answer of LevelRenderer.getLightColor for a block entity position is now remembered and
 * reused. Only calls made while setupAndRender runs, only on the render thread, only inside a frame. The light engine
 * is updated at the start of the world part of the frame (before any block entity is drawn) and light sources of
 * Sodium Dynamic Lights are fixed per frame, so the value cannot change inside a frame. Sable's scaling is applied
 * on top as before. This also covers block entities that are not on a sub-level; their light is just as constant.
 *
 * Small open-addressing table, keyed by the packed position, one level at a time. Entries carry the frame they were
 * written in, so nothing has to be cleared.
 */
public final class BeLightCache {
    private BeLightCache() {}

    private static final int SIZE = 8192; // power of two
    private static final int MASK = SIZE - 1;
    private static final int MAX_PROBE = 8;

    private static final long[] keys = new long[SIZE];
    private static final int[] values = new int[SIZE];
    private static final int[] stamps = new int[SIZE];

    private static int depth;
    private static boolean computing;
    private static int checkedFrame = -1;
    private static boolean active;
    private static Object level;

    /** Counters for the debug test, not used by the game. */
    static int hits, misses;

    /** Head of setupAndRender. */
    public static void beStart() {
        depth++;
    }

    /** Return of setupAndRender. */
    public static void beEnd() {
        if (depth > 0) {
            depth--;
        }
    }

    /** Frame start: repairs the count if a block entity renderer threw. */
    public static void frameStart() {
        depth = 0;
        computing = false;
    }

    private static boolean usable(Object lvl) {
        if (depth <= 0 || computing || !Scopes.inFrameOnRenderThread()) {
            return false;
        }
        int frame = Scopes.frameId;
        if (frame != checkedFrame) {
            checkedFrame = frame;
            boolean on;
            try {
                on = HookStatus.beLightHooksComplete && PerfConfig.sableBeLightCache();
            } catch (Throwable t) {
                on = false;
            }
            active = on;
            level = lvl;
        }
        if (!active) {
            return false;
        }
        if (lvl != level) {
            // Another level inside the same frame (rare): only the first one is cached.
            return false;
        }
        return true;
    }

    private static int slot(long key) {
        long h = key * 0x9E3779B97F4A7C15L;
        return (int) (h ^ (h >>> 32)) & MASK;
    }

    /** Stamp of a valid entry: frame + 1, so 0 never matches. */
    private static int stamp() {
        int s = Scopes.frameId + 1;
        return s == 0 ? 1 : s;
    }

    /** Head of LevelRenderer.getLightColor(level, pos): the cached value, or Integer.MIN_VALUE if there is none. */
    public static int lookup(Object lvl, long key) {
        if (!usable(lvl)) {
            return Integer.MIN_VALUE;
        }
        int st = stamp();
        int i = slot(key);
        for (int p = 0; p < MAX_PROBE; p++) {
            int j = (i + p) & MASK;
            if (stamps[j] != st) {
                misses++;
                return Integer.MIN_VALUE;
            }
            if (keys[j] == key) {
                hits++;
                return values[j];
            }
        }
        misses++;
        return Integer.MIN_VALUE;
    }

    public static void store(long key, int value) {
        int st = stamp();
        int i = slot(key);
        for (int p = 0; p < MAX_PROBE; p++) {
            int j = (i + p) & MASK;
            if (stamps[j] != st || keys[j] == key) {
                keys[j] = key;
                values[j] = value;
                stamps[j] = st;
                return;
            }
        }
        // Neighbourhood full: not stored, the next ask computes again.
    }

    /** True if a value computed now may be stored. */
    public static boolean cacheableNow(Object lvl) {
        return usable(lvl);
    }

    public static void beginCompute() {
        computing = true;
    }

    public static void endCompute() {
        computing = false;
    }
}
