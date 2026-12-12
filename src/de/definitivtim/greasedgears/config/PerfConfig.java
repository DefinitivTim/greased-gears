// © 2026 DefinitivTim
package de.definitivtim.greasedgears.config;

import de.definitivtim.greasedgears.Log;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * All switches of the mod. Client switches live in definitivtim_greased_gears-client.toml, the two tick fixes that also run on
 * the server in definitivtim_greased_gears-common.toml. Both files can be edited in game through the mod list.
 * Every switch is read live, so a change takes effect without a restart.
 */
public final class PerfConfig {
    private PerfConfig() {}

    public static final int KIND_BELT = 0;
    public static final int KIND_DEPOT = 1;
    public static final int KIND_CRAFTER = 2;
    public static final int KIND_SAW = 3;
    public static final int KIND_DEPLOYER = 4;
    public static final int KIND_FILTER = 5;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec COMMON_SPEC;

    private static final ModConfigSpec.BooleanValue CRACK_GUARD;
    private static final ModConfigSpec.BooleanValue PARTICLE_MEMO;
    private static final ModConfigSpec.BooleanValue LIGHTS_FAST_PATH;
    private static final ModConfigSpec.BooleanValue LIGHTS_SPATIAL_INDEX;
    private static final ModConfigSpec.BooleanValue LIGHTS_FRAME_CACHE;
    private static final ModConfigSpec.BooleanValue LIGHTS_CHUNK_BUILDER_INDEX;
    private static final ModConfigSpec.BooleanValue LIGHTS_VERIFY;
    private static final ModConfigSpec.BooleanValue BACKPACK_RENDER_INFO_CACHE;
    private static final ModConfigSpec.BooleanValue OVERPRESSURE_FLUSH_GUARD;
    private static final ModConfigSpec.BooleanValue COASTERS_FLUSH_GUARD;
    private static final ModConfigSpec.BooleanValue SEEU_FLUSH_GUARD;
    private static final ModConfigSpec.BooleanValue FLUSH_GUARD_DEBUG;
    private static final ModConfigSpec.BooleanValue VISTA_FEED_MESH_REUSE;
    private static final ModConfigSpec.BooleanValue BALLOON_FBO_REUSE;
    private static final ModConfigSpec.BooleanValue VISTA_FEED_DEBUG;
    private static final ModConfigSpec.BooleanValue DIEGESIS_STATION_MATCH_CACHE;
    private static final ModConfigSpec.BooleanValue HANDSON_WOK_CHECK_CACHE;
    private static final ModConfigSpec.BooleanValue GENERIC_FLUSH_GUARD;
    private static final ModConfigSpec.BooleanValue FANCYMENU_POSE_STACK_GUARD;
    private static final ModConfigSpec.BooleanValue SUBTLE_EFFECTS_CONFIG_TICK_CACHE;
    private static final ModConfigSpec.BooleanValue ACCESSORIES_CAPABILITY_CACHE;
    private static final ModConfigSpec.BooleanValue ACCESSORIES_COSMETIC_LOOKUP_CACHE;
    private static final ModConfigSpec.BooleanValue DH_RENDER_PARAM_REUSE;
    private static final ModConfigSpec.BooleanValue COASTERS_ENGINEERED_FLUSH_GUARD;
    private static final ModConfigSpec.BooleanValue DH_IRIS_PROGRAM_BIND_GUARD;
    private static final ModConfigSpec.BooleanValue SABLE_BE_LIGHT_CACHE;
    private static final ModConfigSpec.BooleanValue PARTS_ENABLED;
    private static final ModConfigSpec.IntValue PARTS_DISTANCE;
    private static final ModConfigSpec.BooleanValue[] PARTS_KINDS = new ModConfigSpec.BooleanValue[6];

