// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.async.AsyncThreadCheck;
import de.definitivtim.greasedgears.config.PerfConfig;
import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Async 0.2.0: isServerExecutionThread() runs a stream over the tracked pool threads. It is called from the
 * LegacyRandomSource mixin of Async for every random number, on the client render thread and on the server thread.
 */
@Pseudo
@Mixin(targets = "com.axalotl.async.common.ParallelProcessor", remap = false)
public abstract class AsyncParallelProcessorMixin {

    @Shadow(remap = false)
    @Final
    private static Map<String, Set<WeakReference<Thread>>> mcThreadTracker;

    @Inject(method = "isServerExecutionThread", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void dt$fastThreadCheck(CallbackInfoReturnable<Boolean> cir) {
        if (!PerfConfig.asyncCheck()) {
            return;
        }
        cir.setReturnValue(AsyncThreadCheck.isCurrentThreadInPool(mcThreadTracker));
    }
}
