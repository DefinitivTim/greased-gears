// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.seibel.distanthorizons.api.interfaces.override.rendering.IDhApiShaderProgram;
import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import com.seibel.distanthorizons.coreapi.DependencyInjection.ApiEventInjector;
import de.definitivtim.greasedgears.dh.ProgramBindGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Distant Horizons 3.4.1 (NeoForge class name with the Forgix suffix, Fabric name as fallback): the program bind and
 * the model offset uniform of every LOD buffer container are held back while Iris draws the pass with its own
 * program, see ProgramBindGuard.
 */
@Pseudo
@Mixin(targets = {"com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_neoforge",
        "com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram"}, remap = false)
public abstract class DhProgramBindMixin {

    @Inject(method = "render", at = @At("HEAD"), remap = false, require = 0)
    private void dt$bindPassStart(CallbackInfo ci) {
        ProgramBindGuard.passStart();
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false, require = 0)
    private void dt$bindPassEnd(CallbackInfo ci) {
        ProgramBindGuard.passEnd();
    }

    @Redirect(method = "render",
            at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/interfaces/override/rendering/IDhApiShaderProgram;bind()V", remap = false),
            remap = false, require = 0)
    private void dt$dhBind(IDhApiShaderProgram program) {
        ProgramBindGuard.dhBind(program);
    }

    @Redirect(method = "render",
            at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/interfaces/override/rendering/IDhApiShaderProgram;setModelOffsetPos(Lcom/seibel/distanthorizons/api/objects/math/DhApiVec3f;)V", remap = false),
            remap = false, require = 0)
    private void dt$dhModelOffset(IDhApiShaderProgram program, DhApiVec3f pos) {
        ProgramBindGuard.dhModelOffset(program, pos);
    }

    // ordinal 1: the "before buffer render" event inside the container loop (ordinal 0 is the "before render pass" event).
    @Redirect(method = "render",
            at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/coreapi/DependencyInjection/ApiEventInjector;fireAllEvents(Ljava/lang/Class;Ljava/lang/Object;)Z", ordinal = 1, remap = false),
            remap = false, require = 0)
    private boolean dt$bufferEvent(ApiEventInjector injector, Class<?> type, Object param) {
        return ProgramBindGuard.fireBufferEvent(injector, type, param);
    }
}
