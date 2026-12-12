> Renamed on 2026-11-22: formerly `farbound_perf` (0.6.1). New mod ID `definitivtim_greased_gears`, new package, own icon, version 0.7.0. Behaviour is unchanged: the jar was produced by renaming the compiled 0.6.1 jar, not by a new compile.
> Config files are now named after the new mod ID. Remove the old jar when installing this one.

# DefinitivTim's Greased Gears

Small, exact tick and render optimisations for modded Minecraft. Mod id: `definitivtim_greased_gears`. Version 0.11.2, see the sections at the end for 0.5.0 to 0.11.2. Earlier status: 0.4.0 (test build; Coasters scan filter, Async thread check and crack overlay guard were confirmed in client spark profiles of 2026-11-14, the particle sprite memo of 0.4.0 is not yet tested in game).

Built against: Create: Coasters Simulated `0.1.5`, Async `0.2.0+alpha-1.21.1`, Continuity NeoForge `3.0.11`, Flerovium `1.2.0`, NeoForge 21.1, Minecraft 1.21.1.

## What it does in 0.1.0
Create: Coasters Simulated 0.1.5 looks for its cart block and its rivet block in every Sable sub-level, several times per tick.
It does that by reading every block of every non-empty chunk section of the sub-level plot
(`CoasterCartPlotScan.scanBearingCells` and `forEachBearingWorldCell`, 4096 block lookups per section).
The built-in cache (`CoasterCartBearingTickCache`) only holds a result for the same game tick, and the rivet scan does not use it at all.
In the spark profiles of 2026-11-14 this cost 13 to 18 ms per server tick.

This mod replaces the `section.hasOnlyAir()` check inside both scan methods:
a section is also skipped when its block palette does not contain the searched block (`LevelChunkSection.maybeHas`).
The palette check can report "maybe" too often, but never "no" wrongly. Sections that may contain the block are scanned exactly as before.
The scan result is therefore identical to the original, there is no cache that could go stale.

## Added in 0.2.0: Async thread check
Async adds a check to every `LegacyRandomSource.next()`: `ParallelProcessor.isServerExecutionThread()`. That method
builds a stream over the tracked pool threads on every call. In three client spark profiles of 2026-11-14 (shaders
on) this cost 2.1 % to 3.3 % of the render thread, mostly from particle and ambient effect code that draws many
random numbers. The server thread pays the same per random number.

The mixin answers the same question with a plain loop over the same set (`mcThreadTracker.get("Async-Tick")`,
identity comparison with the current thread). The answer is identical, only the stream is gone.
- Log once on first use: `[Greased Gears] Async thread check: fast path is active`.
- spark: `ParallelProcessor.isServerExecutionThread` should drop to a fraction of a percent.
- Without Async, or if Async changes the method, this part does nothing.
- For this part the client benefits too, so the jar is worth having on both sides.

## Added in 0.3.0: Continuity crack overlay guard (client)
Client spark profile of 2026-11-14 next to a machine that breaks blocks, shaders off: 8.9 % of the render thread went
into drawing block breaking overlays (`flerovium$fasterBlockBreakingRendering`), almost all of it inside Continuity
(`StandardOverlayQuadProcessor`, with block lookups in the world for every face, every frame).

The crack overlay only needs the shape of the block model. Fabric Continuity switches its connected and emissive
texture processing off while the overlay is drawn. Continuity NeoForge 3.0.11 does not, and Flerovium's own breaking
renderer (`fastBreakingTexture: true`) does not either. The mixin wraps Flerovium's
`BlockBreakingRenderer.renderBreakingTexture` and uses Continuity's public API
(`ContinuityFeatureStates`): both states are switched off before and set back to their previous value afterwards.
- Log once on first use: `[Greased Gears] Continuity is skipped for block breaking overlays`.
- spark: `flerovium$fasterBlockBreakingRendering` should shrink to a small fraction.
- Only active with Flerovium's `fastBreakingTexture: true`. With that option off, vanilla draws the overlay and this
  patch does nothing.
- Without Continuity or Flerovium this part does nothing.
- Expected to look the same, because the crack texture is laid over the model shape. Not compared in game yet.

## Added in 0.4.0: terrain particle sprite memo (client)
After 0.3.0 a client profile at the same machine still showed 3.8 % in Continuity, 3.1 % of it from
`TerrainParticle.updateSprite`: breaking one block creates dozens of particles and each of them asks for the particle
sprite of that block (`BlockModelShaper.getTexture`), which with Continuity runs the connected texture logic.

The mixin on `TerrainParticle.updateSprite(BlockState, BlockPos)` remembers the last answer. A particle for the same
block state at the same position in the same game tick of the same level takes the remembered sprite instead of
asking again. Any other question goes through the original code.
- Log once: `[Greased Gears] terrain particle sprite memo is active`.
- spark: `TerrainParticle.updateSprite` below `ParticleEngine.destroy` should shrink clearly.
- Works with and without Continuity; without it the saving is small.
- Confirmed for 0.3.0 in profiles of 2026-11-14 at that machine, shaders off: breaking overlays 8.9 % to 1.0 %,
  coaster scan 2.7 % to 0.2 %, Async thread check 2.1 % to 0.0 %.

## Client findings of 2026-11-14 that are not fixed here
- Shaders: about half of the render thread, the shadow pass alone 17 % to 20 %. Only shader settings change that.
- Create, Flywheel and Colorwheel: 12 % to 17 % together, spread over many places, no single hot spot.
- Punchy 3.2b: `ToolTuning.getCustomAnimation`, `SpearStateMachine.isSpearStack` and blacklist matching are recomputed
  every frame (roughly 2 % to 3 %). Needs analysis before caching.

## Install
- Server: put the jar into `mods`. This is where the tick time is.
- Client: optional. The mod has no content and no network packets. On the client it only speeds up the same scan for rendering and sound.
- Without Coasters Simulated the mod does nothing.

## How to check that it works
- `latest.log` at start: `[GreasedGears/]: [Greased Gears] 0.5.0 loaded (..., dynamic lights snapshot, Create small parts distance limit, config screen)`
- `latest.log` once a sub-level is ticked: `[Greased Gears] Coasters Simulated plot scan filter is active`.
  If the second line never appears, the mixin did not apply (for example after an update of Coasters Simulated). The mod then does nothing and breaks nothing.
- spark: `CoasterCartPlotScan.scanBearingCells` should drop from 13 to 18 ms per tick to well under 1 ms.

## Risks
- Not tested in game yet. Test first: place a coaster cart, ride a track, link two carts, break a rivet.
- The mixin targets Coasters Simulated internals. A new version of that mod can make it stop applying (silent no-op, `required: false`).
- If Coasters Simulated fixes the scan itself, remove this patch.

## Build
Sources in `src`, resources in `res`, compile stubs in `stubs`.
`javac --release 21` against the stubs, then `jar cfm` with `res/neoforge.mods.toml` in `META-INF` and the mixin config in the jar root.
Only the classes under `de/definitivtim/greasedgears` go into the jar, never the stubs.
Since 0.8.0 the stubs are complete (the Create stubs were missing before) and the whole mod is compiled from source.
Before the 0.8.0 changes, the classes compiled from source were compared with the 0.7.0 jar: identical bytecode for all 29 classes.


## 0.8.0 (2026-11-26): dynamic lights index and frame cache, backpack render info cache (client)
Built against: Sodium Dynamic Lights `1.0.9` (file name 1.0.10), Sophisticated Backpacks `3.26.23`, Sophisticated Core
`1.5.43`, createdynlight `2.3.1-sodium-sable`, particle_core `0.3.3`, Sable `2.0.6`.
Requirement: "Greased Gears 0.8: Anforderung aus dem Farbound Performance Check", version of 2026-11-26.

Baseline (0.7.0, client, render thread, no DH, 300 s each): base with Create machines and many block entities
(profile c764db03) and scene 2 with little going on and a Sable ship nearby (profile 71f2a917).

| Measurement | Dynamic lights total | self time `lookupFromSnapshot` | Backpack renderer | of that `RenderInfo.deserialize` |
|---|---|---|---|---|
| Base 26.11. | 7.4 % | 6.7 % | 1.4 % | 1.0 % |
| Scene 2 26.11. | 0.1 % | 0.1 % | 3.8 % | 2.9 % |
| Base 23.11. (60 s) | 4.9 % | 3.8 % | 1.9 % | 1.4 % |
| Scene 25.11. (with DH) | 7.2 % | 7.2 % | 1.2 % | 0.8 % |

Callers of the light lookup at the base on 26.11.: block entities through Sable's `getLightColor` redirect 3.1 %,
particles 1.7 %, block models 1.0 %, entities 0.4 %, rest 1.2 %.

Targets: dynamic lights total below 1.5 % and the lookup below 1 % at the base, test mode 0 deviations;
`RenderInfo.deserialize` below 0.1 % and the backpack renderer below 1 % in scene 2.

