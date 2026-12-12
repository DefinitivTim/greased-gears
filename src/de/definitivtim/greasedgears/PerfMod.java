// © 2026 DefinitivTim
package de.definitivtim.greasedgears;

import de.definitivtim.greasedgears.config.ClientConfigScreen;
import de.definitivtim.greasedgears.config.PerfConfig;
import de.definitivtim.greasedgears.diegesis.StationCache;
import de.definitivtim.greasedgears.loconautics.ControlledCache;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/** DefinitivTim's Greased Gears: small, exact optimisations for the Farbound modpack. */
@Mod("definitivtim_greased_gears")
public class PerfMod {
    public static final String VERSION = "0.11.2";

    public PerfMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, PerfConfig.COMMON_SPEC);
        try {
            // Tags reloaded on the server or arrived on the client: the Loconautics answers start over.
            NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, e -> ControlledCache.invalidate());
        } catch (Throwable t) {
            Log.info("[Greased Gears] tag reload listener could not be registered, loconauticsSpeedCheckGuard stays off: " + t);
            ControlledCache.disable();
        }
        if (FMLEnvironment.dist == Dist.CLIENT) {
            container.registerConfig(ModConfig.Type.CLIENT, PerfConfig.CLIENT_SPEC);
            try {
                // Tags arrived (joining a world, /reload, datapacks): the Diegesis and Hands On caches start over.
                NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, e -> StationCache.invalidate(true));
            } catch (Throwable t) {
                Log.info("[Greased Gears] tag reload listener could not be registered, the Diegesis and Hands On caches stay off: " + t);
            }
            ClientEvents.register();
            try {
                ClientConfigScreen.register(container);
            } catch (Throwable t) {
                Log.info("[Greased Gears] config screen could not be registered: " + t);
            }
        }
        Log.info("[Greased Gears] " + VERSION + " loaded (Coasters Simulated plot scan filter, Async thread check, Continuity crack overlay guard, terrain particle sprite memo, dynamic lights snapshot with spatial index (also for chunk building) and frame cache, Create small parts distance limit, Enhanced Celestials lunar event cache, bulk fermenter crash guard, backpack render info cache, Overpressure, Simulated Coasters and SeeU flush guards, Vista feed origin hold, balloon framebuffer reuse, Diegesis station and Hands On wok caches, generic flush guard, FancyMenu pose stack guard, Subtle Effects config tick cache, Curios and Accessories frame caches, Loconautics speed check guard, Distant Horizons render parameter reuse and program bind guard, Coasters Engineered flush guard, block entity light cache, Vista mesh grace, config screen)");
    }
}
