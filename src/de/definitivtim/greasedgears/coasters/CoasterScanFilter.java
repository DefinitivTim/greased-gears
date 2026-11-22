// © 2026 DefinitivTim
package de.definitivtim.greasedgears.coasters;

import de.definitivtim.greasedgears.config.PerfConfig;

import de.definitivtim.greasedgears.Log;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Create: Coasters Simulated 0.1.5 looks for its cart and rivet blocks by reading every block of
 * every non-empty chunk section of every sub-level plot, several times per tick. A section whose
 * palette does not contain the block cannot contain it, so those sections are skipped here.
 * The palette check can only say "maybe" too often, never "no" wrongly, so the scan result is
 * identical to the original.
 */
public final class CoasterScanFilter {
    private static final ConcurrentHashMap<Block, Predicate<BlockState>> PREDICATES = new ConcurrentHashMap<>();
    private static volatile boolean announced;

    private CoasterScanFilter() {}

    /** Replacement for {@code section.hasOnlyAir()} inside the plot scans. True means: skip this section. */
    public static boolean skipSection(LevelChunkSection section, Block wanted) {
        if (!PerfConfig.coasterFilter()) {
            return section.hasOnlyAir();
        }
        if (!announced) {
            announced = true;
            Log.info("[Greased Gears] Coasters Simulated plot scan filter is active");
        }
        if (section.hasOnlyAir()) {
            return true;
        }
        if (wanted == null) {
            return false;
        }
        Predicate<BlockState> predicate = PREDICATES.get(wanted);
        if (predicate == null) {
            predicate = state -> state.getBlock() == wanted;
            PREDICATES.put(wanted, predicate);
        }
        return !section.maybeHas(predicate);
    }
}
