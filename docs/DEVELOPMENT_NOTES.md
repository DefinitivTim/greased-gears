> Renamed on 2026-11-22: formerly `farbound_perf` (0.6.1). New mod ID `definitivtim_greased_gears`, new package, own icon, version 0.7.0. Behaviour is unchanged: the jar was produced by renaming the compiled 0.6.1 jar, not by a new compile.
> Config files are now named after the new mod ID. Remove the old jar when installing this one.

# DefinitivTim's Greased Gears

Small, exact tick and render optimisations for modded Minecraft. Mod id: `definitivtim_greased_gears`. Version 0.6.0, see the sections at the end for 0.5.0 and 0.6.0. Earlier status: 0.4.0 (test build; Coasters scan filter, Async thread check and crack overlay guard were confirmed in client spark profiles of 2026-11-14, the particle sprite memo of 0.4.0 is not yet tested in game).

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
- Server: put `definitivtim_greased_gears-0.5.0.jar` into `mods`. This is where the tick time is.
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
Sources in `src`, resources in `res`, compile stubs in `stubs` (also in `_build_src.zip`).
`javac --release 21` against the stubs, then `jar cfm` with `res/neoforge.mods.toml` in `META-INF` and the mixin config in the jar root.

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
