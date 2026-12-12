// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.overpressure.CargoFlushGuard;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create: Overpressure 0.1.7.4: TubeSectionRenderer.renderCargo only flushes the main buffer source if it drew at
 * least one item, see CargoFlushGuard. All three hooks are needed; if one is missing the mixin plugin turns the guard
 * off and the flush always happens, as without this mod.
 */
@Pseudo
@Mixin(targets = "com.hwmods.overpressure.tube.TubeSectionRenderer", remap = false)
public abstract class OverpressureCargoFlushMixin {

    @Inject(method = "renderCargo", at = @At("HEAD"), remap = false, require = 0)
    private static void dt$cargoStart(RenderLevelStageEvent event, CallbackInfo ci) {
        CargoFlushGuard.begin();
    }

    @Inject(method = "renderCargo",
            at = @At(value = "INVOKE", target = "Lcom/hwmods/overpressure/PneumaticTubeRenderer;renderSectionCargo(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", remap = false),
            remap = false, require = 0)
    private static void dt$cargoDrawn(RenderLevelStageEvent event, CallbackInfo ci) {
        CargoFlushGuard.cargoDrawn();
    }

    @Redirect(method = "renderCargo",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", remap = false),
            remap = false, require = 0)
    private static void dt$flushGuard(MultiBufferSource.BufferSource source) {
        CargoFlushGuard.endBatch(source);
    }
}
