// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.diegesis.StationCache;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Hands On: Let's Do 1.3.4: WokStation.isWok resolves the wok block once instead of on every call. */
@Pseudo
@Mixin(targets = "com.pockyl.handson_letsdo.station.WokStation", remap = false)
public abstract class HandsOnWokMixin {

    @Redirect(method = "isWok",
            at = @At(value = "INVOKE", target = "Ljava/util/function/Supplier;get()Ljava/lang/Object;", remap = false),
            remap = false, require = 0)
    private static Object dt$cachedWok(Supplier<?> supplier) {
        return StationCache.wok(supplier);
    }
}