### Dynamic lights
What Sodium Dynamic Lights 1.0.9 does per lookup (`getDynamicLightLevel`): for every source
`maxDynamicLightLevel(pos, source, current)`, which only counts if the squared distance from the block centre is at most
60.0625 (`MAX_RADIUS` 7.75), then `Mth.clamp(result, 0, 15)`. The result is a maximum, so the order of the sources does
not matter and a source out of range adds nothing.

Deviation from the requirement, decided with Tim on 2026-11-26: the requirement asked to sort the sources when the
snapshot is built. The snapshot is only rebuilt when a source is added or removed, but the sources move: entities
return their live position (`getX()`), createdynlight sources (contraptions, Sable sub-levels) get a new position in
`LevelTickEvent.Post`. Only block entities stay put. An index built with the snapshot would show light at old
positions. Positions only change in the client tick, never while a frame is drawn, so the index is rebuilt per phase.
In the logic test below, an index built only with the snapshot gave 239226 deviations out of 2.4 million lookups.

- `RenderPhase`: one phase is `GameRenderer.render` (shadow pass, main pass, GUI), one is `ParticleEngine.tick` (where
  particle_core updates particle light). Mixins `GameRendererPhaseMixin` and `ParticleEnginePhaseMixin`. Index and cache
  are only used on the render thread inside a phase. The render thread is recognised by identity with the thread
  that runs `GameRenderer.render` (the thread `RenderSystem.isOnRenderThread()` checks for). Every other lookup
  (Sodium chunk builder threads, lookups during the entity tick) uses the plain snapshot loop of 0.5.
- `DynamicLightIndex` (switch `dynamicLightsSpatialIndex`): at the first lookup of a phase the sources are sorted by the
  chunk section of their current position. Reach = `MAX_RADIUS` (read from Sodium Dynamic Lights by reflection) plus
  1/64 block for rounding, so a lookup spans at most 2 x 2 x 2 sections, not 3 x 3 x 3 as in the requirement. The
  candidate list of such a neighbourhood is kept for the phase (4096 slots, compared exactly). Inside it only sources
  whose position of this phase is within reach are passed to `maxDynamicLightLevel`, which computes the value as
  before. No sources at all: 0 at once. Up to 48 sources the plain loop is used (just as fast, same result). If the
  radius cannot be read or is above 15 blocks, the index stays off.
- `LightFrameCache` (switch `dynamicLightsFrameCache`): result per block position for the rest of the phase, keyed by
  the exact x, y, z that reach `getDynamicLightLevel` (compared one by one, no `asLong` packing that could fold two
  positions together). For block entities on a Sable sub-level that is the world position after Sable's transform.
  Applies to every lookup in the phase, not only block entities (decided with Tim): the answer only depends on the
  position. Up to 49152 positions per phase, no ThreadLocal.
- Test mode (switch `dynamicLightsVerify`, off): every 64th lookup on the render thread is also computed exactly like
  the original (live set under the read lock) and compared bit for bit. Up to 20 deviations are logged with position
  and path, every 30 s a summary line.
- The mixin plugin checks that all four methods that change the light sources got their hook. If not, all dynamic
  light fixes stay off, because a stale snapshot could keep a removed light.
- The frequent answer 0.0 is returned as one shared boxed value, so it does not allocate.

Checked outside the game, with a copy of `maxDynamicLightLevel` taken from the bytecode:
- 2.4 million lookups against the original loop (random sources, sources moving between phases, section borders, block
  centres, NaN positions, coordinates up to 67 million including sections that share a packed key, empty sets, all
  switch combinations, cache hits): 0 deviations.
- Deliberately broken variants are all caught: reach 0.3 blocks too small (23390 deviations), neighbourhood not compared
  exactly (21118), memo of an old index reused (crash), index only with the snapshot (239226).
- Rough timing per lookup, sources packed into 96 x 20 x 96 blocks: 100 sources 228 ns loop, 171 ns index; 300 sources
  862 ns loop, 340 ns index; 1000 sources 2327 ns loop, 615 ns index; frame cache hit about 20 ns. Real numbers depend
  on how many sources the base has and how often the same block is asked; only spark in game tells.

Remaining assumption, to be confirmed with the test mode in game: no mod moves a light source while a frame is drawn.

### Sophisticated Backpacks
`BackpackRenderInfo.fromPhysicalStack` builds a new object and calls `RenderInfo.deserialize` every time. Render callers
in 3.26.23: `BackpackDynamicModel$BackpackItemOverrideList.resolve` (tank and battery model), `BackpackItemStackRenderer.renderByItem`
(display item), `BackpackLayerRenderer.renderBackpack` (upgrade activity of a worn backpack). All three only read.

All of the render data is read from one component, `ModCoreDataComponents.RENDER_INFO_TAG` (a `CustomData`). If it is
missing, the legacy migration runs and writes it. `BackpackRenderInfoCache` (switch `backpackRenderInfoCache`):
- Redirects only these three calls, on the render thread.
- Valid while the same stack (identity) still holds the very same component object (identity) in the same client
  level. Any change of upgrades, tanks, battery or display item writes a new component object.
- Stacks without the component are never cached.
- Ring of 32 entries, stack held by a weak reference. The cached result itself holds its stack, so the ring size is
  what bounds memory.
- Colors are not part of the render info, the model reads them from their own components.

### Mixin plugin
`MixinPlugin` (new): after each class is patched it looks for calls to every handler of that mixin and writes a warning
to the log for each hook that did not find its place (for all mixins of the mod, not only the new ones). It changes
nothing that gets applied, any error inside it is caught. If a whole target class is missing, Mixin does not call the
plugin, then only the missing "is active" line shows it.

### Log lines
- `[Greased Gears] dynamic lights spatial index is active`
- `[Greased Gears] dynamic lights frame cache is active`
- `[Greased Gears] dynamic lights test mode: N lookups compared, M deviations` (only with the test mode)
- `[Greased Gears] backpack render info cache is active`

### Not tested in game
Verified: full compile from source, link check of every new reference against the real jars, mixin target signatures
checked against other mods that target the same methods, logic test and timing described above.


## 0.8.1 (2026-11-27): dynamic lights index for Sodium's chunk builder threads (client), GG-9
Measured (client spark profile of 2026-11-27, 30 s while placing and breaking blocks, Farbound 1.5.4, all threads):
Sodium's chunk builder threads ("Chunk Render Task Executor") spent 7.0 % of their time meshing, 5.1 % of that inside
`SodiumDynamicLights.getDynamicLightLevel`, about 73 % of the meshing time. Path:
`SmoothLightPipeline.calculate` -> `LightDataAccess.getLightmap` -> `getDynamicLightLevel` -> `lookupFromSnapshot` ->
`DynamicLightLookup.compute` -> `linear`. In 0.8.0 only the render thread used the index; every other thread kept the
plain loop over all light sources, once per block and neighbour. Visible in Farbound as briefly invisible blocks with
"Chunk Updates: Deferred" and as a stutter with "Soon" (FB-97).

Why the chunk builder threads were left out in 0.8.0: they run while the client tick moves light sources, so an index
of positions could be out of date. What makes it safe now:
- When a light source moves, Sodium Dynamic Lights schedules a rebuild of the sections around its old and new position
  (`updateDynamicLight` -> `scheduleChunkRebuild`, checked in the bytecode of 1.0.9).
- A chunk builder thread only uses an index of the current phase (`RenderPhase`, now volatile). It was built at or after
  the start of the current frame or particle tick, so it already knows where every source moved in the last client tick.
  The rebuild scheduled for a move therefore runs with the new position. Without a current index, the first chunk
  builder thread that needs one builds it under a lock, once per phase; the render thread publishes its own index too.
- The original loop reads positions while the tick moves them, so it has no fixed point in time either. The index uses
  the positions of the start of the current phase and converges to the same picture.

Changes:
- `DynamicLightLookup`: shared, volatile index for the chunk builder threads; `readMargin` synchronized; the render
  thread keeps its own index, frame cache and memo as in 0.8.0. The render thread during the client tick keeps the plain
  loop.
- `DynamicLightIndex`: the neighbourhood memo is now an object per thread (`Memo`): one for the render thread, one per
  chunk builder thread via `ThreadLocal.withInitial`, created once per thread, afterwards only `get()`, no `set()` per
  lookup. Index ids come from an `AtomicLong` (unique across threads, never wraps).
- Switch `dynamicLightsChunkBuilderIndex` (client, default on), needs `dynamicLightsSpatialIndex`.
- Log line: `[Greased Gears] dynamic lights spatial index for chunk building is active`.

Checked outside the game, with the copy of `maxDynamicLightLevel` from the bytecode:
- One render thread and four chunk builder threads at the same time, 600 phases, sources appearing, vanishing and
  moving between phases, NaN positions, coordinates 67 million blocks apart with the same packed key, section borders:
  1.6 million lookups against the original loop, 0 deviations.
- Deliberately broken variants are caught: index of the previous phase treated as current (31701 deviations), reach
  without margin on the chunk builder path (27594), one memo shared by all threads (deviations), memo without index id
  (deviations and a crash).
