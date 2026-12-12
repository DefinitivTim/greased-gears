<img src="logo.png" width="256" alt="DefinitivTim's Greased Gears logo">

# DefinitivTim's Greased Gears

Small, exact performance fixes for single hot spots that showed up in spark profiles of a large Create modpack.
Every fix keeps the result identical unless it says otherwise, only applies when the mod it patches is installed,
and can be switched off in the config.

- Minecraft 1.21.1, NeoForge 21.1
- Install on the client and on the server. No content, no network packets
- Mod ID `definitivtim_greased_gears`, current version 0.11.2
- License: MIT. Made with AI assistance, see [AI notice](#ai-notice)

## Fixes

Every row has its own switch. None of the patched mods is required; a fix only runs when its mod is installed.

### Create and contraptions

| Fix | Patched mod | Side |
|---|---|---|
| Plot scan skips chunk sections that cannot contain the searched block | Create: Coasters Simulated 0.1.5 | both |
| Whether a block is contraption controlled is remembered per block state for the speed check of every kinetic block | Loconautics 0.1.4BETA | both |
| Bulk fermenter asked for its inventory before it was linked no longer crashes | Create Diesel Generators 1.3.15 / 1.3.16 | both |
| **Optional, off by default:** items on belts, depots, saws, in crafters and deployers and filter slots are not drawn beyond a set distance. This one changes the picture | Create 6.0.10 | client |

### Render buffer flushes (mostly with Iris)

Many mods empty the shared render buffer after drawing their part. With Iris every such flush draws everything
buffered so far as a pass of its own. These fixes skip flushes that would draw nothing new, or leave them to Iris'
regular flush.

| Fix | Patched mod | Side |
|---|---|---|
| Any other mod's flush after entities or block entities is skipped when it wrote nothing since the stage began (checked by vertex counts); later stages are left alone | Iris, for example Loconautics 0.1.4 | client |
| No flush after the tube cargo pass in frames where no cargo item was drawn | Create: Overpressure 0.1.7.4 | client |
| No flush after the coaster pass in frames where it drew nothing (checked by vertex counts) | Create: Simulated Coasters 0.1.6 | client |
| No flush after the far player pass in frames without far players | SeeU 0.9.6 | client |
| With Iris, the flush after the linear motor fins is left to Iris' regular flush before the translucent terrain (the fins are opaque) | Create: Coasters Engineered 1.1.1 | client |

### Vista live feeds

| Fix | Patched mod | Side |
|---|---|---|
| While Vista renders a feed or mirror, Flywheel keeps the render origin of the main view: no black wedges on Sable sub-levels, no recreation of all visuals per feed frame | Vista 6.0.4 with Flywheel 1.0.6 / Colorwheel 1.3.3 and Sable 2.0.6 | client |
| While feeds run, Colorwheel meshes of visuals that leave the view are kept for 3 seconds instead of being uploaded again on return | Colorwheel 1.3.3 with Vista 6.0.4 | client |
| The hot air framebuffer is kept between feed frames instead of being built and freed again and again | Create Aeronautics 1.3.3 with Vista and a shader pack | client |

### Light

| Fix | Patched mod | Side |
|---|---|---|
| Light sources are read from a snapshot instead of taking a lock for every light lookup | Sodium Dynamic Lights 1.0.9 | client |
| Light sources are sorted by chunk section once per frame, a light lookup only looks at sources nearby, the light of a block is remembered for the rest of the frame. Test mode compares against the original | Sodium Dynamic Lights 1.0.9 | client |
| Sodium's chunk builder threads use the same index, so rebuilding a chunk is fast with many light sources | Sodium Dynamic Lights 1.0.9, Sodium 0.8.13 | client |
| The light of a drawn block entity is looked up once per frame instead of in every render pass (shadow pass, main pass, feeds) | Minecraft, also on Sable 2.0.6 sub-levels | client |

### Distant Horizons

| Fix | Patched mod | Side |
|---|---|---|
| The frame matrices of the per-buffer API event are filled once per terrain pass, not once per LOD buffer | Distant Horizons 3.4.1 | client |
| With an Iris shader pack the program is no longer switched to Distant Horizons' and back for every buffer container. No DH setting is changed | Distant Horizons 3.4.1, Iris 1.8.14 | client |

### Other mods

| Fix | Patched mod | Side |
|---|---|---|
| Thread check without building a stream for every call | Async | both |
| Lunar event and spawn multiplier are cached instead of being looked up for every spawn check | Enhanced Celestials 2 | both |
| Connected textures are skipped while block breaking overlays are drawn | Continuity, Flerovium | client |
| Particles of one broken block share one sprite lookup per tick | Minecraft | client |
| The render data of a backpack is read once per change instead of twice per frame | Sophisticated Backpacks 3.26.23 | client |
| The idle station scan remembers per block state which station it found instead of checking all station types every tick | Diegesis 1.0.0-beta.25 | client |
| The wok check resolves the wok block once instead of a registry lookup for every drawn block entity | Hands On: Let's Do 1.3.4 | client |
| Pose changes are no longer copied into FancyMenu's active render values while the world is drawn (only its menus read them, and they are reset before) | FancyMenu 3.11.2 | client |
| Conditional config values are read once per client tick or frame at all their uses (spawners, particles, entity effects) | Subtle Effects 1.15.3 (Fzzy Config 0.7.7) | client |
| The Curios inventory lookup of an entity (slot check, Accessories check, inventory object) is answered once per frame or client tick | Curios 9.6.1 with Accessories Compat Layer 0.1.13 | client |
| The cosmetic armor replacement is looked up once per entity, slot and frame | Accessories 1.1.0-beta.54 | client |

## Config

`config/definitivtim_greased_gears-client.toml` and `config/definitivtim_greased_gears-common.toml`, or in game:
mod list, DefinitivTim's Greased Gears, Config. Every fix has its own switch, changes apply without a restart.
A dedicated server only has the common file.

## Status

The fixes target internals of the listed versions. After an update of a patched mod a fix can stop applying. It
then does nothing and breaks nothing, and a warning in `latest.log` names the part that was skipped. Measured effects and the reasoning behind every fix are in
`docs/DEVELOPMENT_NOTES.md`.

## Building

There is no Gradle project yet. The released jar is compiled with plain `javac --release 21` against the small
stand-in classes in `stubs/`, then only the classes of this mod are packed together with the files from `res/`.
`docs/DEVELOPMENT_NOTES.md` has the details and the history of every change.

## License

MIT, see [LICENSE](LICENSE). Free to use in modpacks and in other projects.
The mods this one patches at runtime keep their own licenses. This mod contains none of their code.

## AI notice

The code of DefinitivTim's Greased Gears was written by Claude (Anthropic), an AI. The idea, the requirements, the design decisions and
the testing come from DefinitivTim: he decided what the mod does and tested it in game in his modpack. Bug reports
and pull requests are welcome.
