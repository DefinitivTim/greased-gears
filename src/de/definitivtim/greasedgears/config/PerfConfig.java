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
    private static final ModConfigSpec.BooleanValue PARTS_ENABLED;
    private static final ModConfigSpec.IntValue PARTS_DISTANCE;
    private static final ModConfigSpec.BooleanValue[] PARTS_KINDS = new ModConfigSpec.BooleanValue[6];

    private static final ModConfigSpec.BooleanValue COASTER_FILTER;
    private static final ModConfigSpec.BooleanValue ASYNC_CHECK;
    private static final ModConfigSpec.BooleanValue CELESTIALS_CACHE;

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