- Rough timing for one section rebuild (18 x 18 x 18 lookups like Sodium's light cache, sources spread over
  256 x 20 x 256 blocks), on a chunk builder thread: 100 sources 2.1 ms loop, 0.19 ms index; 300 sources 5.7 ms,
  0.28 ms; 1000 sources 17.3 ms, 0.35 ms. Real numbers depend on the base; only spark in game tells.

The verify mode still only compares on the render thread: on chunk builder threads the original itself reads positions
that the tick is changing, so a comparison there would report differences that are not errors.

How to check (GG-9): `/sparkc profiler start --thread *`, 30 s placing and breaking blocks at the same spot as the
baseline. Dynamic lights should be well below 20 % of the meshing time of the chunk builder threads. With
"Chunk Updates: Soon" placing should not stutter any more.

Not tested in game.

## 0.9.0 (2026-12-11): Overpressure cargo flush guard (client)
Built against: Create: Overpressure `0.1.7.4`, Iris `1.8.14-beta.1`.

Measured (client spark profile of 2026-12-11, new scene): `TubeSectionRenderer.renderCargo` calls
`FullyBufferedMultiBufferSource.endBatch` of Iris every frame, 5.8 % of the frame time. The cargo itself costs almost
nothing, the flush draws everything buffered up to that point as a pass of its own.

What Overpressure does (bytecode of 0.1.7.4): `TubeSectionRenderer.render` calls `renderCargo` at the stage
`AFTER_BLOCK_ENTITIES`. `renderCargo` walks `SectionCargoPayload.visuals(level)`, skips expired animations and poses
that are null, calls `PneumaticTubeRenderer.renderSectionCargo` for every remaining item and then always calls
`bufferSource.endBatch()` on `Minecraft.renderBuffers().bufferSource()`, also when no item was drawn. With a shader
pack, Iris replaces that buffer source with `FullyBufferedMultiBufferSource`; its full `endBatch()` draws every
buffered render type at that moment. Iris itself flushes entities later, at the start of the translucent pass, sorted by
transparency type (`MixinLevelRenderer.beginTranslucents`, `endBatchWithType`). Without Iris, Minecraft flushes the
rest of the buffer at the end of `renderLevel`.

What 0.9.0 does (`OverpressureCargoFlushMixin`, `CargoFlushGuard`):
- `@Inject` at the head of `renderCargo`: reset the flag "cargo drawn".
- `@Inject` before the call of `renderSectionCargo`: set the flag.
- `@Redirect` of the `endBatch()` call at the end: flush as before if the flag is set, skip it otherwise.
- Nothing is left out. Without a flush the buffered content is drawn at the next regular flush of Iris or Minecraft,
  where it would be drawn without Overpressure. Frames with cargo behave exactly as before.
- All three hooks are needed. `HookStatus.overpressureComplete` is false by default and only set to true by the mixin
  plugin when it found all three in the patched class. If one is missing, the guard stays off and a warning is logged.
- Switch `overpressureFlushGuard` (client, default on). Log line on the first skipped flush:
  `[Greased Gears] Overpressure cargo flush guard is active`.

What to expect: part of the 5.8 % only moves. The buffered entities still have to be drawn, now in Iris' own pass. The
real saving is the extra pass in the middle of the frame (a second round of draw calls and state changes, and render
types split into two batches). Only an A/B in game shows how much is left.

Picture: frames with cargo unchanged. Frames without cargo: drawn in the order Iris or Minecraft use without
Overpressure. Possible but unlikely difference: translucent entities in a slightly different order than with the early
flush.

