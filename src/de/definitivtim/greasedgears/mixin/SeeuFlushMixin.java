// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.FlushGuards;
import de.definitivtim.greasedgears.flush.FlushWatch;
import net.minecraft.client.renderer.MultiBufferSource;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SeeU 0.9.6: FarPlayerRenderer.render draws far players at AFTER_ENTITIES and then always calls endBatch(), also
 * when there is no far player (always in singleplayer). Only the flush is skipped if SeeU drew nothing (see
 * FlushWatch); the clean-up of SeeU after the flush still runs every frame.
 */
@Pseudo
@Mixin(targets = "dev.keryeshka.voxyseeu.neoforge.client.FarPlayerRenderer", remap = false)
public abstract class SeeuFlushMixin {

    // Opens the watch right after the stage check of the handler (first Minecraft.getInstance() call), so the byte
    // count is only read once per frame and not for every render stage.
    @Inject(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getInstance()Lnet/minecraft/client/Minecraft;", ordinal = 0, remap = false),
            remap = false, require = 0)
    private void dt$watchStart(RenderLevelStageEvent event, CallbackInfo ci) {
        FlushWatch.begin();
    }

    @Redirect(method = "render",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", remap = false),
            remap = false, require = 0)
    private void dt$flushGuard(MultiBufferSource.BufferSource source) {
        FlushGuards.seeuEndBatch(source);
    }

    @Inject(method = "render", at = @At("RETURN"), remap = false, require = 0)
    private void dt$watchEnd(RenderLevelStageEvent event, CallbackInfo ci) {
        FlushWatch.end();
    }
}
