// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.vista.BalloonFbo;
import de.definitivtim.greasedgears.vista.VistaViews;
import dev.eriksonn.aeronautics.config.AeroConfig;
import foundry.veil.api.event.VeilRenderLevelStageEvent;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create Aeronautics 1.3.3: keep the hot air overlay framebuffer while Vista feeds alternate with shader frames, see
 * BalloonFbo. Only the first freeFbo() call (the "config off or shader pack in use" branch) is redirected.
 */
@Pseudo
@Mixin(targets = "dev.eriksonn.aeronautics.content.blocks.hot_air.balloon.effect.ClientBalloonEffectRenderer", remap = false)
public abstract class AeronauticsBalloonFboMixin {

    @Shadow(remap = false)
    private static void freeFbo() {
    }

    @Redirect(method = "onRenderLevelStage",
            at = @At(value = "INVOKE", target = "Ldev/eriksonn/aeronautics/content/blocks/hot_air/balloon/effect/ClientBalloonEffectRenderer;freeFbo()V", ordinal = 0, remap = false),
            remap = false, require = 0)
    private static void dt$keepFbo() {
        boolean hotAirOn;
        try {
            hotAirOn = Boolean.TRUE.equals(AeroConfig.client().enableHotAirRendering.get());
        } catch (Throwable t) {
            hotAirOn = false;
        }
        if (!BalloonFbo.keep(hotAirOn)) {
            freeFbo();
        }
    }

    // Reached only when the effect is actually drawn (no shader pack), so in feed frames: notes the Vista view.
    @Inject(method = "onRenderLevelStage",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;getInstance()Lnet/minecraft/client/Minecraft;", ordinal = 0, remap = false),
            remap = false, require = 0)
    private static void dt$noteView(VeilRenderLevelStageEvent.Stage stage, Matrix4fc a, Matrix4fc b, int i, CallbackInfo ci) {
        VistaViews.inVistaView();
    }
}