How to check (A/B):
1. Same spot as the baseline, no cargo moving through the tubes in view. `/sparkc profiler start`, 60 s, switch on.
2. Same with `overpressureFlushGuard = false` (mod list, DefinitivTim's Greased Gears, Config, no restart needed).
3. Compare frame time in total, not only `renderCargo`: the part that moved shows up under Iris' flush in the
   translucent pass.
4. Look at entities, item frames and glass or water behind them with and without the switch.

Checked outside the game: compile, descriptors of `renderCargo`, `renderSectionCargo` and `endBatch()` compared with
the bytecode of 0.1.7.4 (exactly one `endBatch()` call in `renderCargo`), logic test of the guard (frames without
cargo skip, frames with cargo flush, hooks incomplete always flush, a missing head hook does not leak the flag).
Mixin itself could not be run here. Not tested in game.

License: Create: Overpressure uses its own "Create: Overpressure Source-Available License 1.0". This mod copies none of
its code and only changes one call at runtime. The license only expressly allows add-ons that use interfaces the
project exposes on purpose, and forbids distributing derivative works as a separate mod. Whether a runtime patch counts
as such is for DefinitivTim to decide before publishing this version. A proposal for the author is in
`upstream/overpressure_cargo_flush.md` next to the repository.

## 0.9.1 (2026-12-12): flush guards for Simulated Coasters and SeeU (client)
Built against: Create: Simulated Coasters `0.1.6`, SeeU `0.9.6`, Iris `1.8.14-beta.1`.

Measured (client, render thread, same scene on 2026-12-11 with 0.8.1 and on 2026-12-12 with 0.9.0), Iris
`FullyBufferedMultiBufferSource.endBatch` by caller:

| Caller | 0.8.1 | 0.9.0 |
|---|---|---|
| Overpressure `TubeSectionRenderer.renderCargo` | 5.8 % | 0.0 % |
| Simulated Coasters `onRenderLevelAfterBlockEntities` | 0.2 % | 5.0 % |
| SeeU `VoxySeeUNeoForgeClient.onRenderLevel` | 1.2 % | 0.6 % |
| regular Iris flush | 1.2 % | 2.1 % |
| total | 8.4 % | 7.8 % |

Three mods flush the Iris entity buffer in the middle of the frame. Whoever flushes first draws everything buffered so
far, so the Overpressure guard of 0.9.0 mostly moved the work to Coasters. Real extra cost only comes from the extra
passes (quad sorting, shader and framebuffer changes). Net saving of 0.9.0: about 0.7 to 1 percentage points.

### Why Simulated Coasters flushes there (bytecode of 0.1.6)
`SimulatedCoastersClient.onRenderLevelAfterBlockEntities` returns unless the stage is `AFTER_BLOCK_ENTITIES`. Then:
the outline helpers (`CoasterCart*Outline*.renderFrame`, `CoasterCartPlacementPreviewRenderer.renderFrame`; they fill
Catnip's outliner and do not touch the buffer source), `CoasterCartClientFrameCache.beginRenderFrame`, then
`CoasterCartWorldRenderer.render`, `CoasterCartTrainCouplingRenderer.render`, `ChainLiftSpanRenderer.render`,
`BalloonTetherRenderer.render`, all into `Minecraft.renderBuffers().bufferSource()`, and at the end always
`bufferSource.endBatch()`. The flush is there to get the geometry Coasters just buffered on screen at this stage.
Nothing in Coasters reads back what block entities drew, the renderers only add vertices. Whether Coasters' own
picture depends on the order (translucent glue strands, tethers) only matters in frames where it drew something, and
those frames keep the flush. So the guard only skips when Coasters drew nothing at all, which is stricter than "no
coaster and no rivet sub-level in range": also chain lifts, tethers and couplings count.

How "drew nothing" is detected: Coasters' renderers ask for buffers in many places (bottom slice, wheel axis, glue,
couplings, chain lift spans and end caps, tether ribbons), partly through lambdas and helper methods. Hooking every
call site would break with the next Coasters update. Instead the guard watches whether anything asks the main buffer
source for a buffer while the handler runs (`FlushWatch`). If nothing asked, nothing was drawn.

### SeeU (bytecode of 0.9.6)
`VoxySeeUNeoForgeClient.onRenderLevel` calls `FarPlayerRenderer.render`. That returns unless the stage is
`AFTER_ENTITIES`, then walks the tracked far players, draws each visible one (and its vehicle) with
`EntityRenderDispatcher.render` into the main buffer source, calls `bufferSource.endBatch()`, and afterwards removes
proxies of players that are gone. An early return as asked in the requirement would also skip that clean-up, and proxy
entities of players that left would stay in memory. So only the flush is skipped when nothing asked for a buffer; the
loop and the clean-up still run. In singleplayer the list of far players is always empty, so the flush is always
skipped there.

### What 0.9.1 does
- `BufferSourceWatchMixin` (Minecraft `MultiBufferSource$BufferSource.getBuffer`) and `IrisBufferSourceWatchMixin`
  (Iris `FullyBufferedMultiBufferSource.getBuffer`, which overrides without calling super): `@ModifyVariable` at the
  head, hands the render type back unchanged and sets a flag while a watch is open. `ModifyVariable` instead of
  `Inject` so no callback object is created per request. Cost outside a watch: one static field read per request.
- `CoastersFlushMixin`: `@Inject` head of `onRenderLevelAfterBlockEntities` opens the watch, `@Inject` at every
  return closes it, `@Redirect` of the `endBatch()` call goes to `FlushGuards.coastersEndBatch`.
- `SeeuFlushMixin`: the same on `FarPlayerRenderer.render`, `FlushGuards.seeuEndBatch`.
- A flush is only skipped if nothing asked for a buffer, the switch is on, all hooks of that mixin were confirmed by
  the plugin, and the buffer source is exactly Minecraft's `BufferSource` or Iris' `FullyBufferedMultiBufferSource`
  with a confirmed watch hook. Any other buffer source always flushes.
- All flags start false and are only set by the mixin plugin (`HookStatus.coastersComplete`, `seeuComplete`,
  `bufferWatchVanilla`, `bufferWatchIris`). The plugin only touches `HookStatus`, never a class that refers to
  Minecraft's render classes, because it runs while `BufferSource` itself is being patched.
- Switches (client, default on): `coastersFlushGuard`, `seeuFlushGuard`; `overpressureFlushGuard` of 0.9.0 stays. Each
  can be switched separately and applies without a restart.
- Log lines on the first skipped flush: `[Greased Gears] Simulated Coasters flush guard is active`,
  `[Greased Gears] SeeU flush guard is active`. Warnings if a hook is missing, then that guard always flushes.

Picture: frames in which a mod drew something keep its flush and look exactly as before. In frames where it drew
nothing, the buffered content of others is drawn at the next regular flush of Iris (start of the translucent pass,
sorted by transparency type) or Minecraft, as without these mods. Possible but unlikely difference: translucent
entities in a slightly different order than with the early flush.

What to expect: with all three guards on and nothing of the three mods in view, Iris flushes the entity buffer once per
frame instead of up to four times. The drawing itself only moves to the regular flush. Saved are the extra passes.
Expectation: at most 1 to 2 % less frame time.

Checked outside the game: compile; descriptors and the single `endBatch()` call in Coasters' handler and SeeU's
`render` compared with the bytecode; `getBuffer` of Iris 1.8.14 checked; no Iris mixin on `BufferSource`. Logic test
of `FlushWatch` and both guards: skip without requests, flush with requests, unknown buffer source always flushes,
unconfirmed hooks always flush, requests before or between watches do not count, early return resets the watch,
switches separately. Mixin itself could not be run here. Not tested in game.

### Acceptance A/B (from the requirement of 2026-12-12)
Conditions: same scene as on 11 and 12 Dec; FPS limit unlimited, Afterburner limiter off; at least 15 minutes after
start; `/sparkc profiler start --timeout 120`, plus an F3 screenshot with FPS for each run.
1. All three switches off (`overpressureFlushGuard`, `coastersFlushGuard`, `seeuFlushGuard`).
2. All three switches on.
Compare: Iris flush in total, quad sorting, `glUseProgram`, `glBindFramebuffer`, FPS from F3.
Visual check with all switches on: coaster with glass or water behind it, Overpressure tubes with cargo, SeeU with a
second player on the server. No rendering errors, no wrong order of translucent parts.
Result: if run 2 saves less than 1 %, all three guards get default off and the topic is closed.

License: Simulated Coasters and SeeU are MIT licensed (per their `neoforge.mods.toml`). This mod contains none of their
code, it only patches them at runtime.

## 0.9.2 (2026-12-12): Coasters flush guard fixed, debug log for the flush guards (client)
Measured (client, render thread, 0.9.1, all three guards on): SeeU flush 0.6 % to 0.0 %, Overpressure 0.0 %, but the
Coasters guard did not skip: `onRenderLevelAfterBlockEntities` -> `redirect$...$dt$flushGuard` ->
`FlushGuards.coastersEndBatch` -> `FullyBufferedMultiBufferSource.endBatch`, 5.6 % of the frame time, while Coasters'
own drawing in that handler was below 0.2 %. Scene: many Sable sub-levels (22 honey glue, 14 super glue), Create
machines, power grid.

Cause (bytecode of Simulated Coasters 0.1.6): not sub-levels or rivets. `CoasterCartTrainCouplingRenderer.render`
asks for `bufferSource.getBuffer(RenderType.solid())` right at its start, before it reads the train links and returns
because there are none. The 0.9.1 watch treated every buffer request as "drew something", so this empty request kept
the flush in every frame.

Fix: "drew something" now means bytes were written. Iris adds `getUsedSize()` (interface `MemoryTrackingBuffer`) to
Minecraft's `BufferSource` (`MixinBufferSource`: shared buffer plus fixed buffers) and has it on its own
`FullyBufferedMultiBufferSource` (sum over its `SegmentedBufferBuilder`s); both end in the `writeOffset` of the
`ByteBufferBuilder`s, which grows with every vertex. The watch reads it right after the stage check of the handler
(injection at the first `Minecraft.getInstance()` call, so only once per frame and not for every render stage) and
again at the flush. Equal means nothing was written, and the flush is skipped. The method is looked up once per class
through `MethodHandles.publicLookup()`, only if the class implements Iris' `MemoryTrackingBuffer`; no Iris class is
referenced directly. The same rule applies to SeeU.
- Without Iris there is no byte count. Then the 0.9.1 rule stays: skip only if nothing asked for a buffer. So without
  Iris the Coasters flush stays (because of the coupling renderer). Without Iris that flush is cheap.
- A partial flush inside the handler (`BalloonTetherRenderer.renderLeashRibbon` calls `endBatch(RenderType)`) can
  lower the count; then the counts differ and the flush stays. Only an exact match after writing and flushing the same
  amount would skip, and then that content was already drawn by its own flush.

Check of the requirement (c), do coasters drawn elsewhere depend on this flush: Simulated Coasters 0.1.6 only uses the
main buffer source in two handlers of `SimulatedCoastersClient`: this one (`AFTER_BLOCK_ENTITIES`) and
`onRenderWorldBezierHandles` (`AFTER_LEVEL`), which flushes its own render types itself. The cart bodies are Sable
sub-levels drawn by Sable, the rivet light (`RivetSubLevelRenderLight`) and `BlockRenderDispatcherCoasterMixin` do not
use the main buffer source. So nothing of Coasters drawn elsewhere waits for this flush. When a cart is close enough
for the handler to draw its bottom slice, wheels, glue or couplings, bytes are written and the flush stays as before.

Debug log, switch `flushGuardDebug` (client, default off): per guard (Overpressure, Simulated Coasters, SeeU) at most
one line every 5 seconds, for example
`[Greased Gears] flush guard debug, Simulated Coasters: 290 skipped, 0 flushed; last skip: nothing written (a buffer was requested but stayed empty) [now: skipped]`
or with the reason for a kept flush: `drew 1536 bytes`, `switch off`, `hooks missing, guard disabled`,
`buffer source ... is not watched`, `no byte count (no Iris), a buffer was requested`.

Checked outside the game: compile; injection points against the bytecode (first `Minecraft.getInstance()` comes right
after the stage check in both handlers); `getUsedSize` of Iris 1.8.14 on `FullyBufferedMultiBufferSource` and the mixin
on `BufferSource`. Logic test, 12 cases: empty buffer request with Iris skips (the 0.9.1 bug), written bytes keep the
flush also without a getBuffer hook, without Iris a request keeps and no request skips, unknown buffer source and
switch off keep, requests before a watch do not count. Not tested in game.

Acceptance: same scene, all three switches on: Coasters flush below 0.1 %; with `flushGuardDebug` on the log shows
"skipped" for Simulated Coasters as long as no coaster is in view. Visual check: coaster in front of glass or water,
sub-level with honey glue, no rendering errors.

## 0.10.0 (2026-12-12): Vista live feed: render origin, Sable wedges, balloon framebuffer (client)
Built against: Vista `6.0.4` (Moonlight `3.9.5`), Flywheel `1.0.6` (in Create 6.0.10), Colorwheel `1.3.3`, Sable `2.0.6`,
Create Aeronautics `1.3.3` (bundled), Iris `1.8.14-beta.1`.

Measured (client, render thread, two profiles 65 s apart, 5 h uptime, 0.9.2, a television with live feed in view, Vista
defaults `render_distance 64`, `max_update_fps 10`, `resolution_scale 8`): Vista feed in total 13.9 % / 11.2 %, of that
`ClrwlMeshPool.uploadAll` 4.3 % and `AdvancedFbo$Builder.build` (Aeronautics `ClientBalloonEffectRenderer`) 1.4 %;
`ClrwlMeshPool.uploadAll` in the main view 2.7 % (0.4 % without feed).

Visual bug (confirmed 2026-12-12): with a live feed running (Hollow Cassette in the television) black, long wedges start
from the crosshair on Sable physics objects. Without the cassette they do not appear.

### Cause 1: the feed moves Flywheel's render origin (bytecode)
- Flywheel stores instance positions relative to a render origin. Each frame `VisualizationManagerImpl$LateInit` calls
  `Engine.updateRenderOrigin(camera)`. Colorwheel's `ClrwlEngine.updateRenderOrigin` (and Flywheel's
  `EngineImpl.updateRenderOrigin`) move the origin to the camera if it is more than 256 blocks away
  (`sqrMaxOriginDistance` = 256 * 256), call `onRenderOriginChanged` (all instancers `clear()`), and Flywheel then
  recreates all block entity, entity and effect visuals.
