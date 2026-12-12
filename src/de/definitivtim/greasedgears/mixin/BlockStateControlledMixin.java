// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.loconautics.ControlledCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** One int per block state for the Loconautics speed check, see ControlledCache. Nothing else is changed. */
@Mixin(targets = "net.minecraft.world.level.block.state.BlockBehaviour$BlockStateBase", remap = false)
public abstract class BlockStateControlledMixin implements ControlledCache.ControlledHolder {

    @Unique
    private int greasedgears$controlledValue;

    @Override
    public int greasedgears$controlled() {
        return this.greasedgears$controlledValue;
    }

    @Override
    public void greasedgears$setControlled(int value) {
        this.greasedgears$controlledValue = value;
    }
}
