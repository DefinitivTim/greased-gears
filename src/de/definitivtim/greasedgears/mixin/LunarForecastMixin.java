// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.celestials.LunarCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps the result of activeLunarEventInstance(dayTime) for the last day time asked. Every method that changes the
 * schedule drops the cached answer before and after it runs, so a changed schedule is always read fresh.
 */
@Mixin(targets = "dev.corgitaco.enhancedcelestials2core.api.lunarevent.LunarForecast", remap = false)
public abstract class LunarForecastMixin {
    @Unique
    private volatile LunarCache.Entry dt$entry;
    @Unique
    private volatile int dt$epoch;

    @Inject(method = "activeLunarEventInstance", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$cachedActive(long dayTime, CallbackInfoReturnable<Object> cir) {
        if (!LunarCache.enabled()) {
            return;
        }
        LunarCache.Entry e = this.dt$entry;
        if (e != null && e.dayTime == dayTime && e.epoch == this.dt$epoch) {
            cir.setReturnValue(e.value);
        }
    }

    @Inject(method = "activeLunarEventInstance", at = @At("RETURN"), remap = false)
    private void dt$storeActive(long dayTime, CallbackInfoReturnable<Object> cir) {
        this.dt$entry = new LunarCache.Entry(dayTime, this.dt$epoch, cir.getReturnValue());
    }

    @Unique
    private void dt$drop() {
        this.dt$epoch = this.dt$epoch + 1;
        this.dt$entry = null;
    }

    @Inject(method = {"load", "buildSchedule", "setLunarEventTonight", "recomputeForecast"}, at = {@At("HEAD"), @At("RETURN")}, remap = false)
    private void dt$dropVoid(CallbackInfo ci) {
        dt$drop();
    }

    @Inject(method = {"insertLunarEvent", "removeLunarEvent", "removeLunarEvents"}, at = {@At("HEAD"), @At("RETURN")}, remap = false)
    private void dt$dropValue(CallbackInfoReturnable<Object> cir) {
        dt$drop();
    }
}