- Vista renders a feed with a full `LevelRenderer.renderLevel` and the camera of the view finder
  (`VistaLevelRenderer.renderLevel`). With a view finder more than 256 blocks from the player the origin jumps to the
  feed camera in the feed frame and back in the next main frame: two full recreations per feed frame, and with them all
  meshes released and allocated again, so `ClrwlMeshPool.uploadAll` (which uploads the whole buffer on any change) runs
  in the feed and in the next main frame.
- The wedges: Sable computes the transforms of its embedded Flywheel visuals (sub-level block entities) in
  `RenderDispatcherImplMixin.sable$onStartLevelRender` at the HEAD of `onStartLevelRender`, relative to
  `VisualizationContext.renderOrigin()` at that moment (`BlockEntityStorageMixin.sable$updateEmbeddingTransforms`).
  `beginFrame`, which moves the origin, only runs afterwards. In every frame in which the origin jumps, the sub-level
  parts are therefore drawn with transforms relative to the previous origin, offset by the jump. Geometry lands near or
  behind the camera and is stretched into long wedges from the screen centre. Without a feed this only happens once per
  256 blocks of travel (rarely noticed); with a distant feed camera it happens in every feed frame and in the main
  frame right after it.
- Sable's own sub-level poses (`FlywheelCompatNeoForge.preVisualizationFrame`, `ClientSubLevel.renderPose(partialTick)`)
  do not depend on the camera and are not left stale by the feed.

### Fix 1 (switch `vistaFeedMeshReuse`)
`ColorwheelOriginMixin` and `FlywheelOriginMixin`: `@Inject` at the head of `updateRenderOrigin`, cancellable. While
Vista renders a view, it answers "not moved". The feed uses the origin of the main view; Sable's transforms and the
engine agree; nothing is cleared or recreated. Main frames move the origin as before. Positions stay correct, only
further from the origin (a little float precision for very distant feed cameras).
- Vista is not patched. `VistaViews` calls Vista's public `VistaLevelRenderer.isRenderingLiveFeed()` (true while
  Vista's render stack is not empty, feeds and mirrors), looked up once by name.
- Safety: at the start of a game frame no Vista view can be in progress. `GameRendererFrameMixin` checks there, at every game
  frame start; if Vista still reports a view (stack stuck after an error), the hold is off until Vista reports no view
  at a frame start again. A stuck Vista can never freeze the origin of the main view.
- Requirement (a) also asked to avoid re-uploading unchanged meshes. A first draft kept released meshes in Colorwheel's
  pool for 3 seconds. With the origin cause found that is not needed any more and was taken out again: less patching,
  no meshes held longer than Colorwheel would. If uploads stay high, the debug log below shows it.

### Cause 2: Aeronautics hot air framebuffer (bytecode of 1.3.3)
`ClientBalloonEffectRenderer.onRenderLevelStage` (Veil stage `AFTER_SOLID_BLOCKS`) only draws the effect without a
shader pack: if hot air rendering is off in the config or a shader pack is in use (`Veil.IRIS && Iris.isPackInUseQuick()`)
it calls `freeFbo()` and returns. Vista renders feeds without the shader pack (Vista option `iris_off_hack = true`). So
every feed frame builds the overlay framebuffer at window size (`AdvancedFbo.withSize(window).addColorTextureBuffer()
.setDepthTextureBuffer().build(true)`), and the next main frame with shaders frees it.
- Not a leak: `freeFbo()` calls `AdvancedFbo.free()` and sets the field to null before every rebuild. VRAM stays
  stable, it is constant allocation and freeing of a window-sized color and depth texture, up to 10 times a second.
- Resolution is not the reason: the size check uses the window size, which Vista does not change (it only swaps
  `Minecraft.mainRenderTarget`).

### Fix 2 (switch `balloonFboReuse`)
`AeronauticsBalloonFboMixin`: `@Redirect` of the first `freeFbo()` call (ordinal 0, the "config off or shader pack in
use" branch). It only skips the free if the switch is on, hot air rendering is on in Aeronautics' config, and a Vista view
was rendered within the last 10 seconds. The next feed frame then finds the framebuffer with the right size. All other
frees stay: config off, no level, no balloons, window resized, and after 10 seconds without a Vista view. An `@Inject`
at the first `Minecraft.getInstance()` (reached only when the effect is drawn, so in feed frames) notes the Vista view.

### Debug log (switch `vistaFeedDebug`, default off)
At most one line every 5 seconds, for example
`[Greased Gears] Vista debug (5 s): origin moves held in Vista views 50, origin moves (normal) 0; full mesh uploads (Colorwheel) 0; balloon framebuffer kept 50, freed 0`.
"origin moves held" only counts calls in which the origin would really have moved, so a value above 0 confirms cause 1
for the scene. `ColorwheelMeshPoolMixin` only counts `uploadAll` for this line and changes nothing.

### Also fixed: Create small parts distance limit used the world origin (0.5.0 to 0.9.2)
The stub of `Vec3` had `public final double x = 0, y = 0, z = 0`. Those are compile-time constants, so javac compiled
`camera.x` in `SmallPartsCull` as `0.0`: the distance was measured from the world origin instead of the camera. The
feature is optional and off by default (also off in Farbound). With it switched on, small parts far from 0/0/0 were
hidden regardless of where the player stood. The stub now has non-constant fields; `SmallPartsCull` reads the camera.

### Checked outside the game
Compile; injection points against the bytecode (`updateRenderOrigin(Camera)Z` in `ClrwlEngine` and `EngineImpl`,
fields `renderOrigin` and `sqrMaxOriginDistance`, `freeFbo` ordinal 0 and `Minecraft.getInstance()` ordinal 0 in
`onRenderLevelStage`, `uploadAll()V`); no other mod hooks `updateRenderOrigin`. Logic test of `VistaViews`, `OriginHold`
and `BalloonFbo` with a stand-in for Vista's class: without Vista nothing changes, in a feed the origin is held, in the
main frame not, a stuck Vista at frame start disables the hold, framebuffer kept only with hook, hot air on and recent
view. `SmallPartsCull` now reads `Vec3.x/y/z` (javap). Not tested in game.

### Acceptance (from the requirement of 2026-12-12)
Visual bug first: 30 minutes with running feed and moving physics objects in view, no wedge; counter-check with
`vistaFeedMeshReuse` off: the wedge appears again. Then performance: same scene, television with feed in view, FPS
limit unlimited, Afterburner limiter off, at least 15 minutes after start, `/sparkc profiler start --timeout 120` plus F3
screenshot, both switches off and both on. Targets: `ClrwlMeshPool.uploadAll` in the main view below 0.5 %, in the feed
below 1 %; `AdvancedFbo$Builder.build` in the feed below 0.1 %; Vista feed in total clearly below 10 %; VRAM stable over
30 minutes; Create machines and balloons in the feed correct.

Note for the visual check: with `iris_off_hack` the feed renders without the shader pack, while Colorwheel only draws
with an Iris pipeline (`ClrwlEngine.render` -> `handleInvalidPipeline` otherwise). Flywheel parts of Create machines
(shafts, cogs) may therefore be missing in the feed already without this mod. This mod does not change that; compare
with both switches off first.

License: Vista uses the Supplementaries Team License; Vista is not patched, only its public method is called (allowed
use as a dependency, 2.1). Colorwheel LGPLv3, Flywheel MIT, Create Aeronautics code MIT: patched at runtime, no code
copied. Sable (PolyForm Shield 1.0.0) is not patched.

## 0.11.0 (2026-12-12): Diegesis station lookup cache, Hands On wok check cache (client)
Built against: Diegesis `1.0.0-beta.25`, Hands On: Let's Do `1.3.4`, Hands On Delight `1.10.0` (checked for station
predicates). All MIT.

Measured (client, render thread, new scene, 0.10.0, 120 s, 11.7 min after start): Diegesis in total 0.3 % (beta.19.4,
26 Nov), 1.1 % (beta.24, 11 Dec), 2.4 % (beta.25, 12 Dec). Of that `ClientStations.scanIdle` 1.3 to 1.5 % every client
tick: `StationRegistry.find` -> `StationType.matches` 1.2 % (of that `Stream.anyMatch` 1.0 %, 0.66 % only for building
the stream, the actual `BlockState.is` about 0.1 %; `ImmutableCollections.Set.contains` 0.2 %), own time 0.16 %.
Hands On `WokStation.isWok`, called for every drawn block entity (hook `drawnByScene` in
`BlockEntityRenderDispatcher.render`), also on Sable sub-levels: 0.44 %.

### What the code does (bytecode)
- `ClientStations.scanIdle(LocalPlayer)`: returns if no station is registered; otherwise for every chunk in a square
  around the player, for every block entity not already a station: `StationRegistry.find(be.getBlockState())`, and if
  present, a lambda creates the idle station.
