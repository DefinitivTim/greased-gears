// © 2026 DefinitivTim
package de.definitivtim.greasedgears.celestials;

import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Enhanced Celestials asks "which lunar event is active right now?" for every spawn check, several thousand times
 * per tick, and answers it by walking the whole schedule each time. The answer only depends on the day time and on
 * the schedule, so it is kept for the current day time and dropped whenever the schedule changes.
 */
public final class LunarCache {
    private static volatile boolean announced;

    private LunarCache() {}

    /** One cached answer. Replaced as a whole, so a reader never sees half of it. */
    public static final class Entry {
        public final long dayTime;
        public final int epoch;
        public final Object value;

        public Entry(long dayTime, int epoch, Object value) {
            this.dayTime = dayTime;
            this.epoch = epoch;
            this.value = value;
        }
    }

    public static boolean enabled() {
        boolean on = PerfConfig.celestialsCache();
        if (on && !announced) {
            announced = true;
            Log.info("[Greased Gears] Enhanced Celestials lunar event cache is active");
        }
        return on;
    }
}
