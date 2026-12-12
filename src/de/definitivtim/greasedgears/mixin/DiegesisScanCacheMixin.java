// © 2026 DefinitivTim
package de.definitivtim.greasedgears.mixin;

import com.pockyl.diegesis.api.station.StationType;
import com.pockyl.diegesis.impl.StationRegistry;
import de.definitivtim.greasedgears.diegesis.StationCache;
import java.util.Optional;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Diegesis 1.0.0-beta.25: the station lookup in ClientStations.scanIdle goes through StationCache. */
@Pseudo
@Mixin(targets = "com.pockyl.diegesis.impl.client.ClientStations", remap = false)
public abstract class DiegesisScanCacheMixin {

    @Redirect(method = "scanIdle",
            at = @At(value = "INVOKE", target = "Lcom/pockyl/diegesis/impl/StationRegistry;find(Lnet/minecraft/world/level/block/state/BlockState;)Ljava/util/Optional;", remap = false),
            remap = false, require = 0)
    private Optional<StationType> dt$cachedFind(BlockState state) {
        return StationCache.find(state, StationRegistry::find);
    }
}
