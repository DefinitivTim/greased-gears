// © 2026 DefinitivTim
package de.definitivtim.greasedgears.async;

import de.definitivtim.greasedgears.Log;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;

/**
 * Same answer as Async's ParallelProcessor.isThreadInPool(Thread.currentThread()), without building a stream
 * pipeline for every call. Async asks this for every random number of a LegacyRandomSource.
 */
public final class AsyncThreadCheck {
    private AsyncThreadCheck() {}

    private static boolean logged;

    public static boolean isCurrentThreadInPool(Map<String, Set<WeakReference<Thread>>> tracker) {
        if (!logged) {
            logged = true;
            Log.info("[Greased Gears] Async thread check: fast path is active");
        }
        Set<WeakReference<Thread>> threads = tracker.get("Async-Tick");
        if (threads == null || threads.isEmpty()) {
            return false;
        }
        Thread current = Thread.currentThread();
        for (WeakReference<Thread> ref : threads) {
            if (ref.get() == current) {
                return true;
            }
        }
        return false;
    }
}
