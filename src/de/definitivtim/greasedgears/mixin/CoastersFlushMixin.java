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
 * Create: Simulated Coasters 0.1.6: SimulatedCoastersClient.onRenderLevelAfterBlockEntities draws carts, couplings,
 * chain lifts and balloon tethers into the main buffer source and then always calls endBatch(). The flush is only
 * skipped if the handler wrote no bytes into the buffer source (with Iris) or asked for no buffer (without Iris), see
 * FlushWatch. Coasters asks for a solid buffer in every frame even without couplings, so asking alone does not count.
 */
@Pseudo
@Mixin(targets = "dev.silvergold.simulatedcoasters.SimulatedCoastersClient", remap = false)
public abstract class CoastersFlushMixin {

    // Opens the watch right after the stage check of the handler (first Minecraft.getInstance() call), so the byte
    // count is only read once per frame and not for every render stage.
    @Inject(method = "onRenderLevelAfterBlockEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getInstance()Lnet/minecraft/client/Minecraft;", ordinal = 0, remap = false),
            remap = false, require = 0)
    private static void dt$watchStart(RenderLevelStageEvent event, CallbackInfo ci) {
        FlushWatch.begin();
    }

    @Redirect(method = "onRenderLevelAfterBlockEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", remap = false),
            remap = false, require = 0)
    private static void dt$flushGuard(MultiBufferSource.BufferSource source) {
        FlushGuards.coastersEndBatch(source);
    }

    @Inject(method = "onRenderLevelAfterBlockEntities", at = @At("RETURN"), remap = false, require = 0)
    private static void dt$watchEnd(RenderLevelStageEvent event, CallbackInfo ci) {
        FlushWatch.end();
    }
}
