// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.FlushWatch;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Reports buffer requests of Iris' FullyBufferedMultiBufferSource to FlushWatch (Iris overrides getBuffer without
 * calling super). Hands the render type back unchanged.
 */
@Pseudo
@Mixin(targets = "net.irisshaders.batchedentityrendering.impl.FullyBufferedMultiBufferSource", remap = false)
public abstract class IrisBufferSourceWatchMixin {

    @ModifyVariable(method = "getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;",
            at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private RenderType dt$watchBuffer(RenderType type) {
        FlushWatch.onGetBuffer();
        return type;
    }
}
