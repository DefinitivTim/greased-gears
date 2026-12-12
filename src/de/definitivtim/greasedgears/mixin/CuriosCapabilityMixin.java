// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.definitivtim.greasedgears.accessories.CuriosFrameCache;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;

/** Curios 9.x: the inventory capability provider answers once per entity and span, see CuriosFrameCache. */
@Pseudo
@Mixin(targets = "top.theillusivec4.curios.Curios", remap = false)
public abstract class CuriosCapabilityMixin {

    private static final String PROVIDER = "lambda$registerCaps$1(Lnet/minecraft/world/entity/Entity;Ljava/lang/Void;)Ltop/theillusivec4/curios/api/type/capability/ICuriosItemHandler;";

    @Inject(method = PROVIDER, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void dt$cachedProvider(Entity entity, Void context, CallbackInfoReturnable<ICuriosItemHandler> cir) {
        Object cached = CuriosFrameCache.lookup(entity);
        if (cached != null) {
            cir.setReturnValue(CuriosFrameCache.isNone(cached) ? null : (ICuriosItemHandler) cached);
        }
    }

    @ModifyReturnValue(method = PROVIDER, at = @At("RETURN"), remap = false, require = 0)
    private static ICuriosItemHandler dt$storeProvider(ICuriosItemHandler result) {
        CuriosFrameCache.store(result);
        return result;
    }
}
