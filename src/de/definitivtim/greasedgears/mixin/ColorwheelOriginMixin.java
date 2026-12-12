// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.vista.OriginHold;
import de.definitivtim.greasedgears.vista.VistaDebug;
import net.minecraft.client.Camera;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Colorwheel 1.3.3: keep the render origin while Vista renders a view, see OriginHold. */
@Pseudo
@Mixin(targets = "dev.djefrey.colorwheel.engine.ClrwlEngine", remap = false)
public abstract class ColorwheelOriginMixin {

    @Shadow(remap = false)
    private BlockPos renderOrigin;

    @Shadow(remap = false)
    @Final
    private int sqrMaxOriginDistance;

    @Inject(method = "updateRenderOrigin(Lnet/minecraft/client/Camera;)Z", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$holdOrigin(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        if (!OriginHold.hold()) {
            return;
        }
        if (VistaDebug.on()) {
            try {
                // Count only calls in which the origin would really have moved, so the log shows whether this is the cause.
                Vec3 p = camera.getPosition();
                double dx = renderOrigin.getX() - p.x, dy = renderOrigin.getY() - p.y, dz = renderOrigin.getZ() - p.z;
                if (dx * dx + dy * dy + dz * dz > sqrMaxOriginDistance) {
                    VistaDebug.originHeld++;
                }
                VistaDebug.maybeLog();
            } catch (Throwable ignored) {
                // debug only
            }
        }
        cir.setReturnValue(false);
    }

    @Inject(method = "updateRenderOrigin(Lnet/minecraft/client/Camera;)Z", at = @At("RETURN"), remap = false, require = 0)
    private void dt$countOrigin(Camera camera, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (Boolean.TRUE.equals(cir.getReturnValue())) {
                VistaDebug.originMoved++;
            }
            VistaDebug.maybeLog();
        } catch (Throwable ignored) {
            // debug only
        }
    }
}
