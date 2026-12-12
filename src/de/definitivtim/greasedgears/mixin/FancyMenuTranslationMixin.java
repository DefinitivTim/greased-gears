// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.fancymenu.PoseStackGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** FancyMenu 3.x: active render translation is not written while the world is drawn, see PoseStackGuard. */
@Pseudo
@Mixin(targets = "de.keksuccino.fancymenu.util.rendering.RenderTranslationUtil", remap = false)
public abstract class FancyMenuTranslationMixin {

    @Redirect(method = "setActiveRenderTranslation_FancyMenu(FFF)V",
            at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;get()Ljava/lang/Object;", remap = false),
            remap = false, require = 0)
    private static Object dt$translationTarget(ThreadLocal<?> local) {
        return PoseStackGuard.translation(local);
    }
}
