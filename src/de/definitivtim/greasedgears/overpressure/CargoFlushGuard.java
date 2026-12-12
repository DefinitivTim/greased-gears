// © 2026 DefinitivTim
package de.definitivtim.greasedgears.overpressure;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.Log;
import de.definitivtim.greasedgears.config.PerfConfig;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Create: Overpressure 0.1.7.4 draws the items travelling through tube sections in TubeSectionRenderer.renderCargo,
 * once per frame after the block entities. At the end it always calls endBatch() on the main buffer source, even if
 * not a single item was drawn. With Iris that flush draws everything buffered so far (entities, block entities) as a
 * separate pass, in the middle of the frame.
 *
 * This guard keeps the flush whenever renderCargo drew at least one item, exactly as before. If nothing was drawn,
 * the flush is skipped and the buffered content is drawn where it would be drawn without Overpressure: at the next
 * regular flush of Minecraft or Iris. Nothing is left out.
 *
 * Only called on the render thread, so plain fields are enough. Switch: overpressureFlushGuard.
 */
public final class CargoFlushGuard {
    private CargoFlushGuard() {}

    private static boolean drew;
    private static boolean logged;

    /** Start of renderCargo. */
    public static void begin() {
        drew = false;
    }

    /** Right before an item is drawn. */
    public static void cargoDrawn() {
        drew = true;
    }

    /** Replaces the endBatch() call at the end of renderCargo. */
    public static void endBatch(MultiBufferSource.BufferSource source) {
        boolean skip = false;
        try {
            skip = !drew && HookStatus.overpressureComplete && PerfConfig.overpressureFlushGuard();
        } catch (Throwable t) {
            skip = false;
        }
        boolean drewNow = drew;
        drew = false;
        try {
            de.definitivtim.greasedgears.flush.FlushDebug.report(de.definitivtim.greasedgears.flush.FlushDebug.OVERPRESSURE, skip,
                    skip ? "no cargo drawn" : (drewNow ? "cargo drawn" : (HookStatus.overpressureComplete ? "switch off" : "hooks missing, guard disabled")));
        } catch (Throwable ignored) {
            // debug output must never break the frame
        }
        if (skip) {
            if (!logged) {
                logged = true;
                try {
                    Log.info("[Greased Gears] Overpressure cargo flush guard is active");
                } catch (Throwable ignored) {
                    // logging must never break the frame
                }
            }
            return;
        }
        de.definitivtim.greasedgears.flush.GenericFlushGuard.passThroughEndBatch(source);
    }
}
