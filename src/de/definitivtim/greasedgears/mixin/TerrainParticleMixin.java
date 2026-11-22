// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.particles.TerrainSpriteMemo;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** One sprite lookup per broken block and tick instead of one per particle. */
@Mixin(targets = "net.minecraft.client.particle.TerrainParticle", remap = false)
public abstract class TerrainParticleMixin extends TextureSheetParticle {

    protected TerrainParticleMixin(ClientLevel level, double x, double y, double z, double xs, double ys, double zs) {
        super(level, x, y, z, xs, ys, zs);
    }

    @Inject(method = "updateSprite", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$reuseSprite(BlockState state, BlockPos pos, CallbackInfoReturnable<TerrainParticle> cir) {
        if (pos == null || this.level == null || !PerfConfig.particleMemo()) {
            return;
        }
        Object cached = TerrainSpriteMemo.lookup(this.level, state, pos.asLong(), this.level.getGameTime());
        if (cached != null) {
            this.setSprite((TextureAtlasSprite) cached);
            cir.setReturnValue((TerrainParticle) (Object) this);
        }
    }

    @Inject(method = "updateSprite", at = @At("RETURN"), remap = false, require = 0)
    private void dt$rememberSprite(BlockState state, BlockPos pos, CallbackInfoReturnable<TerrainParticle> cir) {
        if (pos != null && this.level != null && this.sprite != null && PerfConfig.particleMemo()) {
            TerrainSpriteMemo.store(this.level, state, pos.asLong(), this.level.getGameTime(), this.sprite);
        }
    }
}
