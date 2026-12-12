// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.FlushWatch;
import net.minecraft.client.renderer.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Reports buffer requests of Minecraft's BufferSource to FlushWatch. Hands the render type back unchanged.
 * ModifyVariable instead of Inject so that no callback object is created for every request.
 */
@Mixin(targets = "net.minecraft.client.renderer.MultiBufferSource$BufferSource", remap = false)
public abstract class BufferSourceWatchMixin {

    @ModifyVariable(method = "getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;",
            at = @At("HEAD"), argsOnly = true, remap = false, require = 0)
    private RenderType dt$watchBuffer(RenderType type) {
        FlushWatch.onGetBuffer();
        return type;
    }
}
