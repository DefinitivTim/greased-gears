// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.fancymenu.PoseStackGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** FancyMenu 3.x: active render rotation is not written while the world is drawn, see PoseStackGuard. */
@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.RenderRotationUtil", remap = false)
public abstract class FancyMenuRotationMixin {

    @Redirect(method = "setActiveRenderRotation_FancyMenu",
            at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;get()Ljava/lang/Object;", remap = false),
            remap = false, require = 0)
    private static Object dt$rotationTarget(ThreadLocal<?> local) {
        return PoseStackGuard.rotation(local);
    }
}
