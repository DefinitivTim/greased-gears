// © 2026 DefinitivTim
package de.definitivtim.greasedgears.vista;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Tells whether Vista is rendering one of its views (television live feed, mirror) right now.
 *
 * Only uses Vista's public method VistaLevelRenderer.isRenderingLiveFeed(), which is true while Vista's render stack is
 * not empty (feeds and mirrors). Vista itself is not patched. The method is looked up once by name; without Vista
 * everything here answers false.
 *
 * Safety: at the start of a game frame (GameRenderer.render, HEAD) no Vista view can be in progress. If Vista still reports one there (its stack got stuck after an error), this class answers false
 * until Vista reports no view at a frame start again. So a stuck Vista can never keep the fixes active in the main view.
 *
 * Render thread only.
 */
public final class VistaViews {
    private VistaViews() {}

    private static final String VISTA_RENDERER = "net.mehvahdjukaar.vista.client.renderer.VistaLevelRenderer";

    private static boolean looked;
    private static MethodHandle isRendering;
    private static boolean stuck;
    private static long lastSeenNanos;

    private static MethodHandle handle() {
        if (!looked) {
            looked = true;
            try {
                Class<?> c = Class.forName(VISTA_RENDERER, false, VistaViews.class.getClassLoader());
                isRendering = MethodHandles.publicLookup().findStatic(c, "isRenderingLiveFeed", MethodType.methodType(boolean.class));
            } catch (Throwable t) {
                isRendering = null;
            }
        }
        return isRendering;
    }

    private static boolean raw() {
        MethodHandle h = handle();
        if (h == null) {
            return false;
        }
        try {
            return (boolean) h.invokeExact();
        } catch (Throwable t) {
            return false;
        }
    }

    /** Start of a game frame (GameRenderer.render). */
    public static void onFrameStart() {
        stuck = raw();
    }

    /** True while Vista renders a view. Remembers the time for recentlyActive(). */
    public static boolean inVistaView() {
        if (stuck) {
            return false;
        }
        boolean in = raw();
        if (in) {
            lastSeenNanos = System.nanoTime();
        }
        return in;
    }

    /** True if a Vista view was rendered within the given time. */
    public static boolean recentlyActive(long withinNanos) {
        return lastSeenNanos != 0 && System.nanoTime() - lastSeenNanos < withinNanos;
    }

    /** True if Vista is installed (its renderer class was found). */
    public static boolean present() {
        return handle() != null;
    }
}
