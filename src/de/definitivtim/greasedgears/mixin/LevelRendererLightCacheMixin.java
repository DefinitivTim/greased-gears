// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.sable.BeLightCache;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Light of a drawn block entity once per frame, see BeLightCache. Outside block entity drawing nothing changes. */
@Mixin(targets = "net.minecraft.client.renderer.LevelRenderer", remap = false)
public abstract class LevelRendererLightCacheMixin {

    @Inject(method = "getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void dt$beLight(BlockAndTintGetter level, BlockPos pos, CallbackInfoReturnable<Integer> cir) {
        if (pos == null) {
            return;
        }
        long key = pos.asLong();
        int cached = BeLightCache.lookup(level, key);
        if (cached != Integer.MIN_VALUE) {
            cir.setReturnValue(cached);
            return;
        }
        if (!BeLightCache.cacheableNow(level)) {
            return;
        }
        int value;
        BeLightCache.beginCompute();
        try {
            value = LevelRenderer.getLightColor(level, pos);
        } finally {
            BeLightCache.endCompute();
        }
        BeLightCache.store(key, value);
        cir.setReturnValue(value);
    }
}
