// © 2026 DefinitivTim
package de.definitivtim.greasedgears;


import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * All mixins of this mod are optional (require = 0): if the patched mod changes, the fix is skipped instead of
 * crashing the game. Mixin itself stays silent in that case. This plugin looks at every patched class after the
 * patch and writes a warning to the log for every hook that did not find its place, so a skipped fix is visible.
 *
 * It never changes what is applied, and any error inside it is caught and logged.
 *
 * If a whole target class is missing (the other mod is not installed, or renamed the class), Mixin does not call
 * this plugin at all. Then the "is active" line of that fix is missing from the log.
 */
public final class MixinPlugin implements IMixinConfigPlugin {

    /** Mixin simple name -> handler names that must be called from somewhere in the patched class. */
    private static final Map<String, String[]> HOOKS = new HashMap<>();
    /** Mixin simple name -> name of the fix, for the log line. */
    private static final Map<String, String> FIX = new HashMap<>();

    static {
        hook("CoasterCartPlotScanMixin", "Coasters Simulated plot scan filter", "dt$skipSectionInScan", "dt$skipSectionInForEach");
        hook("AsyncParallelProcessorMixin", "Async thread check", "dt$fastThreadCheck");
        hook("LunarForecastMixin", "Enhanced Celestials lunar event cache", "dt$cachedActive", "dt$storeActive", "dt$dropVoid", "dt$dropValue");
        hook("LunarEventMixin", "Enhanced Celestials spawn multiplier cache", "dt$cachedMultiplier", "dt$storeMultiplier");
        hook("BulkFermenterInventoryWrapperMixin", "bulk fermenter crash guard", "dt$slots", "dt$stack", "dt$insert", "dt$extract", "dt$limit", "dt$valid", "dt$set");
        hook("FleroviumBlockBreakingRendererMixin", "Continuity crack overlay guard", "dt$beforeCrackOverlay", "dt$afterCrackOverlay");
        hook("TerrainParticleMixin", "terrain particle sprite memo", "dt$reuseSprite", "dt$rememberSprite");
        hook("SodiumDynamicLightsMixin", "dynamic lights snapshot", "dt$lookupFromSnapshot", "dt$sourcesChanged");
        hook("CreateBeltRendererMixin", "Create small parts distance limit (belts)", "dt$limitByDistance");
        hook("CreateDepotRendererMixin", "Create small parts distance limit (depots)", "dt$limitByDistance");
        hook("CreateCrafterRendererMixin", "Create small parts distance limit (crafters)", "dt$limitByDistance");
        hook("CreateSawRendererMixin", "Create small parts distance limit (saws)", "dt$limitByDistance");
        hook("CreateDeployerRendererMixin", "Create small parts distance limit (deployers)", "dt$limitByDistance");
        hook("CreateFilteringRendererMixin", "Create small parts distance limit (filters)", "dt$limitByDistance");
        hook("GameRendererPhaseMixin", "dynamic lights frame phase", "dt$frameStart", "dt$frameEnd");
        hook("ParticleEnginePhaseMixin", "dynamic lights particle tick phase", "dt$particlesStart", "dt$particlesEnd");
        hook("BackpackItemOverrideListMixin", "backpack render info cache (item model)", "dt$cachedRenderInfo");
        hook("BackpackItemStackRendererMixin", "backpack render info cache (item renderer)", "dt$cachedRenderInfo");
        hook("BackpackLayerRendererMixin", "backpack render info cache (worn backpack)", "dt$cachedRenderInfo");
        hook("OverpressureCargoFlushMixin", "Overpressure cargo flush guard", "dt$cargoStart", "dt$cargoDrawn", "dt$flushGuard");
        hook("BufferSourceWatchMixin", "buffer request watch (Minecraft)", "dt$watchBuffer");
        hook("IrisBufferSourceWatchMixin", "buffer request watch (Iris)", "dt$watchBuffer");
        hook("CoastersFlushMixin", "Simulated Coasters flush guard", "dt$watchStart", "dt$flushGuard", "dt$watchEnd");
        hook("SeeuFlushMixin", "SeeU flush guard", "dt$watchStart", "dt$flushGuard", "dt$watchEnd");
        hook("GameRendererFrameMixin", "frame start and end (Vista view check, frame caches)", "dt$vistaFrameStart", "dt$frameDone");
        hook("ColorwheelOriginMixin", "Vista feed: keep render origin (Colorwheel)", "dt$holdOrigin");
        hook("FlywheelOriginMixin", "Vista feed: keep render origin (Flywheel)", "dt$holdOrigin");
        hook("ColorwheelMeshPoolMixin", "Vista debug: mesh upload counter, mesh grace expiry", "dt$countUpload", "dt$expireHeld", "dt$releaseHeld");
        hook("ColorwheelMeshGraceMixin", "Vista feed mesh grace", "dt$graceRelease");
        hook("AeronauticsBalloonFboMixin", "Aeronautics balloon framebuffer reuse", "dt$keepFbo");
        hook("DiegesisScanCacheMixin", "Diegesis station lookup cache", "dt$cachedFind");
        hook("DiegesisRegisterMixin", "Diegesis station cache reset on registration", "dt$stationRegistered");
        hook("HandsOnWokMixin", "Hands On wok check cache", "dt$cachedWok");
        hook("BufferBuilderVertexCountMixin", "vertex count reader for the generic flush guard");
        hook("IrisGenericFlushMixin", "generic flush guard", "dt$trackBuffer", "dt$genericFlushGuard");
        hook("GameRendererLevelMixin", "world render span", "dt$levelStart", "dt$levelEnd");
        hook("FancyMenuTranslationMixin", "FancyMenu pose stack guard (translation)", "dt$translationTarget");
        hook("FancyMenuRotationMixin", "FancyMenu pose stack guard (rotation)", "dt$rotationTarget");
        hook("FancyMenuScaleMixin", "FancyMenu pose stack guard (scale)", "dt$scaleTarget");
        hook("SubtleEffectsConditionMarkMixin", "Subtle Effects condition marking", "dt$markCondition");
        hook("FzzyConditionCacheMixin", "Fzzy Config condition cache", "dt$cachedCondition", "dt$storeCondition");
        hook("CuriosCapabilityMixin", "Curios inventory provider cache", "dt$cachedProvider", "dt$storeProvider");
        hook("CoastersEngineeredFlushMixin", "Coasters Engineered flush guard", "dt$finFlush");
        hook("DhProgramBindMixin", "Distant Horizons program bind guard", "dt$bindPassStart", "dt$bindPassEnd", "dt$dhBind", "dt$dhModelOffset", "dt$bufferEvent");
        hook("IrisLodProgramBindMixin", "Iris DH program bind guard", "dt$irisBind");
        hook("BlockEntityLightSpanMixin", "block entity light span", "dt$beLightStart", "dt$beLightEnd");
        hook("LevelRendererLightCacheMixin", "block entity light cache", "dt$beLight");
        hook("AccessoriesCosmeticMixin", "Accessories cosmetic lookup cache", "dt$cosmeticPerFrame");
        hook("BlockStateControlledMixin", "block state field for the Loconautics speed check");
        hook("LoconauticsControlsMixin", "Loconautics speed check guard", "dt$controllableCached");
        hook("DhRenderParamMixin", "Distant Horizons render parameter reuse", "dt$passStart", "dt$reuseParam");
    }

