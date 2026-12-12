// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.flush.VertexCount;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Lets the generic flush guard read how many vertices a BufferBuilder holds (Minecraft's own field "vertices", which
 * every write path counts up, Iris and Sodium included). Only reads, changes nothing.
 */
@Mixin(targets = "com.mojang.blaze3d.vertex.BufferBuilder", remap = false)
public abstract class BufferBuilderVertexCountMixin implements VertexCount {

    @Shadow(remap = false)
    private int vertices;

    @Override
    public int greasedgears$vertexCount() {
        return this.vertices;
    }
}
