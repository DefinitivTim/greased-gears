// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.scope.Scopes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Start and end of the world part of a frame (GameRenderer.renderLevel), for fancyMenuPoseStackGuard. Changes nothing. */
@Mixin(targets = "net.minecraft.client.renderer.GameRenderer", remap = false)
public abstract class GameRendererLevelMixin {

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$levelStart(CallbackInfo ci) {
        Scopes.levelStart();
    }

    @Inject(method = "renderLevel(Lnet/minecraft/client/DeltaTracker;)V", at = @At("RETURN"), remap = false, require = 0)
    private void dt$levelEnd(CallbackInfo ci) {
        Scopes.levelEnd();
    }
}