    /** Methods of Sodium Dynamic Lights that change the set of light sources. Each needs the change hook. */
    private static final String[] LIGHT_SET_CHANGERS = {"addLightSource", "removeLightSource", "clearLightSources", "removeLightSources"};

    private static void hook(String mixin, String fix, String... handlers) {
        HOOKS.put(mixin, handlers);
        FIX.put(mixin, fix);
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        try {
            check(targetClassName, targetClass, mixinClassName);
        } catch (Throwable t) {
            Log.info("[Greased Gears] could not check the hooks in " + targetClassName + ": " + t);
        }
    }

    private static void check(String targetClassName, ClassNode target, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        String[] handlers = HOOKS.get(simple);
        if (handlers == null || target == null || target.methods == null) {
            return;
        }
        List<String> missing = new ArrayList<>();
        for (String handler : handlers) {
            if (!calledAnywhere(target, handler)) {
                missing.add(handler);
            }
        }
        if (simple.equals("SodiumDynamicLightsMixin")) {
            List<String> unhooked = new ArrayList<>();
            for (String method : LIGHT_SET_CHANGERS) {
                if (!calledIn(target, method, "dt$sourcesChanged")) {
                    unhooked.add(method);
                }
            }
            if (!unhooked.isEmpty()) {
                // Without every change hook the snapshot could keep a removed light or miss a new one.
                HookStatus.dynamicLightsComplete = false;
                Log.warn("[Greased Gears] Sodium Dynamic Lights changed: no change hook in " + unhooked
                        + ". The dynamic lights fixes are switched off, Sodium Dynamic Lights works as without this mod.");
                return;
            }
        }
        if (simple.equals("OverpressureCargoFlushMixin")) {
            // All or nothing: the guard is only switched on when every hook is in place.
            HookStatus.overpressureComplete = missing.isEmpty();
            if (!missing.isEmpty()) {
                Log.warn("[Greased Gears] Overpressure changed: could not hook into " + targetClassName + " " + missing
                        + ". The cargo flush guard is switched off, Overpressure works as without this mod.");
            }
            return;
        }
        switch (simple) {
            case "BufferSourceWatchMixin" -> {
                HookStatus.bufferWatchVanilla = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Minecraft's buffer source changed: could not hook into " + targetClassName
                            + ". The Coasters and SeeU flush guards always flush with it, as without this mod.");
                }
                return;
            }
            case "IrisBufferSourceWatchMixin" -> {
                HookStatus.bufferWatchIris = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Iris changed: could not hook into " + targetClassName
                            + ". With shaders the Coasters and SeeU flush guards always flush, as without this mod.");
                }
                return;
            }
            case "CoastersFlushMixin" -> {
                HookStatus.coastersComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Simulated Coasters changed: could not hook into " + targetClassName + " " + missing
                            + ". The Coasters flush guard is switched off, Coasters works as without this mod.");
                }
                return;
            }
            case "SeeuFlushMixin" -> {
                HookStatus.seeuComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] SeeU changed: could not hook into " + targetClassName + " " + missing
                            + ". The SeeU flush guard is switched off, SeeU works as without this mod.");
                }
                return;
            }
            case "AeronauticsBalloonFboMixin" -> {
                HookStatus.balloonFboComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Create Aeronautics changed: could not hook into " + targetClassName + " " + missing
                            + ". balloonFboReuse is switched off, Aeronautics works as without this mod.");
                }
                return;
            }
            case "DiegesisScanCacheMixin" -> {
                HookStatus.diegesisScanCache = missing.isEmpty() && !HookStatus.diegesisRegisterMissing;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Diegesis changed: could not hook into " + targetClassName + " " + missing
                            + ". diegesisStationMatchCache is skipped, Diegesis works as without this mod.");
                }
                return;
            }
            case "DiegesisRegisterMixin" -> {
                if (!missing.isEmpty()) {
                    // Without the reset a station registered after joining a world would only be noticed after the next tag reload.
                    HookStatus.diegesisScanCache = false;
                    HookStatus.diegesisRegisterMissing = true;
                    Log.warn("[Greased Gears] Diegesis changed: could not hook into " + targetClassName + " " + missing
                            + ". diegesisStationMatchCache is skipped, Diegesis works as without this mod.");
                }
                return;
            }
            case "HandsOnWokMixin" -> {
                HookStatus.handsonWokCache = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Hands On: Let's Do changed: could not hook into " + targetClassName + " " + missing
                            + ". handsonWokCheckCache is skipped, Hands On works as without this mod.");
                }
                return;
            }
            case "GameRendererFrameMixin" -> {
                HookStatus.frameHooksComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Minecraft changed: could not hook into " + targetClassName + " " + missing
                            + ". The frame caches (Accessories, Curios) are switched off.");
                }
                return;
            }
            case "GameRendererLevelMixin" -> {
                HookStatus.levelHooksComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Minecraft changed: could not hook into " + targetClassName + " " + missing
                            + ". fancyMenuPoseStackGuard is switched off, FancyMenu works as without this mod.");
                }
                return;
            }
            case "BufferBuilderVertexCountMixin" -> {
                HookStatus.vertexCountReady = true;
                return;
            }
            case "IrisGenericFlushMixin" -> {
                HookStatus.genericFlushComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Iris changed: could not hook into " + targetClassName + " " + missing
                            + ". genericFlushGuard is switched off, Iris works as without this mod.");
                }
                return;
            }
            case "ColorwheelMeshPoolMixin" -> {
                // Without the expiry and the release before delete, held meshes could never be given back.
                HookStatus.meshGraceComplete = !missing.contains("dt$expireHeld") && !missing.contains("dt$releaseHeld");
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Colorwheel changed: could not hook into " + targetClassName + " " + missing
                            + ". The Vista mesh grace" + (HookStatus.meshGraceComplete ? " still works, only the upload counter is missing." : " is switched off, Colorwheel releases meshes as without this mod."));
                }
                return;
            }
            case "DhRenderParamMixin" -> {
                HookStatus.dhRenderParamComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Distant Horizons changed: could not hook into " + targetClassName + " " + missing
                            + ". dhRenderParamReuse is switched off, Distant Horizons works as without this mod.");
                }
                return;
            }
            case "CoastersEngineeredFlushMixin" -> {
                HookStatus.coastersEngineeredComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Coasters Engineered changed: could not hook into " + targetClassName + " " + missing
                            + ". coastersEngineeredFlushGuard is switched off, Coasters Engineered works as without this mod.");
                }
                return;
            }
            case "DhProgramBindMixin" -> {
                HookStatus.dhBindHooksDh = missing.isEmpty();
                HookStatus.dhBindGuardComplete = HookStatus.dhBindHooksDh && HookStatus.dhBindHooksIris;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Distant Horizons changed: could not hook into " + targetClassName + " " + missing
                            + ". dhIrisProgramBindGuard is switched off, Distant Horizons works as without this mod.");
                }
                return;
            }
            case "IrisLodProgramBindMixin" -> {
                HookStatus.dhBindHooksIris = missing.isEmpty();
                HookStatus.dhBindGuardComplete = HookStatus.dhBindHooksDh && HookStatus.dhBindHooksIris;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Iris changed: could not hook into " + targetClassName + " " + missing
                            + ". dhIrisProgramBindGuard is switched off.");
                }
                return;
            }
            case "SubtleEffectsConditionMarkMixin" -> {
                HookStatus.fzzyMarkHook = missing.isEmpty();
                HookStatus.fzzyConditionComplete = HookStatus.fzzyMarkHook && HookStatus.fzzyCacheHooks;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Subtle Effects changed: could not hook into " + targetClassName + " " + missing
                            + ". subtleEffectsConfigTickCache is switched off.");
                }
                return;
            }
            case "FzzyConditionCacheMixin" -> {
                HookStatus.fzzyCacheHooks = missing.isEmpty();
                HookStatus.fzzyConditionComplete = HookStatus.fzzyMarkHook && HookStatus.fzzyCacheHooks;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Fzzy Config changed: could not hook into " + targetClassName + " " + missing
                            + ". subtleEffectsConfigTickCache is switched off, Fzzy Config works as without this mod.");
                }
                return;
            }
            case "CuriosCapabilityMixin" -> {
                HookStatus.curiosCapabilityComplete = missing.isEmpty();
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Curios changed: could not hook into " + targetClassName + " " + missing
                            + ". accessoriesCapabilityCache is switched off, Curios works as without this mod.");
                }
                return;
            }
            case "BlockEntityLightSpanMixin" -> {
                HookStatus.beLightSpan = missing.isEmpty();
                HookStatus.beLightHooksComplete = HookStatus.beLightSpan && HookStatus.beLightHook;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Minecraft changed: could not hook into " + targetClassName + " " + missing
                            + ". sableBeLightCache is switched off.");
                }
                return;
            }
            case "LevelRendererLightCacheMixin" -> {
                HookStatus.beLightHook = missing.isEmpty();
                HookStatus.beLightHooksComplete = HookStatus.beLightSpan && HookStatus.beLightHook;
                if (!missing.isEmpty()) {
                    Log.warn("[Greased Gears] Minecraft changed: could not hook into " + targetClassName + " " + missing
                            + ". sableBeLightCache is switched off.");
                }
                return;
            }
            case "BlockStateControlledMixin" -> {
                HookStatus.controlledFieldReady = true;
                return;
            }
            default -> { }
        }
        if (!missing.isEmpty()) {
            Log.warn("[Greased Gears] " + FIX.get(simple) + ": could not hook into " + targetClassName + " " + missing
                    + ", this part is skipped. Probably that mod was updated.");
        }
    }

    /** Mixin merges a handler under a name ending in "$" + handler name. A call to it means the hook is in place. */
    private static boolean isHandlerCall(AbstractInsnNode insn, String owner, String handler) {
        if (!(insn instanceof MethodInsnNode)) {
            return false;
        }
        MethodInsnNode call = (MethodInsnNode) insn;
        if (call.name == null || call.owner == null || !call.owner.equals(owner)) {
            return false;
        }
        return call.name.equals(handler) || call.name.endsWith("$" + handler);
    }

    private static boolean isHandler(MethodNode method, String handler) {
        return method.name != null && (method.name.equals(handler) || method.name.endsWith("$" + handler));
    }

    private static boolean calledAnywhere(ClassNode target, String handler) {
        for (MethodNode method : target.methods) {
            if (isHandler(method, handler) || method.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (isHandlerCall(insn, target.name, handler)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean calledIn(ClassNode target, String methodName, String handler) {
        for (MethodNode method : target.methods) {
            if (!methodName.equals(method.name) || method.instructions == null) {
                continue;
            }
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (isHandlerCall(insn, target.name, handler)) {
                    return true;
                }
            }
        }
        return false;
    }
}