    private static final ModConfigSpec.BooleanValue COASTER_FILTER;
    private static final ModConfigSpec.BooleanValue ASYNC_CHECK;
    private static final ModConfigSpec.BooleanValue CELESTIALS_CACHE;
    private static final ModConfigSpec.BooleanValue LOCONAUTICS_SPEED_CHECK_GUARD;

    private static volatile boolean broken;
    private static final boolean[] READY = new boolean[2];
    private static final long[] NEXT_TRY = {System.nanoTime(), System.nanoTime()};

    static {
        ModConfigSpec.Builder c = new ModConfigSpec.Builder();
        c.comment("Fixes for single hot spots. All of them keep the picture identical.").push("fixes");
        CRACK_GUARD = c.comment("Skip Continuity while block breaking overlays are drawn.")
                .define("continuityCrackOverlayGuard", true);
        PARTICLE_MEMO = c.comment("Particles of one broken block share one sprite lookup per tick.")
                .define("terrainParticleSpriteMemo", true);
        LIGHTS_FAST_PATH = c.comment("Sodium Dynamic Lights: read the light sources from a snapshot instead of taking a lock for every light lookup.")
                .define("dynamicLightsFastPath", true);
        LIGHTS_SPATIAL_INDEX = c.comment("Sodium Dynamic Lights: sort the light sources by chunk section once per frame, so a light lookup only looks at sources nearby. Needs dynamicLightsFastPath.")
                .define("dynamicLightsSpatialIndex", true);
        LIGHTS_FRAME_CACHE = c.comment("Sodium Dynamic Lights: remember the dynamic light of a block position for the rest of the frame (shadow pass and main pass ask twice). Needs dynamicLightsFastPath.")
                .define("dynamicLightsFrameCache", true);
        LIGHTS_CHUNK_BUILDER_INDEX = c.comment("Sodium Dynamic Lights: Sodium's chunk builder threads use the spatial index too, instead of looking at every light source for every block. Speeds up rebuilding chunks after placing or breaking blocks. Needs dynamicLightsFastPath and dynamicLightsSpatialIndex.")
                .define("dynamicLightsChunkBuilderIndex", true);
        LIGHTS_VERIFY = c.comment("Test mode: every 64th dynamic light lookup on the render thread is also computed the original way, deviations are written to the log. Costs a little performance, leave it off for normal play.")
                .define("dynamicLightsVerify", false);
        BACKPACK_RENDER_INFO_CACHE = c.comment("Sophisticated Backpacks: read the render data of a backpack (upgrades, tanks, battery, display item) once per change instead of twice per frame.")
                .define("backpackRenderInfoCache", true);
        OVERPRESSURE_FLUSH_GUARD = c.comment("Create: Overpressure: skip the buffer flush after the tube cargo pass when no cargo item was drawn in that frame. The buffered content is drawn at the next regular flush instead.")
                .define("overpressureFlushGuard", true);
        COASTERS_FLUSH_GUARD = c.comment("Create: Simulated Coasters: skip the buffer flush after its render pass (carts, couplings, chain lifts, balloon tethers) when that pass drew nothing in that frame. The buffered content is drawn at the next regular flush instead.")
                .define("coastersFlushGuard", true);
        SEEU_FLUSH_GUARD = c.comment("SeeU: skip the buffer flush after its far player pass when no far player was drawn in that frame (always the case in singleplayer). The buffered content is drawn at the next regular flush instead.")
                .define("seeuFlushGuard", true);
        COASTERS_ENGINEERED_FLUSH_GUARD = c.comment("Create: Coasters Engineered with Iris: leave the buffer flush after the linear motor fins to Iris' regular flush before the translucent terrain. The fins are opaque cutout geometry, so the picture stays the same.")
                .define("coastersEngineeredFlushGuard", true);
        GENERIC_FLUSH_GUARD = c.comment("With Iris: skip a buffer flush that a mod calls in the render stages after entities or after block entities when nothing was written into the buffers since the stage began or since the last flush. The buffered content is drawn at the next regular flush, still before the translucent terrain. The three guards above keep their own decision.")
                .define("genericFlushGuard", true);
        FLUSH_GUARD_DEBUG = c.comment("Diagnosis for the flush guards: per guard (generic guard: per render stage and calling class) at most one log line every 5 seconds, how often the flush was skipped or kept and why it was kept. Leave off for normal play.")
                .define("flushGuardDebug", false);
        VISTA_FEED_MESH_REUSE = c.comment("Vista live feeds and mirrors with Flywheel or Colorwheel: while Vista renders a view, keep Flywheel's render origin where the main view put it. Fixes black wedges on Sable sub-levels and avoids recreating all visuals and uploading all meshes again on every switch between the main view and a distant feed camera. While feeds run, Colorwheel meshes whose last visual left the view are also kept for 3 seconds, so a visual that comes back does not trigger a full mesh upload.")
                .define("vistaFeedMeshReuse", true);
        BALLOON_FBO_REUSE = c.comment("Create Aeronautics with a shader pack and Vista live feeds: keep the framebuffer of the hot air effect between feed frames instead of freeing it in every shader frame and building it again in every feed frame.")
                .define("balloonFboReuse", true);
        VISTA_FEED_DEBUG = c.comment("Diagnosis for the two Vista fixes: at most one log line every 5 seconds with held and normal origin moves, full mesh uploads and kept framebuffers. Leave off for normal play.")
                .define("vistaFeedDebug", false);
        DIEGESIS_STATION_MATCH_CACHE = c.comment("Diegesis: remember per block state which station (or none) the idle scan finds, instead of checking all station types with a new stream every client tick. Emptied when tags are reloaded (joining a world, /reload, datapacks) and when a station type is registered.")
                .define("diegesisStationMatchCache", true);
        HANDSON_WOK_CHECK_CACHE = c.comment("Hands On: Let's Do: resolve the wok block once instead of looking it up in the block registry for every drawn block entity. Emptied together with the Diegesis cache.")
                .define("handsonWokCheckCache", true);
        FANCYMENU_POSE_STACK_GUARD = c.comment("FancyMenu: while the world is drawn, do not copy every pose change into FancyMenu's active render translation, scale and rotation. Only FancyMenu's GUI reads them, and they are reset before the GUI is drawn.")
                .define("fancyMenuPoseStackGuard", true);
        SUBTLE_EFFECTS_CONFIG_TICK_CACHE = c.comment("Subtle Effects: each conditional config value is read once per client tick or frame instead of at every use (spawners, particles, entity effects). A change applies from the next tick or frame.")
                .define("subtleEffectsConfigTickCache", true);
        ACCESSORIES_CAPABILITY_CACHE = c.comment("Curios with Accessories: answer the Curios inventory lookup of an entity once per frame or client tick instead of checking the slots and building a new inventory object every time. It reads the live inventory, changes show in the next frame or tick.")
                .define("accessoriesCapabilityCache", true);
        ACCESSORIES_COSMETIC_LOOKUP_CACHE = c.comment("Accessories: look up the cosmetic armor replacement once per entity, armor slot and frame (or client tick) instead of for every armor layer and render pass. Changes show in the next frame.")
                .define("accessoriesCosmeticLookupCache", true);
        DH_RENDER_PARAM_REUSE = c.comment("Distant Horizons: fill the frame values (matrices) of the per-buffer API event once per terrain pass instead of once per LOD buffer. Only the model position changes between buffers. No DH setting is changed.")
                .define("dhRenderParamReuse", true);
        DH_IRIS_PROGRAM_BIND_GUARD = c.comment("Distant Horizons with an Iris shader pack: while Iris draws a LOD pass with its own program, do not switch to Distant Horizons' program and back for every buffer container. If Iris does not take over a container, Distant Horizons' program is bound as before. No setting is changed.")
                .define("dhIrisProgramBindGuard", true);
        SABLE_BE_LIGHT_CACHE = c.comment("Block entities (on Sable sub-levels and elsewhere): remember the light value of a drawn block entity for the rest of the frame, so the shadow pass, the main pass and Vista views ask the light engine once.")
                .define("sableBeLightCache", true);
        c.pop();
        c.comment("Create: stop drawing small parts of machines that are far away. The machine itself stays visible. Changes the picture, so it is off by default.")
                .push("createSmallParts");
        PARTS_ENABLED = c.comment("Master switch for the distance limit.").define("enabled", false);
        PARTS_DISTANCE = c.comment("Distance in blocks from which small parts are no longer drawn.")
                .defineInRange("distance", 32, 8, 64);
        PARTS_KINDS[KIND_BELT] = c.comment("Items on belts.").define("beltItems", true);
        PARTS_KINDS[KIND_DEPOT] = c.comment("Items on depots, ejectors and similar blocks.").define("depotItems", true);
        PARTS_KINDS[KIND_CRAFTER] = c.comment("Items in mechanical crafters.").define("crafterItems", true);
        PARTS_KINDS[KIND_SAW] = c.comment("Items on mechanical saws.").define("sawItems", true);
        PARTS_KINDS[KIND_DEPLOYER] = c.comment("Items held by deployers.").define("deployerItems", true);
        PARTS_KINDS[KIND_FILTER] = c.comment("Filter slots and their item icons.").define("filterDisplays", true);
        c.pop();
        CLIENT_SPEC = c.build();

        ModConfigSpec.Builder s = new ModConfigSpec.Builder();
        s.comment("Tick fixes that run on the client and on the server.").push("tick");
        COASTER_FILTER = s.comment("Create: Coasters Simulated: skip chunk sections that cannot contain the searched block.")
                .define("coastersPlotScanFilter", true);
        ASYNC_CHECK = s.comment("Async: thread check without building a stream for every call.")
                .define("asyncThreadCheck", true);
        CELESTIALS_CACHE = s.comment("Enhanced Celestials: remember the active lunar event for the current day time and the spawn multipliers of each event, instead of searching the schedule for every spawn check.")
                .define("enhancedCelestialsCache", true);
        LOCONAUTICS_SPEED_CHECK_GUARD = s.comment("Loconautics: remember per block state whether a block is contraption controlled (item tag), instead of asking the tag for every speed query of every kinetic block. Starts over on every tag reload.")
                .define("loconauticsSpeedCheckGuard", true);
        s.pop();
        COMMON_SPEC = s.build();
    }

