// © 2026 DefinitivTim
package de.definitivtim.greasedgears.vista;

import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Keeps Flywheel's render origin where the main view put it while Vista renders a view.
 *
 * Flywheel (and Colorwheel, which builds on it) stores instance positions relative to a render origin. Each frame it
 * calls Engine.updateRenderOrigin with the frame's camera; if the camera is more than 256 blocks from the origin, the
 * origin moves to the camera, all instancers are cleared and all visuals are recreated. A Vista feed renders a full
 * frame with the camera of the view finder. If that camera is far from the player, the origin jumps to the feed camera
 * and back to the player in the next main frame: everything is recreated twice per feed frame and all meshes are
 * uploaded again.
 *
 * The same jump causes the black wedges on Sable sub-levels: Sable computes the transforms of its embedded Flywheel
 * visuals at the start of Flywheel's frame (RenderDispatcherImpl.onStartLevelRender, HEAD), relative to the origin at
 * that moment. Only afterwards the frame plan moves the origin. So in every frame in which the origin jumps, the
 * sub-level parts are drawn with transforms relative to the old origin, offset by the jump (hundreds of blocks), and
 * geometry ends up near or behind the camera: long dark wedges from the screen centre. With a distant feed camera
 * that happens in every feed frame and in the main frame right after it.
 *
 * While Vista renders a view, the origin move is skipped (updateRenderOrigin answers "not moved"). The feed then uses
 * the origin of the main view, Sable's transforms and the engine agree, and nothing is recreated. Positions stay
 * correct, they are only further from the origin, which costs a little float precision for very distant feed cameras.
 * Main frames move the origin as before.
 */
public final class OriginHold {
    private OriginHold() {}

    /** True if the origin move of this call should be skipped. */
    public static boolean hold() {
        boolean on;
        try {
            on = PerfConfig.vistaFeedMeshReuse();
        } catch (Throwable t) {
            on = false;
        }
        return on && VistaViews.inVistaView();
    }
}
