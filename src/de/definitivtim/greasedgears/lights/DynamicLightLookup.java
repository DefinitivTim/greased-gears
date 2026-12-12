// © 2026 DefinitivTim
package de.definitivtim.greasedgears.lights;

import de.definitivtim.greasedgears.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.core.BlockPos;
import toni.sodiumdynamiclights.DynamicLightSource;
import toni.sodiumdynamiclights.SodiumDynamicLights;

/**
 * getDynamicLightLevel(BlockPos) of Sodium Dynamic Lights, answered from the snapshot of 0.5 plus, inside a
 * RenderPhase on the render thread, a spatial index and a frame cache.
 *
 * Paths, each with its own switch:
 * - no light sources at all: 0 at once (part of the spatial index switch)
 * - render thread inside a frame or particle tick: frame cache, then spatial index
 * - Sodium chunk builder threads (0.8.1, GG-9): a shared spatial index of the current phase
 * - everything else (render thread during the client tick): the plain snapshot loop of 0.5
 * The test mode compares every 64th render thread answer with the original computation.
 */
public final class DynamicLightLookup {
    private DynamicLightLookup() {}

    /** Boxed 0.0, so the common "no dynamic light here" answer does not allocate. */
    public static final Double ZERO = Double.valueOf(0.0);

    /** Largest light radius the index accepts. Above that (a changed Sodium Dynamic Lights) the index stays off. */
    private static final double MAX_SUPPORTED_RADIUS = 15.0;

    /** Up to this many light sources the plain loop is as fast as the index, so the loop is used. Same result. */
    private static final int LINEAR_LIMIT = 48;

    /**
     * Safety margin on top of the light radius, in blocks. It only has to cover rounding in the distance
     * computation (far below a millionth of a block at world coordinates). Kept below one block, so the reach of a
     * lookup spans at most 2 sections per axis.
     */
    private static final double MARGIN_EPSILON = 1.0 / 64.0;

    private static DynamicLightIndex index;
    /**
     * Index for the chunk builder threads. Published by the render thread when it builds its own index, or built by
     * the first chunk builder thread that needs one for the current phase (under SHARED_LOCK, so only once).
     */
    private static volatile DynamicLightIndex shared;
    private static final Object SHARED_LOCK = new Object();
    /** Neighbourhood memo of the render thread. */
    private static final DynamicLightIndex.Memo RENDER_MEMO = new DynamicLightIndex.Memo();
    /**
     * Neighbourhood memo per chunk builder thread. Created once per thread, afterwards only read with get(), no set()
     * per lookup. The chunk builder threads live as long as the client, so these few memos do not pile up.
     */
    private static final ThreadLocal<DynamicLightIndex.Memo> WORKER_MEMO = ThreadLocal.withInitial(DynamicLightIndex.Memo::new);
    private static volatile double margin = Double.NaN;
    private static volatile boolean marginFailed;
    private static boolean indexAnnounced;
    private static volatile boolean sharedAnnounced;
    private static boolean cacheAnnounced;

    // Test mode, render thread only.
    private static int verifyCounter;
    private static long verifyChecked;
    private static long verifyDeviations;
    private static int verifyLogged;
    private static long verifyNextSummary;
    private static boolean verifyAnnounced;

    public static double lookup(BlockPos pos, DynamicLightSource[] sources, Set<DynamicLightSource> live,
            ReentrantReadWriteLock lock) {
        boolean inPhase = RenderPhase.inPhase();
        double result = compute(pos, sources, inPhase);
        if (RenderPhase.verify() && RenderPhase.onRenderThread()) {
            verify(pos, result, live, lock, inPhase);
        }
        return result;
    }

    private static double compute(BlockPos pos, DynamicLightSource[] sources, boolean inPhase) {
        boolean useIndex = RenderPhase.spatialIndex();
        if (useIndex && sources.length == 0) {
            return 0.0;
        }
        if (!inPhase) {
            if (useIndex && sources.length > LINEAR_LIMIT && RenderPhase.chunkBuilderIndex() && !RenderPhase.onRenderThread()) {
                DynamicLightIndex s = sharedIndex(sources);
                if (s != null) {
                    return clamp(s.query(pos, margin, WORKER_MEMO.get()));
                }
            }
            return linear(pos, sources);
        }
        boolean useCache = RenderPhase.frameCache();
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        if (useCache) {
            LightFrameCache.sync(sources, RenderPhase.phase());
            double cached = LightFrameCache.get(x, y, z);
            if (cached == cached) {
                return cached;
            }
            if (!cacheAnnounced) {
                cacheAnnounced = true;
                Log.info("[Greased Gears] dynamic lights frame cache is active");
            }
        }
        double result;
        DynamicLightIndex idx = useIndex && sources.length > LINEAR_LIMIT ? index(sources) : null;
        if (idx != null) {
            result = clamp(idx.query(pos, margin, RENDER_MEMO));
        } else {
            result = linear(pos, sources);
        }
        if (useCache) {
            LightFrameCache.put(x, y, z, result);
        }
        return result;
    }

    /** Same clamp as Mth.clamp(value, 0.0, 15.0) at the end of getDynamicLightLevel. */
    private static double clamp(double value) {
        return value < 0.0 ? 0.0 : Math.min(value, 15.0);
    }

