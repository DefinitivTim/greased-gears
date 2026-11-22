// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.create.SmallPartsCull;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Create 6.0.10: optional distance limit, see SmallPartsCull. */
@Pseudo
@Mixin(targets = "com.simibubi.create.content.kinetics.crafter.MechanicalCrafterRenderer", remap = false)
public abstract class CreateCrafterRendererMixin {

    @Inject(method = "renderItems", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$limitByDistance(com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity be, float partialTicks, PoseStack ms,
            MultiBufferSource buffer, int light, int overlay, CallbackInfo ci) {
        if (SmallPartsCull.skip(be, PerfConfig.KIND_CRAFTER)) {
            ci.cancel();
        }
    }
}
