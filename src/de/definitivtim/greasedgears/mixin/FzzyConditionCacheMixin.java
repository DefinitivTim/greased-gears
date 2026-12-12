// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import de.definitivtim.greasedgears.fzzy.ConditionCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fzzy Config 0.7.x: a ValidatedCondition marked by Subtle Effects' ModConfigs answers once per span, see
 * ConditionCache. Unmarked conditions (all other mods) run unchanged.
 */
@Pseudo
@Mixin(targets = "me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedCondition", remap = false)
public abstract class FzzyConditionCacheMixin implements ConditionCache.Holder {

    @Unique
    private boolean greasedgears$marked;
    @Unique
    private int greasedgears$span = -1;
    @Unique
    private Object greasedgears$value;

    @Override
    public boolean greasedgears$marked() {
        return this.greasedgears$marked;
    }

    @Override
    public void greasedgears$mark() {
        this.greasedgears$marked = true;
    }

    @Override
    public int greasedgears$span() {
        return this.greasedgears$span;
    }

    @Override
    public Object greasedgears$value() {
        return this.greasedgears$value;
    }

    @Override
    public void greasedgears$store(int span, Object value) {
        this.greasedgears$value = value;
        this.greasedgears$span = span;
    }

    @Inject(method = "get()Ljava/lang/Object;", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void dt$cachedCondition(CallbackInfoReturnable<Object> cir) {
        if (this.greasedgears$marked && ConditionCache.has(this)) {
            cir.setReturnValue(this.greasedgears$value);
        }
    }

    @ModifyReturnValue(method = "get()Ljava/lang/Object;", at = @At("RETURN"), remap = false, require = 0)
    private Object dt$storeCondition(Object value) {
        if (this.greasedgears$marked) {
            ConditionCache.store(this, value);
        }
        return value;
    }
}
