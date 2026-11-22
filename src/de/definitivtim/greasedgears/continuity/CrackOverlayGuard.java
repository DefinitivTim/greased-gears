// © 2026 DefinitivTim
package de.definitivtim.greasedgears.continuity;

import de.definitivtim.greasedgears.config.PerfConfig;

import de.definitivtim.greasedgears.Log;
import me.pepperbell.continuity.api.client.ContinuityFeatureStates;

/**
 * Switches Continuity's connected and emissive texture processing off while a block breaking overlay is drawn,
 * and back to its previous state afterwards.
 *
 * The crack overlay only needs the shape of the block model. With Continuity active, every face of every block that
 * is being broken runs through the connected texture processors on every frame, including block lookups in the
 * world. Fabric Continuity switches itself off for this pass; the NeoForge port 3.0.11 and Flerovium's fast breaking
 * renderer do not.
 */
public final class CrackOverlayGuard {
    private CrackOverlayGuard() {}

    private static final boolean PRESENT = continuityPresent();
    private static volatile boolean failed;
    private static volatile boolean announced;
    /** Per thread: nesting depth, connected textures were on, emissive textures were on. */
    private static final ThreadLocal<int[]> STATE = ThreadLocal.withInitial(() -> new int[3]);

    private static boolean continuityPresent() {
        try {
            Class.forName("me.pepperbell.continuity.api.client.ContinuityFeatureStates", false,
                    CrackOverlayGuard.class.getClassLoader());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    public static void begin() {
        if (!PRESENT || failed || !PerfConfig.crackGuard()) {
            return;
        }
        try {
            Calls.begin(STATE.get());
            if (!announced) {
                announced = true;
                Log.info("[Greased Gears] Continuity is skipped for block breaking overlays");
            }
        } catch (Throwable t) {
            failed = true;
            Log.info("[Greased Gears] Continuity guard for block breaking overlays disabled: " + t);
        }
    }

    public static void end() {
        if (!PRESENT) {
            return;
        }
        try {
            Calls.end(STATE.get());
        } catch (Throwable t) {
            failed = true;
        }
    }

    /** Separate class so Continuity types are only linked when Continuity is installed. */
    private static final class Calls {
        static void begin(int[] state) {
            if (state[0]++ == 0) {
                ContinuityFeatureStates states = ContinuityFeatureStates.get();
                ContinuityFeatureStates.FeatureState connected = states.getConnectedTexturesState();
                ContinuityFeatureStates.FeatureState emissive = states.getEmissiveTexturesState();
                state[1] = connected.isEnabled() ? 1 : 0;
                state[2] = emissive.isEnabled() ? 1 : 0;
                connected.disable();
                emissive.disable();
            }
        }

        static void end(int[] state) {
            if (state[0] > 0 && --state[0] == 0) {
                ContinuityFeatureStates states = ContinuityFeatureStates.get();
                if (state[1] == 1) {
                    states.getConnectedTexturesState().enable();
                }
                if (state[2] == 1) {
                    states.getEmissiveTexturesState().enable();
                }
            }
        }
    }
}
