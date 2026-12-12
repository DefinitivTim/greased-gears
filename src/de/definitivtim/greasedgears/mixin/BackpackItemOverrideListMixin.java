// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.backpacks.BackpackRenderInfoCache;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.wrapper.BackpackRenderInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sophisticated Backpacks 3.26.23: the item model (BackpackItemOverrideList.resolve) takes the backpack render data from BackpackRenderInfoCache. */
@Pseudo
@Mixin(targets = "net.p3pp3rf1y.sophisticatedbackpacks.client.render.BackpackDynamicModel$BackpackItemOverrideList", remap = false)
public abstract class BackpackItemOverrideListMixin {

    @Redirect(method = "resolve",
            at = @At(value = "INVOKE", target = "Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;fromPhysicalStack(Lnet/minecraft/world/item/ItemStack;)Lnet/p3pp3rf1y/sophisticatedbackpacks/backpack/wrapper/BackpackRenderInfo;", remap = false),
            remap = false, require = 0)
    private BackpackRenderInfo dt$cachedRenderInfo(ItemStack stack) {
        return BackpackRenderInfoCache.get(stack);
    }
}
