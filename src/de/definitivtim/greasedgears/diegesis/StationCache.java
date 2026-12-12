// © 2026 DefinitivTim
package de.definitivtim.greasedgears.diegesis;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Caches for Diegesis' station lookup in its idle scan and for Hands On's wok check.
 *
 * Diegesis 1.0.0-beta.25, ClientStations.scanIdle: every client tick it calls StationRegistry.find(state) for every
 * block entity in the chunks around the player. find looks the block up in a map and then calls StationType.matches,
 * which builds a new Stream over the station's tags on every call. The result only depends on the block state, the
 * registered station types, the tags and the "when" predicates of the stations (which only get the block state). So it
 * is cached per block state (identity), "no station" included. Only the call in scanIdle uses the cache; every other
 * call of find (opening a station, server side) works as before.
 *
 * Hands On: Let's Do 1.3.4, WokStation.isWok(blockEntity): called for every drawn block entity. It resolves the wok
 * block on every call through BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(...)), a new
 * ResourceLocation and a registry lookup. The block is cached once resolved; the check itself (state.is(block)) stays.
 *
 * When the cache is valid: only after tags arrived in this session (TagsUpdatedEvent, sent when joining a world and
 * after /reload or a datapack change). Then all registries are frozen and tags are known. Every TagsUpdatedEvent and
 * every new station registration empties both caches. Before the first TagsUpdatedEvent nothing is cached.
 *
 * Threads: the caches are only read and written on the client thread. TagsUpdatedEvent can also come from the
 * integrated server thread; it only raises a generation counter, the client thread empties the caches when it sees it.
 */
public final class StationCache {
    private StationCache() {}

    private static volatile int generation;
    private static volatile boolean tagsKnown;

    private static int seenGeneration = -1;
    private static final Map<BlockState, Optional<?>> FIND = new IdentityHashMap<>();
    private static Object wokBlock;
    private static boolean wokResolved;

    /** Tags were (re)loaded or a station was registered: everything cached is stale. Any thread. */
    public static void invalidate(boolean tagsArrived) {
        if (tagsArrived) {
            tagsKnown = true;
        }
        generation++;
    }

    private static boolean syncGeneration() {
        int g = generation;
        if (g != seenGeneration) {
            seenGeneration = g;
            FIND.clear();
            wokFast = false;
            wokBlock = null;
            wokResolved = false;
        }
        return tagsKnown;
    }

    static boolean findOn() {
        try {
            return HookStatus.diegesisScanCache && PerfConfig.diegesisStationMatchCache();
        } catch (Throwable t) {
            return false;
        }
    }

    static boolean wokOn() {
        try {
            return HookStatus.handsonWokCache && PerfConfig.handsonWokCheckCache();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Replaces StationRegistry.find(state) in ClientStations.scanIdle. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> Optional<T> find(BlockState state, Function<BlockState, Optional<T>> original) {
        if (state == null || !findOn() || !syncGeneration()) {
            return original.apply(state);
        }
        Optional cached = FIND.get(state);
        if (cached != null) {
            return cached;
        }
        int before = generation;
        Optional<T> result = original.apply(state);
        if (result != null && generation == before) {
            FIND.put(state, result);
        }
        return result;
    }

    /** Replaces WOK.get() in WokStation.isWok. */
    // 0.11.2: fast path. isWok runs for every drawn block entity; reading the switch and the generation there cost
    // more than the registry lookup it replaces. Both are now checked once per frame or tick (span).
    private static int wokSpan = -1;
    private static boolean wokFast;

    public static Object wok(Supplier<?> supplier) {
        if (supplier == null) {
            return null;
        }
        int span = de.definitivtim.greasedgears.scope.Scopes.spanId;
        if (span == wokSpan && wokFast) {
            return wokBlock;
        }
        if (!wokOn() || !syncGeneration()) {
            wokFast = false;
            return supplier.get();
        }
        if (!wokResolved) {
            Object block = supplier.get();
            if (block == null) {
                wokFast = false;
                return null;
            }
            wokBlock = block;
            wokResolved = true;
        }
        // Only the render thread uses the fast path: it is the thread that draws block entities.
        if (de.definitivtim.greasedgears.scope.Scopes.inSpanOnClientThread()) {
            wokSpan = span;
            wokFast = true;
        }
        return wokBlock;
    }

    static int cachedStates() {
        return FIND.size();
    }
}