    /**
     * A value can only be read once its file is loaded, before that reading throws. Until the first successful read
     * the defaults are used, and a new attempt is made at most four times per second.
     */
    private static boolean ready(int index, ModConfigSpec.BooleanValue probe) {
        if (READY[index]) {
            return true;
        }
        long now = System.nanoTime();
        if (now - NEXT_TRY[index] < 0L) {
            return false;
        }
        try {
            probe.get();
            READY[index] = true;
            return true;
        } catch (Throwable t) {
            NEXT_TRY[index] = now + 250_000_000L;
            return false;
        }
    }

    private static boolean flag(int index, ModConfigSpec.BooleanValue probe, ModConfigSpec.BooleanValue value, boolean fallback) {
        if (broken || !ready(index, probe)) {
            return fallback;
        }
        try {
            return value.get().booleanValue();
        } catch (Throwable t) {
            broken = true;
            Log.info("[Greased Gears] config could not be read, defaults are used: " + t);
            return fallback;
        }
    }

    private static boolean client(ModConfigSpec.BooleanValue value, boolean fallback) {
        return flag(0, CRACK_GUARD, value, fallback);
    }

    private static boolean common(ModConfigSpec.BooleanValue value, boolean fallback) {
        return flag(1, COASTER_FILTER, value, fallback);
    }

