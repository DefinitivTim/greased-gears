// © 2026 DefinitivTim
package de.definitivtim.greasedgears.loconautics;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Switch loconauticsSpeedCheckGuard (common, default on), 0.11.1.
 *
 * Loconautics hooks into the start of Create's KineticBlockEntity.getSpeed and asks TrainActorControls.isDisabled for
 * every kinetic block entity, on the server, on the client and on Flywheel's worker threads. Its first real step is
 * "is this block contraption controlled" (block, item, item tag Create:contraption_controlled), which is false for
 * nearly every machine and then ends the check.
 *
 * That answer only depends on the block state and the item tags. It is now remembered on the block state itself (one
 * int per state, written by BlockStateControlledMixin) together with a tag generation. Every tag reload (joining a
 * world, /reload, datapacks; server and client) starts a new generation, so the next ask computes it again with
 * Loconautics' own method. The rest of the check (sub-level and train state) is not cached: it can change inside a
 * tick, so it still runs every time for the few controlled blocks.
 */
public final class ControlledCache {
    private ControlledCache() {}

    /** Starts at 1, so 0 in a state means "not known yet". */
    private static volatile int generation = 1;

    private static volatile boolean disabled;

    /** Without the tag reload listener the cache would never start over: then it stays off. */
    public static void disable() {
        disabled = true;
    }

    /** A tag reload: all remembered answers are stale. */
    public static void invalidate() {
        generation++;
    }

    public static boolean active() {
        try {
            return !disabled && HookStatus.loconauticsComplete && HookStatus.controlledFieldReady && PerfConfig.loconauticsSpeedCheckGuard();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Remembered answer for this state, or -1 if unknown or from an older tag generation. */
    public static int lookup(Object state) {
        if (!(state instanceof ControlledHolder)) {
            return -1;
        }
        int v = ((ControlledHolder) state).greasedgears$controlled();
        if (v == 0 || (v >>> 1) != generation) {
            return -1;
        }
        return v & 1;
    }

    public static void store(Object state, boolean controlled) {
        if (state instanceof ControlledHolder) {
            ((ControlledHolder) state).greasedgears$setControlled((generation << 1) | (controlled ? 1 : 0));
        }
    }

    /** Added to block states by BlockStateControlledMixin. */
    public interface ControlledHolder {
        int greasedgears$controlled();

        void greasedgears$setControlled(int value);
    }
}
