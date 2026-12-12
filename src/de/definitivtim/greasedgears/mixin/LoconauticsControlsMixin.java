// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.loconautics.ControlledCache;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Loconautics: "is this block contraption controlled" remembered per block state and tag generation, see ControlledCache. */
@Pseudo
@Mixin(targets = "com.lycoris.loconautics.trainphysics.actors.TrainActorControls", remap = false)
public abstract class LoconauticsControlsMixin {

    @Shadow(remap = false)
    private static boolean controllable(BlockState state) {
        throw new AssertionError();
    }

    @Redirect(method = {"isDisabled(Lnet/minecraft/world/level/block/entity/BlockEntity;)Z",
            "isDisabled(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"},
            at = @At(value = "INVOKE", target = "Lcom/lycoris/loconautics/trainphysics/actors/TrainActorControls;controllable(Lnet/minecraft/world/level/block/state/BlockState;)Z", remap = false),
            remap = false, require = 0)
    private static boolean dt$controllableCached(BlockState state) {
        if (!ControlledCache.active()) {
            return controllable(state);
        }
        int known = ControlledCache.lookup(state);
        if (known >= 0) {
            return known == 1;
        }
        boolean v = controllable(state);
        ControlledCache.store(state, v);
        return v;
    }
}
