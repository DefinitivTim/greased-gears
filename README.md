<img src="logo.png" width="256" alt="DefinitivTim's Greased Gears logo">

# DefinitivTim's Greased Gears

Small, exact performance fixes for single hot spots that showed up in spark profiles of a large Create modpack.
Every fix keeps the result identical unless it says otherwise, only applies when the mod it patches is installed,
and can be switched off in the config.

- Minecraft 1.21.1, NeoForge 21.1
- Install on the client and on the server. No content, no network packets
- Mod ID `definitivtim_greased_gears`, current version 0.7.0
- License: MIT. Made with AI assistance, see [AI notice](#ai-notice)

## Fixes

| Fix | Patched mod | Side |
|---|---|---|
| Plot scan skips chunk sections that cannot contain the searched block | Create: Coasters Simulated 0.1.5 | both |
| Thread check without building a stream for every call | Async | both |
| Lunar event and spawn multiplier are cached instead of being looked up for every spawn check | Enhanced Celestials 2 | both |
| Bulk fermenter asked for its inventory before it was linked no longer crashes | Create Diesel Generators 1.3.15 / 1.3.16 | both |
| Connected textures are skipped while block breaking overlays are drawn | Continuity, Flerovium | client |
| Particles of one broken block share one sprite lookup per tick | Minecraft | client |
| Light sources are read from a snapshot instead of taking a lock for every light lookup | Sodium Dynamic Lights 1.0.9 | client |
| Optional, off by default: items on belts, depots, saws, in crafters and deployers and filter slots are not drawn beyond a set distance | Create 6.0.10 | client |

## Config

`config/definitivtim_greased_gears-client.toml` and `config/definitivtim_greased_gears-common.toml`, or in game:
mod list, DefinitivTim's Greased Gears, Config. Every fix has its own switch, changes apply without a restart.
A dedicated server only has the common file.

## Status

The fixes target internals of the listed versions. After an update of a patched mod a fix can stop applying. It
then does nothing and breaks nothing. Measured effects and the reasoning behind every fix are in
`docs/DEVELOPMENT_NOTES.md`.

## Building

There is no Gradle project yet. The released jar is compiled with plain `javac --release 21` against the small
stand-in classes in `stubs/` plus the jars of the patched mods, then packed with the files from `res/`.
`docs/DEVELOPMENT_NOTES.md` has the details and the history of every change.

## License

MIT, see [LICENSE](LICENSE). Free to use in modpacks and in other projects.
The mods this one patches at runtime keep their own licenses. This mod contains none of their code.

## AI notice

The code of DefinitivTim's Greased Gears was written by Claude (Anthropic), an AI. The idea, the requirements, the design decisions and
the testing come from DefinitivTim: he decided what the mod does and tested it in game in his modpack. Bug reports
and pull requests are welcome.
