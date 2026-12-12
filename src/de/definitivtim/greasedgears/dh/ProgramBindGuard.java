// © 2026 DefinitivTim
package de.definitivtim.greasedgears.dh;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiShaderProgram;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import com.seibel.distanthorizons.coreapi.DependencyInjection.ApiEventInjector;
import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Switch dhIrisProgramBindGuard (client, default on), 0.11.2.
 *
 * Distant Horizons 3.4.1 does this for every LOD buffer container of a terrain pass (GlDhTerrainShaderProgram.render):
 * bind its program (glUseProgram plus its vertex array), write its model offset uniform, fire the "before buffer render"
 * API event, then draw. With a shader pack, Iris' listener of that event binds its own LOD program (glUseProgram plus
 * blend overrides) and writes its own model position uniform. So per container the program is switched twice and the
 * DH uniform is written into a program that does not draw.
 *
 * What this class does, per pass:
 * - The first container goes the normal way. If Iris bound its program during that container's event, Iris has taken
 *   over this pass (its choice depends only on the pass and the shadow state, both fixed inside a pass).
 * - For the next containers, DH's bind and DH's uniform write are held back. The vertex array of the first bind stays
 *   bound (nothing in between changes it). In the event Iris' bind is skipped when its program is the one bound for the
 *   previous container, because then it is still bound and its blend state still applies; Iris' model position
 *   uniform is written as before.
 * - If Iris does not bind in an event where DH's bind was held back, DH's bind and uniform are done right after the
 *   event, before the draw, exactly as DH would have left them. The next container then goes the normal way again.
 *
 * Render thread only. No DH or Iris setting is changed.
 */
public final class ProgramBindGuard {
    private ProgramBindGuard() {}

    private static boolean inPass;
    private static boolean active;
    private static boolean irisTookOver;
    private static Object firstDhProgram;

    private static boolean dhHeld;
    private static IDhApiShaderProgram heldProgram;
    private static DhApiVec3f heldPos;
    private static boolean heldPosSet;

    private static boolean inBufferEvent;
    private static boolean irisBoundInEvent;
    private static Object lastIrisProgram;

    /** Counters for the debug test, not used by the game. */
    static int dhBindsHeld, irisBindsSkipped, lateDhBinds;

    /** Head of the terrain pass. */
    public static void passStart() {
        inPass = true;
        boolean on;
        try {
            on = HookStatus.dhBindGuardComplete && PerfConfig.dhIrisProgramBindGuard();
        } catch (Throwable t) {
            on = false;
        }
        active = on;
        irisTookOver = false;
        firstDhProgram = null;
        dhHeld = false;
        heldProgram = null;
        heldPos = null;
        heldPosSet = false;
        inBufferEvent = false;
        lastIrisProgram = null;
    }

    /** Return of the terrain pass. */
    public static void passEnd() {
        inPass = false;
        active = false;
        heldProgram = null;
        heldPos = null;
        firstDhProgram = null;
        lastIrisProgram = null;
    }

    /** Replaces program.bind() for a container. */
    public static void dhBind(IDhApiShaderProgram program) {
        if (active && inPass && irisTookOver && program != null && program == firstDhProgram) {
            dhHeld = true;
            heldProgram = program;
            heldPosSet = false;
            dhBindsHeld++;
            return;
        }
        dhHeld = false;
        if (firstDhProgram == null) {
            firstDhProgram = program;
        }
        program.bind();
    }

    /** Replaces program.setModelOffsetPos(pos) for a container. */
    public static void dhModelOffset(IDhApiShaderProgram program, DhApiVec3f pos) {
        if (dhHeld && program == heldProgram) {
            heldPos = pos;
            heldPosSet = true;
            return;
        }
        program.setModelOffsetPos(pos);
    }

    /** Replaces the firing of the "before buffer render" event for a container. */
    public static boolean fireBufferEvent(ApiEventInjector injector, Class<?> type, Object param) {
        inBufferEvent = true;
        irisBoundInEvent = false;
        boolean result;
        try {
            result = injector.fireAllEvents(type, param);
        } finally {
            inBufferEvent = false;
        }
        if (dhHeld && !irisBoundInEvent) {
            // Iris did not take over this container: leave the state exactly as DH would have.
            dhHeld = false;
            lateDhBinds++;
            heldProgram.bind();
            if (heldPosSet) {
                heldProgram.setModelOffsetPos(heldPos);
            }
            lastIrisProgram = null;
        }
        if (inPass) {
            irisTookOver = active && irisBoundInEvent;
        }
        return result;
    }

    /** Head of IrisLodRenderProgram.bind(). True means: skip it, the program is still bound. */
    public static boolean irisBind(Object irisProgram) {
        if (!inBufferEvent) {
            lastIrisProgram = null;
            return false;
        }
        irisBoundInEvent = true;
        boolean skip = active && dhHeld && irisProgram == lastIrisProgram;
        lastIrisProgram = irisProgram;
        if (skip) {
            irisBindsSkipped++;
        }
        return skip;
    }
}
