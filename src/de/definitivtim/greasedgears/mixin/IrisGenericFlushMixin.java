// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.definitivtim.greasedgears.flush.FlushWatch;
import de.definitivtim.greasedgears.flush.GenericFlushGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Generic flush guard (0.11.1) in Iris' FullyBufferedMultiBufferSource: notes the handed out buffers inside a render
 * stage window and skips endBatch() if none of them got a vertex, see GenericFlushGuard. The returned buffer is
 * passed on unchanged.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource", remap = false)
public abstract class IrisGenericFlushMixin {

    @ModifyReturnValue(method = "getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;",
            at = @At("RETURN"), remap = false, require = 0)
    private VertexConsumer dt$trackBuffer(VertexConsumer original) {
        GenericFlushGuard.onBuffer(original);
        if (FlushWatch.watching) {
            // 0.11.2: the Coasters and SeeU guards count vertices too instead of summing up bytes.
            FlushWatch.onBuffer(original);
        }
        return original;
    }

    @Inject(method = "endBatch()V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$genericFlushGuard(CallbackInfo ci) {
        if (GenericFlushGuard.maySkip()) {
            ci.cancel();
        }
    }
}