- `StationRegistry.find(state)`: `BY_BLOCK.get(state.getBlock())`, each candidate `StationType.matches(state)`; then
  every type in `BY_TAG`. `BY_BLOCK` and `BY_TAG` only change in `register`.
- `StationType.matches(state)`: `blocks.contains(block)` or `tags.stream().anyMatch(state::is)` or
  `lateBlocks().contains(block)`, and then `condition.test(state)`. `lateBlocks()` resolves the suppliers once.
- The `when` predicates in the pack only read the block state: Diegesis default (always true), Hands On wok
  (`WokAndBowlWok.hasSteamer`: block state property), Hands On Delight keg (`isSingle`, `isStanding`, constants).
- So `find(state)` only depends on the block state, the registered types and the tags.
- `WokStation.isWok(be)`: `be.getBlockState().is(WOK.get())`, and `WOK` is a supplier that calls
  `BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("wok_and_bowl", "wok"))` on every call.

### What 0.11.0 does
- `DiegesisScanCacheMixin`: `@Redirect` of the `StationRegistry.find` call in `scanIdle` to `StationCache.find`:
  identity map block state -> result (`Optional.empty()` included). Only this call site; opening a station and every
  other call of `find` work as before.
- `HandsOnWokMixin`: `@Redirect` of `Supplier.get()` in `isWok` to `StationCache.wok`: the wok block is resolved once
  and kept. The check `state.is(block)` stays. This is cheaper than a cache per block state as asked and gives the
  same result: the block registry is frozen in a world, the block for `wok_and_bowl:wok` cannot change (without
  Wok and Bowl it is the registry default, also constant).
- When the caches are used: only after the first `TagsUpdatedEvent` of the session (registered on the client in
  `PerfMod`, sent when joining a world, after `/reload` and datapack changes). Then registries are frozen and tags known.
  Every `TagsUpdatedEvent` and every `StationRegistry.register` (`DiegesisRegisterMixin`) empties both caches. Before
  the first `TagsUpdatedEvent` nothing is cached.
- Threads: the caches are only used on the client thread. `TagsUpdatedEvent` can come from the integrated server thread;
  it only raises a volatile generation counter, and the client thread empties the caches when it sees a new value.
- Switches (client, default on): `diegesisStationMatchCache`, `handsonWokCheckCache`. Hooks: if the redirect in
  `scanIdle` or the registration hook is missing after a Diegesis update, the station cache stays off and a warning is
  logged; the same for `isWok`.
- Risk: a station type of another mod whose `when` predicate reads more than the block state (for example a config
  value) would only see that change after the next tag reload. None of the stations in the pack does that.

### Checked outside the game
Compile; redirect targets against the bytecode (single `StationRegistry.find` call in `scanIdle`, single
`Supplier.get()` in `isWok`, `register(StationType)StationType`). Logic test with stand-ins, 11 cases: nothing cached
before tags, after tags 200 lookups of two states ask Diegesis twice, "no station" is cached, `/reload` and a new
registration are seen at once, missing hooks always ask Diegesis, the wok block is resolved once and again after a tag
reload. Not tested in game.

### Acceptance (from the requirement of 2026-12-12)
Same scene, FPS limit off, at least 15 minutes after start, `/sparkc profiler start --timeout 120`, F3 screenshot; both
switches off and both on. Targets: `ClientStations.scanIdle` below 0.3 % (baseline 1.3 %), `WokStation.isWok` below
0.05 % (baseline 0.44 %). Function test: stove, wok, oven and bowl are recognised and animated as before, also after
`/reload`.

## 0.11.1 (2026-12-12): collection from the Farbound performance check (client, Loconautics part also server)
Built against: Iris (FullyBufferedMultiBufferSource as in the pack), Create: Coasters Engineered `1.1.1`, Loconautics
`0.1.4BETA`, FancyMenu `3.11.2`, Subtle Effects `1.15.3` with Fzzy Config `0.7.7`, Curios `9.6.1`, Accessories
`1.1.0-beta.54`, Accessories Compat Layer `0.1.13`, Distant Horizons `3.4.1`, Colorwheel `1.3.3`. All seven points of
the requirement "Greased Gears 0.11: Sammelanforderung" in one version, as decided. Every point has its own switch, all
default on; the debug switches stay off.

### 1. Generic flush guard (switch `genericFlushGuard`)
- Bytecode: Coasters Engineered `LinearMotorFinRenderer.onRenderLevelStage` (AFTER_BLOCK_ENTITIES) draws cutout fins
  only near anchors and then always calls `endBatch()`, nothing after it. Loconautics `LoconauticsClient.onRenderLevelStage`
  flushes at AFTER_ENTITIES after its cables and screw links, and at AFTER_WEATHER after its debug lines, followed by
  `LateParticles.renderAll`, which draws translucent particles of its own with the Tesselator.
- Iris: `FullyBufferedMultiBufferSource.getBuffer` hands out the `BufferBuilder` of the render type from a
  `SegmentedBufferBuilder` (one object per type until the next flush). `endBatch()` draws every collected segment.
- What 0.11.1 does: listeners with the highest and the lowest priority on `RenderLevelStageEvent` open and close a
  window (Veil's stage events are posted from inside the NeoForge event). Inside the window every buffer Iris hands out
  is noted with its vertex count (Minecraft's own field `vertices`, read through `BufferBuilderVertexCountMixin`; every
  write path counts it up, it is what `build()` uses). At `endBatch()` of Iris' buffer source the flush is skipped if
  no noted builder got a vertex since the window opened or since the last real flush. Cheaper than the byte count of
  0.9.2: one field read per noted buffer, no walk over all buffers.
- Limits, deliberately stricter than the requirement: only the stages AFTER_ENTITIES and AFTER_BLOCK_ENTITIES. There
  the skipped content is drawn at Minecraft's full flush before the translucent terrain, and only opaque or depth
  tested content follows. At AFTER_WEATHER Loconautics draws translucent particles right after its flush; skipping
  there could change the blend order, so later stages are left alone. A buffer that is not a plain `BufferBuilder`
  keeps the flush. More than 48 buffers in one window keep the flush. Nested stage events close the window.
- The guards for Overpressure, Coasters and SeeU decide first; when they flush, the flush passes through unchanged.
- Debug: `flushGuardDebug` writes one line every 5 s per trigger (stage plus the class and method that called
  `endBatch`), with skipped and kept counts and the last reason.

### 2. Diegesis and Hands On
Already in 0.11.0, unchanged.

### 3. FancyMenu pose stack guard (switch `fancyMenuPoseStackGuard`)
- Bytecode: `MixinPoseStack` hooks TAIL of `pushPose`, `popPose`, `scale`, `mulPose` and `translate(FFF)`; after
  updating its own per-stack deques it calls `RenderTranslationUtil.setActiveRenderTranslation_FancyMenu`
  (ThreadLocal.get plus three field writes), `RenderScaleUtil.setActiveRenderScale_FancyMenu` (ThreadLocal.set of a
  boxed Float) and `RenderRotationUtil.setActiveRenderRotation_FancyMenu` (ThreadLocal.get plus copy).
- Who reads them: only FancyMenu's GUI code (GuiGraphics scissor hooks, blur, smooth shapes, markdown scaling,
  panorama). `MixinGuiGraphics` resets all three at the end of every GuiGraphics constructor, and Minecraft creates the
  frame's GuiGraphics after `renderLevel`. So the values written while the world is drawn are never read.
- What 0.11.1 does: between HEAD and RETURN of `GameRenderer.renderLevel` the translation and rotation writes go to a
  private dummy state object, the scale write is left out. FancyMenu's per-PoseStack deques are untouched. Without
  both renderLevel hooks the guard stays off. A frame start repairs the span if renderLevel threw.
- Residual risk: a mod that builds its own GuiGraphics inside the world pass and uses FancyMenu's scissor there would
  see reset values instead of the last world pose. Not found in the pack.

### 4. Subtle Effects config tick cache (switch `subtleEffectsConfigTickCache`)
- Bytecode: `FireflyManager.tick`, `canPlaySound`, `canSpawn` call `ValidatedCondition.get()` on up to eleven config
  values per looked-at block; `BiomeEffectsManager.tick` calls `ValidatedField.get()` on density and biome list (the
  biome lists are `ValidatedCondition`s). `ValidatedCondition.get` walks its conditions (other config values, mod
  loaded checks) and then maps the stored value or calls the fallback.
- What 0.11.1 does: redirect of these call sites; inside one client tick (ClientTickEvent.Pre to Post, client thread
  only) each value object is asked once. Emptied at every tick start. Config screens and config syncs are handled
  between ticks, so a change is seen at the next tick, as without the mod.

### 5. Curios and Accessories frame caches (switches `accessoriesCapabilityCache`, `accessoriesCosmeticLookupCache`)
- Bytecode: Curios' entity capability provider (`Curios.lambda$registerCaps$1`) builds `new CurioInventoryCapability`
  for every lookup; the Compat Layer's constructor hook also calls `AccessoriesCapability.get`. Accessories' own
  capability is already kept in a field of the entity. `ArmorSlotTypes.getAlternativeStack` (cosmetic armor) does
  capability, slot reference, container, visibility, cosmetic item and client option for every call.
