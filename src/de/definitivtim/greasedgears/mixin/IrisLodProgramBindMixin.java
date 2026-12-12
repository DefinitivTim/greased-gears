// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.dh.ProgramBindGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Iris 1.8.x: skips the bind of its DH program when it is still bound from the previous container, see ProgramBindGuard. */
@Pseudo
@Mixin(targets = "net.irisshaders.iris.compat.dh.IrisLodRenderProgram", remap = false)
public abstract class IrisLodProgramBindMixin {

    @Inject(method = "bind()V", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$irisBind(CallbackInfo ci) {
        if (ProgramBindGuard.irisBind(this)) {
            ci.cancel();
        }
    }
}
