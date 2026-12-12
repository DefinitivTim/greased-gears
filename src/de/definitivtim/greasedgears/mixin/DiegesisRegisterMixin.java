// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.pockyl.diegesis.api.station.StationType;
import de.definitivtim.greasedgears.diegesis.StationCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Diegesis: a newly registered station type empties the station cache. */
@Pseudo
@Mixin(targets = "com.pockyl.diegesis.impl.StationRegistry", remap = false)
public abstract class DiegesisRegisterMixin {

    @Inject(method = "register", at = @At("RETURN"), remap = false, require = 0)
    private static void dt$stationRegistered(StationType type, CallbackInfoReturnable<StationType> cir) {
        StationCache.invalidate(false);
    }
}
