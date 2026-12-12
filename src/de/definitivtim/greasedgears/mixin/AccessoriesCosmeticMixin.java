// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.accessories.CosmeticFrameCache;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Accessories 1.1.x: cosmetic armor lookup once per entity, slot and frame, see CosmeticFrameCache. */
@Pseudo
@Mixin(targets = "io.wispforest.accessories.menu.ArmorSlotTypes", remap = false)
public abstract class AccessoriesCosmeticMixin {

    @Inject(method = "getAlternativeStack(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;",
            at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void dt$cosmeticPerFrame(LivingEntity entity, EquipmentSlot slot, CallbackInfoReturnable<ItemStack> cir) {
        if (entity != null && slot != null && CosmeticFrameCache.cosmeticActive()) {
            cir.setReturnValue(CosmeticFrameCache.cosmetic(entity, slot));
        }
    }
}
