// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.fzzy.ConditionCache;
import java.util.function.Supplier;
import me.fzzyhmstrs.fzzy_config.validation.ValidatedField;
import me.fzzyhmstrs.fzzy_config.validation.misc.ValidatedCondition;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Subtle Effects 1.15.x: every conditional config value is built in ModConfigs through ValidatedField.toCondition.
 * The built ValidatedConditions are marked for ConditionCache; nothing else changes.
 */
@Pseudo
@Mixin(targets = "einstein.subtle_effects.init.ModConfigs", remap = false)
public abstract class SubtleEffectsConditionMarkMixin {

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = {
            "conditional(Lme/fzzyhmstrs/fzzy_config/validation/ValidatedField;Ljava/util/function/Supplier;Ljava/util/function/Supplier;Z)Lme/fzzyhmstrs/fzzy_config/validation/misc/ValidatedCondition;",
            "conditional(Lme/fzzyhmstrs/fzzy_config/validation/ValidatedField;Ljava/lang/String;)Lme/fzzyhmstrs/fzzy_config/validation/misc/ValidatedCondition;",
            "conditionalModLoaded(Lme/fzzyhmstrs/fzzy_config/validation/ValidatedField;Ljava/lang/String;)Lme/fzzyhmstrs/fzzy_config/validation/misc/ValidatedCondition;"},
            at = @At(value = "INVOKE", target = "Lme/fzzyhmstrs/fzzy_config/validation/ValidatedField;toCondition(Ljava/util/function/Supplier;Lnet/minecraft/network/chat/Component;Ljava/util/function/Supplier;)Lme/fzzyhmstrs/fzzy_config/validation/misc/ValidatedCondition;", remap = false),
            remap = false, require = 0)
    private static ValidatedCondition dt$markCondition(ValidatedField field, Supplier condition, Component description, Supplier fallback) {
        return (ValidatedCondition) ConditionCache.mark(field.toCondition(condition, description, fallback));
    }
}
