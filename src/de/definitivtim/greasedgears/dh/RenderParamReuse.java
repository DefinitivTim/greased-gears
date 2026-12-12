// © 2026 DefinitivTim
package de.definitivtim.greasedgears.dh;

import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeBufferRenderEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;

/**
 * Switch dhRenderParamReuse (client, default on), 0.11.1.
 *
 * Distant Horizons 3.x fills the parameter object of its "before buffer render" API event again for every LOD buffer
 * it draws: all fields of the frame's render parameters including seven 4x4 matrices, two of them inverted and one
 * multiplied. Inside one terrain pass (one call of GlDhTerrainShaderProgram.render) these frame values never change,
 * only the model position of the buffer does.
 *
 * Now the full update runs for the first buffer of a pass; for every further buffer of the same pass with the same
 * source only the model position and the plain fields are set again (render pass, partial ticks, clip planes, world
 * Y offset, level wrapper, which DH clears after every event, render definition, fog flag). The matrices stay as they
 * are; they would be filled with the same numbers. Any listener (Iris) receives the same values as before.
 *
 * Render thread only. No DH setting is changed.
 */
public final class RenderParamReuse {
    private RenderParamReuse() {}

    private static DhApiRenderParam lastSource;
    private static DhApiBeforeBufferRenderEvent.EventParam lastTarget;

    /** Head of GlDhTerrainShaderProgram.render: a new pass, the next update is a full one. */
    public static void passStart() {
        lastSource = null;
        lastTarget = null;
    }

    /** Replaces EventParam.update(source, modelPos) in GlDhTerrainShaderProgram.render. */
    public static void update(DhApiBeforeBufferRenderEvent.EventParam target, DhApiRenderParam source, DhApiVec3f modelPos) {
        boolean reuse;
        try {
            reuse = target == lastTarget && source == lastSource && source != null
                    && HookStatus.dhRenderParamComplete && PerfConfig.dhRenderParamReuse();
        } catch (Throwable t) {
            reuse = false;
        }
        if (!reuse) {
            target.update(source, modelPos);
            lastSource = source;
            lastTarget = target;
            return;
        }
        target.renderPass = source.renderPass;
        target.renderDefinition = source.renderDefinition;
        target.partialTicks = source.partialTicks;
        target.nearClipPlane = source.nearClipPlane;
        target.farClipPlane = source.farClipPlane;
        target.worldYOffset = source.worldYOffset;
        target.clientLevelWrapper = source.clientLevelWrapper;
        target.vanillaFogEnabled = source.vanillaFogEnabled;
        target.modelPos = modelPos;
    }
}
