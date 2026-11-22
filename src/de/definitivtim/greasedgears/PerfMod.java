// © 2026 DefinitivTim
package de.definitivtim.greasedgears;

import de.definitivtim.greasedgears.config.ClientConfigScreen;
import de.definitivtim.greasedgears.config.PerfConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;

/** DefinitivTim's Greased Gears: small, exact optimisations for modded Minecraft. */
@Mod("definitivtim_greased_gears")
public class PerfMod {
    public static final String VERSION = "0.7.0";

    public PerfMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, PerfConfig.COMMON_SPEC);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, PerfConfig.CLIENT_SPEC);
            try {
                ClientConfigScreen.register(container);
            } catch (Throwable t) {
                Log.info("[Greased Gears] config screen could not be registered: " + t);
            }
        }
        Log.info("[Greased Gears] " + VERSION + " loaded (Coasters Simulated plot scan filter, Async thread check, Continuity crack overlay guard, terrain particle sprite memo, dynamic lights snapshot, Create small parts distance limit, Enhanced Celestials lunar event cache, bulk fermenter crash guard, config screen)");
    }
}
