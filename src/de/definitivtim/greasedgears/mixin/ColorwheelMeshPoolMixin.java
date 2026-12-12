// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.vista.MeshGrace;
import de.definitivtim.greasedgears.vista.VistaDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Colorwheel 1.3.3: counts full mesh uploads for the Vista debug log (0.10). 0.11.1: at the start of every flush the
 * held mesh references of MeshGrace are checked, and everything held is given back before the pool is deleted.
 */
@Pseudo
@Mixin(targets = "dev.djefrey.colorwheel.engine.ClrwlMeshPool", remap = false)
public abstract class ColorwheelMeshPoolMixin {

    @Inject(method = "uploadAll()V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$countUpload(CallbackInfo ci) {
        VistaDebug.meshUploads++;
        VistaDebug.maybeLog();
    }

    @Inject(method = "flush()V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$expireHeld(CallbackInfo ci) {
        MeshGrace.expire();
    }

    @Inject(method = "delete()V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$releaseHeld(CallbackInfo ci) {
        MeshGrace.releaseAll();
    }
}
