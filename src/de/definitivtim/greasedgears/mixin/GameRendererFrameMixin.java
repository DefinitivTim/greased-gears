// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.GenericFlushGuard;
import de.definitivtim.greasedgears.sable.BeLightCache;
import de.definitivtim.greasedgears.scope.Scopes;
import de.definitivtim.greasedgears.vista.VistaViews;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Start and end of a game frame: stuck check of VistaViews (0.10), frame span for the frame caches and reset of the
 * generic flush guard window (0.11.1).
 */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer", remap = false)
public abstract class GameRendererFrameMixin {

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$vistaFrameStart(CallbackInfo ci) {
        VistaViews.onFrameStart();
        Scopes.frameStart();
        GenericFlushGuard.frameStart();
        BeLightCache.frameStart();
    }

    @Inject(method = "render(Lnet/minecraft/client/DeltaTracker;Z)V", at = @At("RETURN"), remap = false, require = 0)
    private void dt$frameDone(CallbackInfo ci) {
        Scopes.frameEnd();
    }
}
