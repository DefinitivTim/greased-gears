// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.config.PerfConfig;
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

/** Sodium Dynamic Lights 1.0.10: light lookups read a snapshot of the light sources instead of locking the set. */
@Pseudo
@Mixin(targets = "toni.sodiumdynamiclights.SodiumDynamicLights", remap = false)
public abstract class SodiumDynamicLightsMixin {

    @Shadow(remap = false)
    @Final
    private Set<DynamicLightSource> dynamicLightSources;

    @Shadow(remap = false)
    @Final
    private ReentrantReadWriteLock lightSourcesLock;

    @Shadow(remap = false)
    public static double maxDynamicLightLevel(BlockPos pos, DynamicLightSource source, double currentLightLevel) {
        throw new AssertionError();
    }

    @Inject(method = "getDynamicLightLevel", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$lookupFromSnapshot(BlockPos pos, CallbackInfoReturnable<Double> cir) {
        if (!PerfConfig.lightsFastPath()) {
            return;
        }
        DynamicLightSource[] sources = LightSourceSnapshot.get(this.dynamicLightSources, this.lightSourcesLock);
        double result = 0.0;
        for (int i = 0; i < sources.length; i++) {
            result = maxDynamicLightLevel(pos, sources[i], result);
        }
        cir.setReturnValue(result < 0.0 ? 0.0 : Math.min(result, 15.0));
    }

    @Inject(method = {"addLightSource", "removeLightSource", "clearLightSources", "removeLightSources"},
            at = @At("RETURN"), remap = false, require = 0)
    private void dt$sourcesChanged(CallbackInfo ci) {
        LightSourceSnapshot.changed();
    }
}
