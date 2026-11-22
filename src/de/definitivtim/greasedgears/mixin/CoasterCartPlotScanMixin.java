// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import de.definitivtim.greasedgears.coasters.CoasterScanFilter;
import dev.ryanhcode.sable.sublevel.plot.LevelPlot;
import java.util.function.Consumer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Skips chunk sections that cannot contain the searched block in the Coasters Simulated plot scans. */
@Mixin(targets = "dev.silvergold.simulatedcoasters.track.cart.CoasterCartPlotScan", remap = false)
public abstract class CoasterCartPlotScanMixin {

    @Redirect(
        method = "scanBearingCells",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;hasOnlyAir()Z", remap = false),
        remap = false)
    private static boolean dt$skipSectionInScan(LevelChunkSection section, LevelPlot plot, Block bearingBlock) {
        return CoasterScanFilter.skipSection(section, bearingBlock);
    }

    @Redirect(
        method = "forEachBearingWorldCell",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;hasOnlyAir()Z", remap = false),
        remap = false)
    private static boolean dt$skipSectionInForEach(LevelChunkSection section, LevelPlot plot, Block bearingBlock, Consumer<?> visitor) {
        return CoasterScanFilter.skipSection(section, bearingBlock);
    }
}
