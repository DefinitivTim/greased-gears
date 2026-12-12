// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.sable.BeLightCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks the time a block entity is drawn (BlockEntityRenderDispatcher.setupAndRender), for BeLightCache. Changes nothing. */
@Mixin(targets = "net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher", remap = false)
public abstract class BlockEntityLightSpanMixin {

    @Inject(method = "setupAndRender", at = @At("HEAD"), remap = false, require = 0)
    private static void dt$beLightStart(CallbackInfo ci) {
        BeLightCache.beStart();
    }

    @Inject(method = "setupAndRender", at = @At("RETURN"), remap = false, require = 0)
    private static void dt$beLightEnd(CallbackInfo ci) {
        BeLightCache.beEnd();
    }
}
