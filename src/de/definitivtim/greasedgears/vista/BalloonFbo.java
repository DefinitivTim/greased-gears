// © 2026 DefinitivTim
package de.definitivtim.greasedgears.vista;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Create Aeronautics 1.3.3, ClientBalloonEffectRenderer.onRenderLevelStage (hot air effect inside balloons).
 *
 * Aeronautics only draws this effect without a shader pack. With a shader pack in use it frees its overlay framebuffer
 * (freeFbo) and returns. Vista renders live feeds without the shader pack (Vista option iris_off_hack). So with a feed
 * in view, every feed frame builds the framebuffer at window size (AdvancedFbo.Builder.build), and the next main frame
 * with shaders frees it again. That is not a leak, the old framebuffer is always freed first; it is constant
 * allocation and freeing of a window-sized color and depth texture, up to 10 times a second.
 *
 * Fix: in the "shader pack in use" case the framebuffer is kept instead of freed, as long as a Vista view was rendered in
 * the last 10 seconds and hot air rendering is switched on in Aeronautics' config. The next feed frame finds it with the
 * right size and uses it again. All other cases free it exactly as before: hot air rendering switched off, no level, no
 * balloons, window size changed, and also no Vista view for 10 seconds.
 */
public final class BalloonFbo {
    private BalloonFbo() {}

    static final long VISTA_RECENT_NS = 10_000_000_000L;

    /** True if the free in the "shaders in use" branch should be skipped. hotAirOn: Aeronautics' own config value. */
    public static boolean keep(boolean hotAirOn) {
        boolean on;
        try {
            on = HookStatus.balloonFboComplete && PerfConfig.balloonFboReuse();
        } catch (Throwable t) {
            on = false;
        }
        boolean keep = on && hotAirOn && VistaViews.recentlyActive(VISTA_RECENT_NS);
        if (keep) {
            VistaDebug.fboKept++;
        } else {
            VistaDebug.fboFreed++;
        }
        VistaDebug.maybeLog();
        return keep;
    }
}
