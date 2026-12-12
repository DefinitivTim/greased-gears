// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.vista.MeshGrace;
import dev.djefrey.colorwheel.engine.ClrwlMeshPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Colorwheel 1.3.x: the last mesh reference of a deleted draw is held back while Vista feeds run, see MeshGrace. */
@Pseudo
@Mixin(targets = {"dev.djefrey.colorwheel.indirect.ClrwlIndirectDraw", "dev.djefrey.colorwheel.instancing.ClrwlInstancedDraw"}, remap = false)
public abstract class ColorwheelMeshGraceMixin {

    @Redirect(method = "delete()V",
            at = @At(value = "INVOKE", target = "Ldev/djefrey/colorwheel/engine/ClrwlMeshPool$PooledMesh;release()V", remap = false),
            remap = false, require = 0)
    private void dt$graceRelease(ClrwlMeshPool.PooledMesh mesh) {
        MeshGrace.release(mesh);
    }
}
