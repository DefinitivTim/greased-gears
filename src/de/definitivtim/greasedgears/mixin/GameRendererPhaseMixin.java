// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.lights.RenderPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks one rendered frame (shadow pass, main pass, GUI) as a RenderPhase for the dynamic lights fixes. */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer", remap = false)
public abstract class GameRendererPhaseMixin {

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$frameStart(CallbackInfo ci) {
        RenderPhase.begin();
    }

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"), remap = false, require = 0)
    private void dt$frameEnd(CallbackInfo ci) {
        RenderPhase.end();
    }
}