- What 0.11.1 does: both answers are reused per entity (and slot) inside one game frame on the render thread, emptied
  at every frame start. Deviation from the requirement ("per tick"): a tick spans several frames, so a per-tick cache
  could show a change one tick late; per frame it cannot, because packets, input and screens are handled between
  frames. The Curios object reads the live inventory, so reuse gives the same answers.
- Without both frame hooks (`GameRenderer.render` HEAD and RETURN) both caches stay off. A client tick start closes a
  frame span that ended with an error.

### 6. Loconautics speed check guard (switch `loconauticsSpeedCheckGuard`, common)
- Bytecode: `KineticControlsSpeedMixin` (HEAD of `KineticBlockEntity.getSpeed`, every kinetic block entity, all
  threads) calls `TrainActorControls.isDisabled(BlockEntity)`: null checks, then `controllable(state)` =
  `AllItemTags.CONTRAPTION_CONTROLLED.matches(block.asItem())`, false for nearly every machine; only then the Sable
  sub-level and train state.
- What 0.11.1 does: `controllable` is remembered on the block state itself (one int per state, added by
  `BlockStateControlledMixin`) with a tag generation; every `TagsUpdatedEvent` (server and client) starts a new
  generation. This is the early return of the requirement.
- Not done: the per block entity and tick cache of the rest. Sub-level and train state can change inside a tick, a
  cached answer could let a machine run or stop one tick late. It only concerns the few controlled blocks.

### 7. Distant Horizons (switch `dhRenderParamReuse`; `dhIrisProgramBindGuard` not built)
- Bytecode of `GlDhTerrainShaderProgram.render` per buffer: `MODEL_POS.set`, `EventParam.update(apiCopy, MODEL_POS)`
  (copies all frame values including the matrices), DH program `bind()` (glUseProgram plus VAO), `setModelOffsetPos`
  (DH uniform), `fireAllEvents(DhApiBeforeBufferRenderEvent)` (Iris binds its own program and sets the model position),
  `clearLevelReferences()` (level wrapper to null), then vertex buffer bind and draw.
- 7b, what 0.11.1 does: the full `update` runs for the first buffer of a pass; for further buffers of the same pass
  and the same source only the plain fields and the model position are set (render pass, partial ticks, clip planes,
  Y offset, level wrapper, render definition, fog flag). The matrices are not copied again. Pass start = HEAD of
  `render`; without both hooks the switch stays off.
- 7a not built: Iris' glUseProgram is not redundant. DH binds its own program before every buffer, so the program in
  use is never Iris' one when Iris binds. Skipping Iris' bind would draw with DH's program. Skipping DH's bind instead
  would also need skipping DH's uniform write (it would land in Iris' program) and only works while Iris really takes
  over, which depends on the shader pack. Too fragile for "picture identical"; can be looked at separately.

### 8. Vista feed mesh grace (part of `vistaFeedMeshReuse`, no new switch)
- 0.10 measurement: with a feed, `ClrwlMeshPool.uploadAll` still at 1.7 % in the main view.
- What 0.11.1 does: in `ClrwlIndirectDraw.delete` and `ClrwlInstancedDraw.delete` the release of the last mesh
  reference is held back for 3 s while Vista was active in the last 10 s. If a draw takes the mesh again, the held
  reference is simply let go (no upload). Otherwise it is released after 3 s, as Colorwheel would have done. Expiry at
  HEAD of `ClrwlMeshPool.flush`; everything held is released at HEAD of `ClrwlMeshPool.delete`. Without these two
  hooks nothing is held. At most 4096 meshes held.
- Debug: `vistaFeedDebug` now also counts held, taken again and released after waiting, plus held now.

### Checked outside the game
Compile against stand-ins; all hook targets compared with the bytecode of the listed versions. Logic test with
stand-ins, 57 cases: generic guard (window, stages, empty and written buffers, unknown consumer, nesting, pass-through,
hooks missing, repair after a throw, overflow), tick cache (once per tick, change seen next tick, null values, other
threads), Loconautics generation, mesh grace (hold, reuse, 3 s expiry, pool delete, hooks missing), DH (one full update
per pass, plain fields, new pass, other source, hooks missing), cosmetic frame cache (per entity and slot, null
answers, new frame, repair), FancyMenu span (skip only inside the world, repair, hooks missing). Not tested in game.

### Acceptance (from the requirement of 2026-12-12)
Same scene and procedure as the requirement (spark 120 s, F3 screenshot), every new switch off and on. Point 1 expected
1.5 to 3 %; with `flushGuardDebug` the log shows per stage and caller how often a flush was skipped. Sight tests: Coasters
Engineered fins, Loconautics cables, screw links and late particles, entities behind water and glass; FancyMenu menus,
scissor and tooltips; fireflies and biome particles after a config change; cosmetic armor toggle; DH terrain with and
without shaders; Vista feed on and off for 30 minutes without black wedges or missing machines.

## 0.11.2 (2026-12-12): follow-up to 0.11 (client)
Based on the requirement "Greased Gears 0.11.2: Nacharbeit zu 0.11" (six client profiles of 60 s with 0.11.1) and on
`latest.log` of the live profile (read only): all 0.11.1 mixins applied without error, all switches on, "generic flush
guard is active" logged, no warning for DH (see 3).

### 1. Coasters Engineered (switch `coastersEngineeredFlushGuard`)
- Why the generic guard did not help: `LinearMotorFinRenderer.onRenderLevelStage` is a plain NeoForge listener with
  normal priority (registered in `CoastersEngineeredClientInit`), so it runs inside the window. It returns early for
  every stage but AFTER_BLOCK_ENTITIES and then always flushes. Near a linear motor it draws the fins every frame
  (`LinearMotorFinModel.draw`: `RenderType.cutout()`, light from `LevelRenderer.getLightColor`), so vertices are written
  and the generic guard keeps the flush, as designed. With `flushGuardDebug` the log shows "vertices written".
- Iris (bytecode `batchedentityrendering.mixin.MixinLevelRenderer.beginTranslucents`, at the profiler section
  "translucent"): `endBatchWithType(OPAQUE)`, `OPAQUE_DECAL`, `WATER_MASK`, then `endBatch()`. So content left in the
  buffer at AFTER_BLOCK_ENTITIES is drawn there, still before the translucent terrain.
- What 0.11.2 does: redirect of that `endBatch()`. With Iris' buffer source the flush is skipped also when fins were
  drawn: they are opaque cutout geometry with the depth test, the regular flush draws them in the opaque group. Without
  Iris the flush stays. Debug: one more line "Coasters Engineered" in `flushGuardDebug`.

### 2. FlushWatch own cost
`FlushWatch.begin` and `maySkip` read Iris' `getUsedSize`, which walks every segment of every buffer builder. Now the
builders handed out while a watch is open are noted with their vertex count (the same `getBuffer` hook as the generic
guard) and compared at the flush. The byte count is only used if those hooks are missing.

### 3. Distant Horizons
- Cause: DH 3.4.1 is one Forgix jar for Fabric and NeoForge. `META-INF/forgix/...neoforge.tiny` renames its platform
  classes on NeoForge with the suffix `_neoforge`, so the class that runs is `GlDhTerrainShaderProgram_neoforge`
  (and `GlDhMetaRenderer_neoforge`). 0.11.1 only named `GlDhTerrainShaderProgram`, the Fabric copy that NeoForge never
  loads; Mixin says nothing about a `@Pseudo` target that is never loaded. The API classes are not renamed. Both names
  are targeted now. Iris 1.8.14-beta.1: `IrisLodRenderProgram.bind` = glUseProgram plus blend overrides, unchanged.
- `dhRenderParamReuse` (7b) works as described in 0.11.1 once it reaches the right class.
- New `dhIrisProgramBindGuard` (7a, safe variant): per container DH binds its program and vertex array and writes its
  model offset, then Iris binds its own program in the event. The first container of a pass goes the normal way; if
  Iris bound its program in that event, the next containers hold back DH's bind and uniform (the vertex array of the
  first bind stays bound; between containers DH only binds vertex and index buffers and sets attribute pointers, no
  program) and skip Iris' bind when its program is still the bound one. If Iris does not bind in an event where DH's
  bind was held back, DH's bind and uniform are done right after the event, before the draw. Shadow and main pass are
  separate passes.
- `ApiEventInjector.fireAllEvents` itself (list per call, wrapper per listener) is not touched; that would mean
  replacing DH's event system.

### 4. Accessories and Curios
- Curios' provider (`Curios.lambda$registerCaps$1`): slot check with the Compat Layer's `checkIfValidForAccessories`
  (`AccessoriesCapability.get`), then `new CurioInventoryCapability` whose constructor hook calls
  `AccessoriesCapability.get` again. 0.11.1 only reused the object, and only inside a frame. 0.11.2 answers the whole
  provider from the cache (HEAD, cancellable; the result, also "no inventory", is stored at the return) and works in
  client ticks too (Curios looks up every living entity every tick). Cosmetic cache: same span widening.
