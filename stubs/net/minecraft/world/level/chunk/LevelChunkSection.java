package net.minecraft.world.level.chunk;
import net.minecraft.world.level.block.state.BlockState;
public class LevelChunkSection {
    public boolean hasOnlyAir() { return false; }
    public boolean maybeHas(java.util.function.Predicate<BlockState> predicate) { return true; }
}
