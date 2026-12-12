package org.spongepowered.asm.mixin.injection;
import java.lang.annotation.*;
// Must be RUNTIME like in real Mixin.
@Retention(RetentionPolicy.RUNTIME) @Target(ElementType.METHOD)
public @interface ModifyVariable { String[] method(); At at(); boolean argsOnly() default false; boolean remap() default true; int require() default -1; }
