// © 2026 DefinitivTim
package de.definitivtim.greasedgears;

/**
 * Written by the mixin plugin while classes are patched, read by the fixes at run time. Has no dependencies on game
 * classes on purpose, so the plugin can touch it while the game is still loading.
 *
 * Default is "complete": if the plugin could not check a class, the fixes behave as in 0.7.
 */
public final class HookStatus {
    private HookStatus() {}

    /** False if Sodium Dynamic Lights was patched, but not every method that changes the light sources got its hook. */
    public static volatile boolean dynamicLightsComplete = true;

    /**
     * True only after the plugin found all three hooks in Overpressure's TubeSectionRenderer. Default false on purpose:
     * without the hook that sees drawn cargo the guard could skip a flush that is needed.
     */
    public static volatile boolean overpressureComplete = false;

    /** True only after the plugin found all three hooks in Simulated Coasters' client class. Default false. */
    public static volatile boolean coastersComplete = false;

    /** True only after the plugin found all three hooks in SeeU's FarPlayerRenderer. Default false. */
    public static volatile boolean seeuComplete = false;

    /**
     * True once the plugin confirmed the buffer request watch in Minecraft's BufferSource / Iris'
     * FullyBufferedMultiBufferSource. Kept here and not in FlushWatch, so the plugin never loads a class that refers to
     * Minecraft's render classes while those are being patched.
     */
    public static volatile boolean bufferWatchVanilla = false;
    public static volatile boolean bufferWatchIris = false;

    /** True once the plugin confirmed the framebuffer redirect in Aeronautics' balloon effect renderer. Default false. */
    public static volatile boolean balloonFboComplete = false;

    /** True once the plugin confirmed the station lookup redirect in Diegesis' ClientStations.scanIdle. Default false. */
    public static volatile boolean diegesisScanCache = false;

    /** True once the plugin confirmed the wok block redirect in Hands On's WokStation.isWok. Default false. */
    public static volatile boolean handsonWokCache = false;

    /** Set if the registration hook in Diegesis' StationRegistry is missing; keeps the station cache off. */
    public static volatile boolean diegesisRegisterMissing = false;

    // ---- 0.11.1 ----

    /** True once the plugin confirmed both hooks in Iris' FullyBufferedMultiBufferSource for the generic flush guard. */
    public static volatile boolean genericFlushComplete = false;

    /** True once the vertex count reader was added to Minecraft's BufferBuilder. */
    public static volatile boolean vertexCountReady = false;

    /** True once both hooks around GameRenderer.render are confirmed; the frame caches need both ends. */
    public static volatile boolean frameHooksComplete = false;

    /** True once both hooks around GameRenderer.renderLevel are confirmed; fancyMenuPoseStackGuard needs both ends. */
    public static volatile boolean levelHooksComplete = false;

    /** A missing call site only loses its share of the gain, so these start "complete". */
    public static volatile boolean subtleEffectsComplete = true;
    public static volatile boolean curiosCapabilityComplete = true;
    public static volatile boolean cosmeticLookupComplete = true;
    public static volatile boolean loconauticsComplete = true;
    public static volatile boolean controlledFieldReady = true;

    /** True once the pass start hook and the update redirect in DH's terrain shader program are both confirmed. */
    public static volatile boolean dhRenderParamComplete = false;

    /** True once the flush and delete hooks in Colorwheel's mesh pool are confirmed; without them nothing is held back. */
    public static volatile boolean meshGraceComplete = false;

    // ---- 0.11.2 ----

    /** True once the plugin confirmed the flush redirect in Coasters Engineered's fin renderer. */
    public static volatile boolean coastersEngineeredComplete = false;

    /** DH side (pass start and end, bind, uniform, event) and Iris side (bind) of dhIrisProgramBindGuard. */
    public static volatile boolean dhBindHooksDh = false;
    public static volatile boolean dhBindHooksIris = false;
    public static volatile boolean dhBindGuardComplete = false;

    /** True once Subtle Effects' condition marking and the Fzzy condition cache hooks are both confirmed. */
    public static volatile boolean fzzyMarkHook = false;
    public static volatile boolean fzzyCacheHooks = false;
    public static volatile boolean fzzyConditionComplete = false;

    /** Both ends of setupAndRender and the light hook, for sableBeLightCache. */
    public static volatile boolean beLightSpan = false;
    public static volatile boolean beLightHook = false;
    public static volatile boolean beLightHooksComplete = false;
}
