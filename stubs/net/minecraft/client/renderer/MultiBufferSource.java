package net.minecraft.client.renderer;
import com.mojang.blaze3d.vertex.VertexConsumer;
public interface MultiBufferSource {
    VertexConsumer getBuffer(RenderType type);
    class BufferSource implements MultiBufferSource {
        public VertexConsumer getBuffer(RenderType type) { return null; }
        public void endBatch() { }
    }
}
