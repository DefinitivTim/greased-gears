// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.vista.OriginHold;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Flywheel 1.0.6 (without shader pack): keep the render origin while Vista renders a view, see OriginHold. */
@Pseudo
@Mixin(targets = "dev.engine_room.flywheel.backend.engine.EngineImpl", remap = false)
public abstract class FlywheelOriginMixin {

    @Inject(method = "updateRenderOrigin(Lnet/minecraft/client/Camera;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$holdOrigin(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        if (OriginHold.hold()) {
            cir.setReturnValue(false);
        }
    }
}
