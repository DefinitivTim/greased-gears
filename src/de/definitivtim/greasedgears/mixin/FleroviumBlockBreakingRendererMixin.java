// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.definitivtim.greasedgears.continuity.CrackOverlayGuard;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Flerovium 1.2.0 draws the block breaking overlay itself (fastBreakingTexture). Wrap it with the Continuity guard. */
@Pseudo
@Mixin(targets = "com.moepus.flerovium.functions.BlockBreaking.BlockBreakingRenderer", remap = false)
public abstract class FleroviumBlockBreakingRendererMixin {

    @Inject(method = "renderBreakingTexture", at = @At("HEAD"), remap = false, require = 0)
    private static void dt$beforeCrackOverlay(BlockRenderDispatcher dispatcher, Vec3 camera, BlockState state,
            BlockPos pos, BlockAndTintGetter level, PoseStack poseStack, VertexConsumer consumer, ModelData modelData,
            CallbackInfo ci) {
        CrackOverlayGuard.begin();
    }

    @Inject(method = "renderBreakingTexture", at = @At("RETURN"), remap = false, require = 0)
    private static void dt$afterCrackOverlay(BlockRenderDispatcher dispatcher, Vec3 camera, BlockState state,
            BlockPos pos, BlockAndTintGetter level, PoseStack poseStack, VertexConsumer consumer, ModelData modelData,
            CallbackInfo ci) {
        CrackOverlayGuard.end();
    }
}
