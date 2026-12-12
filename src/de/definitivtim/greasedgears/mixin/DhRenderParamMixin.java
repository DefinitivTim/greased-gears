// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeBufferRenderEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import de.definitivtim.greasedgears.dh.RenderParamReuse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Distant Horizons 3.x: frame values of the buffer event parameter filled once per terrain pass, see RenderParamReuse.
 *
 * 0.11.2: DH 3.4.1 is one jar for Fabric and NeoForge (Forgix). On NeoForge its platform classes are renamed with the
 * suffix "_neoforge" (META-INF/forgix mapping), so the class that really runs is GlDhTerrainShaderProgram_neoforge.
 * 0.11.1 only named the Fabric copy, which is never loaded on NeoForge, and Mixin stays silent for a @Pseudo target
 * that is never loaded. Both names are listed now.
 */
@Pseudo
@Mixin(targets = {"com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_neoforge",
        "com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram"}, remap = false)
public abstract class DhRenderParamMixin {

    @Inject(method = "render", at = @At("HEAD"), remap = false, require = 0)
    private void dt$passStart(CallbackInfo ci) {
        RenderParamReuse.passStart();
    }

    @Redirect(method = "render",
            at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/methods/events/abstractEvents/DhApiBeforeBufferRenderEvent$EventParam;update(Lcom/seibel/distanthorizons/api/methods/events/sharedParameterObjects/DhApiRenderParam;Lcom/seibel/distanthorizons/api/objects/math/DhApiVec3f;)V", remap = false),
            remap = false, require = 0)
    private void dt$reuseParam(DhApiBeforeBufferRenderEvent.EventParam target, DhApiRenderParam source, DhApiVec3f modelPos) {
        RenderParamReuse.update(target, source, modelPos);
    }
}
