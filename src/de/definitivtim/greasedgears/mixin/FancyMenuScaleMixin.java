// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.fancymenu.PoseStackGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** FancyMenu 3.x: active render scale is not written while the world is drawn, see PoseStackGuard. */
@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.RenderScaleUtil", remap = false)
public abstract class FancyMenuScaleMixin {

    @SuppressWarnings("rawtypes")
    @Redirect(method = "setActiveRenderScale_FancyMenu(F)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;set(Ljava/lang/Object;)V", remap = false),
            remap = false, require = 0)
    private static void dt$scaleTarget(ThreadLocal local, Object value) {
        PoseStackGuard.scale(local, value);
    }
}
