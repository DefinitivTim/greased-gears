// © 2026 DefinitivTim
package de.definitivtim.greasedgears.lights;

import de.definitivtim.greasedgears.Log;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import toni.sodiumdynamiclights.DynamicLightSource;

/**
 * Sodium Dynamic Lights takes a read lock and walks a HashSet for every single light lookup, tens of thousands of
 * times per frame. The set only changes when a light source appears or disappears. This keeps an array copy of the
 * set that is rebuilt after such a change, so lookups read the array without a lock.
 *
 * The version counter is raised after every change of the set. A copy is only used while its version is current, so a
 * copy taken while the set was being changed is thrown away at the next lookup.
 */
public final class LightSourceSnapshot {
    private LightSourceSnapshot() {}

    private static final DynamicLightSource[] NONE = new DynamicLightSource[0];
    private static final AtomicInteger VERSION = new AtomicInteger();
    private static volatile Holder holder;
    private static volatile boolean announced;

    private static final class Holder {
        final int version;
        final DynamicLightSource[] sources;

        Holder(int version, DynamicLightSource[] sources) {
            this.version = version;
            this.sources = sources;
        }
    }

    /** Called after the set of light sources was changed. */
    public static void changed() {
        VERSION.incrementAndGet();
    }

    public static DynamicLightSource[] get(Set<DynamicLightSource> sources, ReentrantReadWriteLock lock) {
        int version = VERSION.get();
        Holder current = holder;
        if (current != null && current.version == version) {
            return current.sources;
        }
        DynamicLightSource[] copy;
        lock.readLock().lock();
        try {
            copy = sources.toArray(NONE);
        } finally {
            lock.readLock().unlock();
        }
        holder = new Holder(version, copy);
        if (!announced) {
            announced = true;
            Log.info("[Greased Gears] dynamic lights snapshot is active");
        }
        return copy;
    }
}
