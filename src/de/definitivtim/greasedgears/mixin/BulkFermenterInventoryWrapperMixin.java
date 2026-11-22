// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.Log;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Create Diesel Generators hands out the item capability of a bulk fermenter before the fermenter has linked its
 * inventory. A funnel or another machine that asks in that moment gets a NullPointerException, and the server stops
 * with "Ticking block entity". Until the inventory is linked, the wrapper now behaves like an empty inventory with
 * no slots. Once linked, every call goes to the real inventory as before.
 */
@Mixin(targets = "com.jesz.createdieselgenerators.content.bulk_fermenter.BulkFermenterInventoryWrapper", remap = false)
public abstract class BulkFermenterInventoryWrapperMixin {
    @Shadow
    private IItemHandlerModifiable itemHandler;

    @Unique
    private static volatile boolean dt$announced;

    @Unique
    private boolean dt$unlinked() {
        if (this.itemHandler != null) {
            return false;
        }
        if (!dt$announced) {
            dt$announced = true;
            Log.info("[Greased Gears] Bulk fermenter inventory asked before it was linked, treated as empty (would have crashed)");
        }
        return true;
    }

    @Inject(method = "getSlots", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$slots(CallbackInfoReturnable<Integer> cir) {
        if (dt$unlinked()) cir.setReturnValue(0);
    }

    @Inject(method = "getStackInSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$stack(int slot, CallbackInfoReturnable<ItemStack> cir) {
        if (dt$unlinked()) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "insertItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$insert(int slot, ItemStack stack, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (dt$unlinked()) cir.setReturnValue(stack);
    }

    @Inject(method = "extractItem", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$extract(int slot, int amount, boolean simulate, CallbackInfoReturnable<ItemStack> cir) {
        if (dt$unlinked()) cir.setReturnValue(ItemStack.EMPTY);
    }

    @Inject(method = "getSlotLimit", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$limit(int slot, CallbackInfoReturnable<Integer> cir) {
        if (dt$unlinked()) cir.setReturnValue(0);
    }

    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$valid(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (dt$unlinked()) cir.setReturnValue(false);
    }

    @Inject(method = "setStackInSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private void dt$set(int slot, ItemStack stack, CallbackInfo ci) {
        if (dt$unlinked()) ci.cancel();
    }
}