- `AccessoriesCapability.get` itself is one interface call, one map lookup (`EntitySlotLoader.getSlotTypes`) and a
  field read. Other callers on the client that remain: `setLookupToggle` (twice per armor render), the Inventory
  `contains` hooks, the entity tick. A cache in front of it would cost about as much as the lookup, so none is added.

### 5. Wok and Fzzy Config
- `WokStation.isWok` runs for every drawn block entity. After 0.11.0 the remaining cost was mostly the cache's own
  checks (config switch, generation) on every call. Now they are checked once per span; inside a span the wok block is
  returned directly. A tag reload is seen at the next span (the block itself cannot change in a world).
- Fzzy: Subtle Effects calls `ValidatedCondition.get()` at about 30 places (tickers, particles, render hooks), 0.11.1
  covered two. 0.11.2 caches at the condition itself: `ModConfigs` (the only place that builds Subtle Effects'
  conditions, via `toCondition`) marks them, and a marked condition keeps its answer for the current span (frame or
  client tick, client thread). Conditions of other mods are never cached. The 0.11.1 redirects
  (`SubtleEffectsFireflyMixin`, `SubtleEffectsBiomeMixin`, `ConfigTickCache`) are removed.

### 6. Block entity light (switch `sableBeLightCache`)
- Sable redirects `LevelRenderer.getLightColor(level, pos)` in `BlockEntityRenderDispatcher.setupAndRender`
  (`sable$getLightColor`: find the sub-level, ask Minecraft, scale). A second redirect on the same call would collide,
  so the cache sits at the head of `LevelRenderer.getLightColor` and is only used while `setupAndRender` runs (own
  HEAD/RETURN hooks), on the render thread, inside a frame, for one level per frame. Open-addressing table of 8192
  entries with frame stamps. Sable's scaling is applied on top as before.
- Valid because the client light engine is updated at the start of the world part of the frame and dynamic light
  sources are fixed per frame. Covers all drawn block entities, not only those on sub-levels.
- The other items of point 6 (own time of `renderSingleBE`, EntityCulling hook, `BlockEntityType.isValid`) are left
  until a new measurement, as asked.

### Checked outside the game
Compile; targets compared with the bytecode (Coasters Engineered 1.1.1, DH 3.4.1 `_neoforge` class, Iris 1.8.14-beta.1,
Curios 9.6.1, Fzzy Config 0.7.7, Subtle Effects 1.15.3). Logic tests with stand-ins: 89 cases (50 from 0.11.1 adapted,
39 new: vertex counting watch, Coasters Engineered guard, DH bind sequences with Iris taking over, without Iris and
Iris dropping out mid pass, Fzzy marking and spans, Curios provider cache, light table, wok fast path). Not tested in
game.

### Acceptance
As in the requirement: same base, FPS limit off, at least 15 minutes after start, `--timeout 120`, F3 screenshot, new
switches off and on. Sight tests: linear motor fins (also behind water and glass), DH terrain with and without a shader
pack and in the shadow, armor with and without cosmetics, fireflies and particles after a config change, block
entities on moving sub-levels (light while moving through shadow).

## License note
Coasters Simulated is MIT licensed (per its `neoforge.mods.toml`). This mod contains none of its code, it only patches it at runtime.

## 0.5.0 (2026-11-14)
- Sodium Dynamic Lights 1.0.9: `getDynamicLightLevel(BlockPos)` took a read lock and walked a HashSet for every light
  lookup (5.8 % of the render thread near a machine hall, about 2.7 % of that only for the lock). Lookups now read an
  array snapshot that is rebuilt after `addLightSource`, `removeLightSource`, `clearLightSources`, `removeLightSources`.
  Result of a lookup is identical. Log line: `[Greased Gears] dynamic lights snapshot is active`.
- Create 6.0.10, optional and off by default: small parts are not drawn beyond a configurable distance (8 to 64 blocks,
  default 32): items on belts, depots, saws, in crafters and deployers, filter slots. Hooks: `BeltRenderer.renderItems`,
  `DepotRenderer.renderItemsOf`, `MechanicalCrafterRenderer.renderItems`, `SawRenderer.renderItems`,
  `DeployerRenderer.renderItem`, `FilteringRenderer.renderOnBlockEntity`. Contraptions and Sable sub-levels are never
  limited. Log line once it skips something: `[Greased Gears] Create small parts distance limit is active`.
- Config: `config/definitivtim_greased_gears-client.toml` and `config/definitivtim_greased_gears-common.toml`, every fix has a switch. In game:
  mod list, DefinitivTim's Greased Gears, Config. Changes apply without a restart. A dedicated server only has the common file.
- Catalyst was removed from the pack. Compared profiles show no measurable loss in the renderers it patched, so nothing
  of it was rebuilt.
- Not tested in game. Verified: compile, link check of all references, mixin annotations runtime visible.

## 0.6.0 (2026-11-22): Enhanced Celestials lunar event cache (server and client)
Built against: Enhanced Celestials 2 Core `2.0.3.4`.

Enhanced Celestials hooks every spawn check (`NaturalSpawner$SpawnState.canSpawnForCategory`,
`LocalMobCapCalculator.canSpawn`, `NaturalSpawner.getRandomPosWithin`, `mobsAt`, `getRoughBiome`) and asks
`LunarForecast.currentLunarEvent()` each time. That walks the whole lunar schedule (`activeLunarEventInstance`, all
years, all events, `isActive` per event) for every call, several thousand times per tick. Then
`LunarEvent.getSpawnMultiplierForMonsterCategory` looks the multiplier up through `Optional.map` and a boxed map.
In the server spark profile of 2026-11-22 12:23 this cost about 2.7 ms per tick, almost half of all mob spawning.

What 0.6.0 does:
- `LunarForecastMixin`: keeps the result of `activeLunarEventInstance(dayTime)` for the last day time asked.
  The answer only depends on the day time and the schedule. Every method that changes the schedule (`load`,
  `buildSchedule`, `setLunarEventTonight`, `recomputeForecast`, `insertLunarEvent`, `removeLunarEvent`,
  `removeLunarEvents`) drops the cached answer before and after it runs. The events in the schedule are records and
  never change. The result is therefore identical to the original.
- `LunarEventMixin`: remembers the spawn multiplier per mob category on each lunar event. Events are loaded from data
  and never change, a reload creates new event objects.
- Config: `definitivtim_greased_gears-common.toml`, `[tick] enhancedCelestialsCache = true`. Read live, no restart needed.

How to check:
- `latest.log` on first spawn check: `[Greased Gears] Enhanced Celestials lunar event cache is active`.
- spark: `LunarForecast.activeLunarEventInstance` and `getSpawnMultiplierForMonsterCategory` should drop to near zero.
- Lunar events: `/enhancedcelestials` forecast and setting an event for tonight must still work and switch at once.

Risks: not tested in game yet. If Enhanced Celestials changes these methods, the mixins stop applying silently
(`required: false`) and nothing breaks. Build note: only the changed classes were compiled for 0.6.0, all other
classes come unchanged from the 0.5.0 jar (the Create stubs for the render mixins are not in `stubs`).

## 0.6.1 (2026-11-22): bulk fermenter crash guard (server and client)
Built against: Create Diesel Generators `1.21.1-1.3.15` and `1.3.16` (the class is identical in both).

Server crash of 2026-11-22 15:18: "Ticking block entity", `NullPointerException` in
`BulkFermenterInventoryWrapper.getSlots` because `itemHandler` is null. An extracting andesite funnel on a Sable
sub-level asked a bulk fermenter for its items before the fermenter had linked its inventory
(`BulkFermenterBlockEntity` sets it in `refreshCapability` / when the controller is found). Every method of the
wrapper calls `itemHandler` without a null check.

`BulkFermenterInventoryWrapperMixin` makes the wrapper behave like an empty inventory with no slots while
`itemHandler` is null (`getSlots` 0, `getStackInSlot` and `extractItem` empty, `insertItem` returns the stack
unchanged, `getSlotLimit` 0, `isItemValid` false, `setStackInSlot` does nothing). As soon as the inventory is linked,
every call goes to it as before. No items can be lost: nothing is taken out and nothing is put in while unlinked.
- Log once when it triggers: `[Greased Gears] Bulk fermenter inventory asked before it was linked, treated as empty (would have crashed)`.
- This is a crash fix and belongs to farbound_fixes by topic. It is in definitivtim_greased_gears for now because only
  definitivtim_greased_gears runs on the server.

## License
MIT, see `LICENSE`. Free to use in modpacks and in other projects.
Mods this one patches at runtime keep their own licenses. This mod contains none of their code.

## AI notice
The code of DefinitivTim's Greased Gears was written by Claude (Anthropic), an AI. The idea, the requirements, the design decisions and
the testing come from DefinitivTim: he decided what the mod does and tested it in game in his modpack.