    public static boolean crackGuard() {
        return client(CRACK_GUARD, true);
    }

    public static boolean particleMemo() {
        return client(PARTICLE_MEMO, true);
    }

    public static boolean lightsFastPath() {
        return client(LIGHTS_FAST_PATH, true);
    }

    public static boolean lightsSpatialIndex() {
        return client(LIGHTS_SPATIAL_INDEX, true);
    }

    public static boolean lightsFrameCache() {
        return client(LIGHTS_FRAME_CACHE, true);
    }

    public static boolean lightsChunkBuilderIndex() {
        return client(LIGHTS_CHUNK_BUILDER_INDEX, true);
    }

    public static boolean lightsVerify() {
        return client(LIGHTS_VERIFY, false);
    }

    public static boolean backpackRenderInfoCache() {
        return client(BACKPACK_RENDER_INFO_CACHE, true);
    }

    public static boolean overpressureFlushGuard() {
        return client(OVERPRESSURE_FLUSH_GUARD, true);
    }

    public static boolean coastersFlushGuard() {
        return client(COASTERS_FLUSH_GUARD, true);
    }

    public static boolean seeuFlushGuard() {
        return client(SEEU_FLUSH_GUARD, true);
    }

    public static boolean flushGuardDebug() {
        return client(FLUSH_GUARD_DEBUG, false);
    }

