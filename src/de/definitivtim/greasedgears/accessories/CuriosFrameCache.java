// © 2026 DefinitivTim
package de.definitivtim.greasedgears.accessories;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.scope.Scopes;
import java.util.IdentityHashMap;

/**
 * Switch accessoriesCapabilityCache (client, default on), 0.11.1, widened in 0.11.2.
 *
 * Curios' entity capability provider (Curios.lambda$registerCaps$1) runs for every Curios inventory lookup: it asks
 * Curios for the entity's slots, the Accessories Compat Layer wraps that check with AccessoriesCapability.get
 * (checkIfValidForAccessories), and then a new CurioInventoryCapability is built, whose constructor the Compat Layer
 * hooks with a second AccessoriesCapability.get.
 *
 * 0.11.1 only reused the built object, so the slot check and the first AccessoriesCapability.get still ran for every
 * lookup, and only inside a frame. 0.11.2 answers the whole provider from the cache: the first lookup of an entity in a
 * span runs the provider as before (all hooks of other mods included) and its answer, an object or "no inventory", is
 * handed out again for the rest of the span. A span is a game frame or a client tick on the client thread; client
 * ticks were added because Curios looks up the inventory of every living entity in every tick. Packets, input and
 * screens are handled between spans, so a changed equipment is seen in the next span. The object reads the live
 * inventory, so reusing it inside a span gives the same answers.
 *
 * Kept apart from the cosmetic cache so that it is never loaded without Curios.
 */
public final class CuriosFrameCache {
    private CuriosFrameCache() {}

    private static final int MAX_ENTITIES = 512;
    private static final Object NONE = new Object();

    private static final IdentityHashMap<Object, Object> CACHE = new IdentityHashMap<>();
    private static int cachedSpan = -1;
    private static boolean on;
    /** Entity whose provider runs right now and whose answer is to be stored at its return. */
    private static Object pending;

    /** Counters for the debug test, not used by the game. */
    static int hits, misses;

    /**
     * Head of the provider. Returns the cached answer (NONE for "no inventory"), or null if the provider has to run.
     */
    public static Object lookup(Object entity) {
        pending = null;
        if (entity == null || !Scopes.inSpanOnClientThread()) {
            return null;
        }
        int span = Scopes.spanId;
        if (span != cachedSpan) {
            CACHE.clear();
            cachedSpan = span;
            boolean o;
            try {
                o = HookStatus.curiosCapabilityComplete && PerfConfig.accessoriesCapabilityCache();
            } catch (Throwable t) {
                o = false;
            }
            on = o;
        }
        if (!on) {
            return null;
        }
        Object v = CACHE.get(entity);
        if (v != null) {
            hits++;
            return v;
        }
        misses++;
        pending = entity;
        return null;
    }

    public static boolean isNone(Object cached) {
        return cached == NONE;
    }

    /** Return of the provider: stores the answer for the entity noted at the head. */
    public static void store(Object result) {
        Object e = pending;
        pending = null;
        if (e != null && Scopes.spanId == cachedSpan && CACHE.size() < MAX_ENTITIES) {
            CACHE.put(e, result == null ? NONE : result);
        }
    }
}
