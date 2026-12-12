// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.FlushGuards;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Create: Coasters Engineered 1.1.1: the flush after the linear motor fins is left to Iris' regular flush, see FlushGuards. */
@Pseudo
@Mixin(targets = "dev.jwaterfall.coastersengineered.client.LinearMotorFinRenderer", remap = false)
public abstract class CoastersEngineeredFlushMixin {

    @Redirect(method = "onRenderLevelStage",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", remap = false),
            remap = false, require = 0)
    private static void dt$finFlush(MultiBufferSource.BufferSource source) {
        FlushGuards.coastersEngineeredEndBatch(source);
    }
}