    public static boolean vistaFeedMeshReuse() {
        return client(VISTA_FEED_MESH_REUSE, true);
    }

    public static boolean balloonFboReuse() {
        return client(BALLOON_FBO_REUSE, true);
    }

    public static boolean vistaFeedDebug() {
        return client(VISTA_FEED_DEBUG, false);
    }

    public static boolean diegesisStationMatchCache() {
        return client(DIEGESIS_STATION_MATCH_CACHE, true);
    }

    public static boolean handsonWokCheckCache() {
        return client(HANDSON_WOK_CHECK_CACHE, true);
    }

    public static boolean genericFlushGuard() {
        return client(GENERIC_FLUSH_GUARD, true);
    }

    public static boolean fancyMenuPoseStackGuard() {
        return client(FANCYMENU_POSE_STACK_GUARD, true);
    }

    public static boolean subtleEffectsConfigTickCache() {
        return client(SUBTLE_EFFECTS_CONFIG_TICK_CACHE, true);
    }

    public static boolean accessoriesCapabilityCache() {
        return client(ACCESSORIES_CAPABILITY_CACHE, true);
    }

    public static boolean accessoriesCosmeticLookupCache() {
        return client(ACCESSORIES_COSMETIC_LOOKUP_CACHE, true);
    }

    public static boolean dhRenderParamReuse() {
        return client(DH_RENDER_PARAM_REUSE, true);
    }

    public static boolean coastersEngineeredFlushGuard() {
        return client(COASTERS_ENGINEERED_FLUSH_GUARD, true);
    }

    public static boolean dhIrisProgramBindGuard() {
        return client(DH_IRIS_PROGRAM_BIND_GUARD, true);
    }

    public static boolean sableBeLightCache() {
        return client(SABLE_BE_LIGHT_CACHE, true);
    }

    public static boolean loconauticsSpeedCheckGuard() {
        return common(LOCONAUTICS_SPEED_CHECK_GUARD, true);
    }

    public static boolean coasterFilter() {
        return common(COASTER_FILTER, true);
    }

    public static boolean asyncCheck() {
        return common(ASYNC_CHECK, true);
    }

    public static boolean celestialsCache() {
        return common(CELESTIALS_CACHE, true);
    }

    /** True if small parts of this kind are limited by distance. */
    public static boolean smallParts(int kind) {
        return client(PARTS_ENABLED, false) && client(PARTS_KINDS[kind], true);
    }

    public static int smallPartsDistance() {
        if (broken || !ready(0, CRACK_GUARD)) {
            return 32;
        }
        try {
            return PARTS_DISTANCE.get().intValue();
        } catch (Throwable t) {
            broken = true;
            return 32;
        }
    }
}
