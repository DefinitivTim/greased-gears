// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.lights.RenderPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Marks the particle tick as a RenderPhase. particle_core updates the light of particles there, after entities and
 * light sources have moved for this tick.
 */
@Mixin(targets = "net.minecraft.client.particle.ParticleEngine", remap = false)
public abstract class ParticleEnginePhaseMixin {

    @Inject(method = "tick()V", at = @At("HEAD"), remap = false, require = 0)
    private void dt$particlesStart(CallbackInfo ci) {
        RenderPhase.begin();
    }

    @Inject(method = "tick()V", at = @At("RETURN"), remap = false, require = 0)
    private void dt$particlesEnd(CallbackInfo ci) {
        RenderPhase.end();
    }
}
