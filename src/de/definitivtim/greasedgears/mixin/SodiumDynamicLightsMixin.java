// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.HookStatus;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.lights.DynamicLightLookup;
import de.definitivtim.greasedgears.lights.LightSourceSnapshot;
import java.util.Set;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import toni.sodiumdynamiclights.DynamicLightSource;

/**
 * Sodium Dynamic Lights 1.0.9: light lookups read a snapshot of the light sources instead of locking the set (0.5),
 * and inside a frame use a spatial index and a frame cache (0.8). See DynamicLightLookup.
 */
@Pseudo
@Mixin(targets = "toni.sodiumdynamiclights.SodiumDynamicLights", remap = false)
public abstract class SodiumDynamicLightsMixin {

    @Shadow(remap = false)
    @Final
    private Set<DynamicLightSource> dynamicLightSources;

    @Shadow(remap = false)
    @Final
    private ReentrantReadWriteLock lightSourcesLock;

    @Inject(method = "getDynamicLightLevel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$lookupFromSnapshot(BlockPos pos, CallbackInfoReturnable<Double> cir) {
        if (!HookStatus.dynamicLightsComplete || !PerfConfig.lightsFastPath()) {
            return;
        }
        DynamicLightSource[] sources = LightSourceSnapshot.get(this.dynamicLightSources, this.lightSourcesLock);
        double result = DynamicLightLookup.lookup(pos, sources, this.dynamicLightSources, this.lightSourcesLock);
        cir.setReturnValue(Double.doubleToRawLongBits(result) == 0L ? DynamicLightLookup.ZERO : Double.valueOf(result));
    }

    @Inject(method = {"addLightSource", "removeLightSource", "clearLightSources", "removeLightSources"},
            at = @At("RETURN"), remap = false, require = 0)
    private void dt$sourcesChanged(CallbackInfo ci) {
        LightSourceSnapshot.changed();
    }
}