    /** The loop of getDynamicLightLevel over the snapshot, as in 0.5. */
    static double linear(BlockPos pos, DynamicLightSource[] sources) {
        double result = 0.0;
        for (int i = 0; i < sources.length; i++) {
            result = SodiumDynamicLights.maxDynamicLightLevel(pos, sources[i], result);
        }
        return clamp(result);
    }

    /** Index for this snapshot and phase, built on first use. Null if the reach of a light is unknown. */
    private static DynamicLightIndex index(DynamicLightSource[] sources) {
        if (!(margin == margin) && !readMargin()) {
            return null;
        }
        DynamicLightIndex idx = index;
        int phase = RenderPhase.phase();
        if (idx == null || idx.owner != sources || idx.phase != phase) {
            idx = DynamicLightIndex.build(sources, phase);
            index = idx;
            shared = idx;
            if (!indexAnnounced) {
                indexAnnounced = true;
                Log.info("[Greased Gears] dynamic lights spatial index is active");
            }
        }
        return idx;
    }

    /**
     * Index for a chunk builder thread. Only an index of the current phase is used: it was built at or after the start
     * of this frame or particle tick, so it already knows where every light source moved in the last client tick.
     * When a light source moves, Sodium Dynamic Lights schedules a rebuild of the sections around its old and new
     * position, and that rebuild runs with an index that knows the new position. Built at most once per phase.
     */
    private static DynamicLightIndex sharedIndex(DynamicLightSource[] sources) {
        if (!(margin == margin) && !readMargin()) {
            return null;
        }
        int phase = RenderPhase.phase();
        DynamicLightIndex s = shared;
        if (s != null && s.owner == sources && s.phase == phase) {
            return s;
        }
        synchronized (SHARED_LOCK) {
            phase = RenderPhase.phase();
            s = shared;
            if (s == null || s.owner != sources || s.phase != phase) {
                s = DynamicLightIndex.build(sources, phase);
                shared = s;
            }
        }
        if (!sharedAnnounced) {
            sharedAnnounced = true;
            Log.info("[Greased Gears] dynamic lights spatial index for chunk building is active");
        }
        return s;
    }

    /**
     * Reads MAX_RADIUS from Sodium Dynamic Lights (7.75 in 1.0.9), the distance beyond which a source adds nothing.
     * A small margin covers rounding. If the value cannot be read or is larger than 15 blocks, the index stays
     * off and the plain loop is used, so a changed Sodium Dynamic Lights can never lose a light.
     */
    private static synchronized boolean readMargin() {
        if (margin == margin) {
            return true;
        }
        if (marginFailed) {
            return false;
        }
        try {
            Field f = SodiumDynamicLights.class.getDeclaredField("MAX_RADIUS");
            if (!Modifier.isStatic(f.getModifiers()) || f.getType() != double.class) {
                throw new IllegalStateException("MAX_RADIUS is not a static double");
            }
            f.setAccessible(true);
            double radius = f.getDouble(null);
            if (!(radius > 0.0) || radius > MAX_SUPPORTED_RADIUS) {
                throw new IllegalStateException("MAX_RADIUS = " + radius);
            }
            margin = radius + MARGIN_EPSILON;
            return true;
        } catch (Throwable t) {
            marginFailed = true;
            Log.warn("[Greased Gears] Sodium Dynamic Lights: light radius could not be read (" + t
                    + "), the spatial index stays off. Frame cache and snapshot still work.");
            return false;
        }
    }

    /** Original computation: the live set under the read lock, like getDynamicLightLevel without this mod. */
    private static double original(BlockPos pos, Set<DynamicLightSource> live, ReentrantReadWriteLock lock) {
        double result = 0.0;
        lock.readLock().lock();
        try {
            for (DynamicLightSource source : live) {
                result = SodiumDynamicLights.maxDynamicLightLevel(pos, source, result);
            }
        } finally {
            lock.readLock().unlock();
        }
        return clamp(result);
    }

    private static void verify(BlockPos pos, double fast, Set<DynamicLightSource> live, ReentrantReadWriteLock lock,
            boolean inPhase) {
        if ((++verifyCounter & 63) != 0) {
            return;
        }
        if (!verifyAnnounced) {
            verifyAnnounced = true;
            verifyNextSummary = System.nanoTime() + 30_000_000_000L;
            Log.info("[Greased Gears] dynamic lights test mode is on: every 64th lookup on the render thread is compared with the original");
        }
        double expected = original(pos, live, lock);
        verifyChecked++;
        if (Double.doubleToLongBits(expected) != Double.doubleToLongBits(fast)) {
            verifyDeviations++;
            if (verifyLogged < 20) {
                verifyLogged++;
                Log.warn("[Greased Gears] dynamic lights deviation at " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                        + ": original " + expected + ", fast " + fast + " (in frame or particle tick: " + inPhase
                        + ", index: " + RenderPhase.spatialIndex() + ", frame cache: " + RenderPhase.frameCache() + ")");
            }
        }
        long now = System.nanoTime();
        if (now - verifyNextSummary >= 0L) {
            verifyNextSummary = now + 30_000_000_000L;
            Log.info("[Greased Gears] dynamic lights test mode: " + verifyChecked + " lookups compared, "
                    + verifyDeviations + " deviations");
        }
    }
}
