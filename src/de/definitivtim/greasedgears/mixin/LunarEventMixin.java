// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.celestials.LunarCache;
import java.util.Arrays;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A lunar event is loaded from data and never changes afterwards, so its spawn multiplier per mob category is
 * remembered on the event itself instead of being looked up through its modifier map for every spawn check.
 */
@Mixin(targets = "dev.corgitaco.enhancedcelestials2core.api.lunarevent.LunarEvent", remap = false)
public abstract class LunarEventMixin {
    @Unique
    private volatile double[] dt$multipliers;

    @Inject(method = "getSpawnMultiplierForMonsterCategory", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$cachedMultiplier(MobCategory category, CallbackInfoReturnable<Double> cir) {
        if (category == null || !LunarCache.enabled()) {
            return;
        }
        double[] m = this.dt$multipliers;
        if (m != null) {
            int i = category.ordinal();
            if (i < m.length && !Double.isNaN(m[i])) {
                cir.setReturnValue(m[i]);
            }
        }
    }

    @Inject(method = "getSpawnMultiplierForMonsterCategory", at = @At("RETURN"), remap = false)
    private void dt$storeMultiplier(MobCategory category, CallbackInfoReturnable<Double> cir) {
        if (category == null) {
            return;
        }
        int i = category.ordinal();
        double[] m = this.dt$multipliers;
        if (m == null || i >= m.length) {
            double[] n = new double[Math.max(i + 1, MobCategory.values().length)];
            Arrays.fill(n, Double.NaN);
            if (m != null) {
                System.arraycopy(m, 0, n, 0, m.length);
            }
            m = n;
        } else {
            m = m.clone();
        }
        Double v = cir.getReturnValue();
        if (v != null) {
            m[i] = v.doubleValue();
            this.dt$multipliers = m;
        }
    }
}
