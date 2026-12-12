package com.llamalad7.mixinextras.injector;
import java.lang.annotation.*;
import org.spongepowered.asm.mixin.injection.At;
// Must be RUNTIME like in real MixinExtras.
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface ModifyReturnValue { String[] method(); At[] at(); boolean remap() default true; int require() default -1; }
