# ReTerraForged Enhanced development guide

## Starting point

The original Enhanced baseline is Minecraft **1.21.1**, Java **21**, and both **NeoForge and Fabric**. At fork setup on 9 December 2026,
Enhanced and From the Ashes had the same `main` commit, [`f634ebc`](https://github.com/Vladeezyy/reterraforged/commit/f634ebc31c9eb4f24d21cccd61c73860cca333df),
and the same 58 branch names and tips. The latest 1.21.1 release at that point was
[`v0.0.37-1.21.1`](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.37-1.21.1) at `61eb6354`. The three
commits between the release and the fork point update the README. The fork had inherited Git tags and had yet to
publish a GitHub Release of its own.

| Project | What it contributed |
| --- | --- |
| [TerraForged](https://github.com/TerraForged/TerraForged) by dags and contributors | The procedural terrain foundation. The stable [0.2.13 tag](https://github.com/TerraForged/TerraForged/tree/0.2.13) targets Minecraft 1.16.5 on Forge. The default `0.3.x` branch is an early Minecraft 1.18 line. |
| [ReTerraForged](https://github.com/racoonman2/ReTerraForged) by racoonman2 and contributors | Continued TerraForged for Minecraft 1.19 and later. Its default branch is `1.20.2`, while its [`1.20.1` branch](https://github.com/racoonman2/ReTerraForged/tree/1.20.1) identifies itself as 0.0.6 and is the generation reference From the Ashes names. |
| [ReTerraForged: From the Ashes](https://github.com/Vladeezyy/reterraforged) by Vladeezyy and contributors | Started from an [import of a 1.21.1 port](https://github.com/Vladeezyy/reterraforged/commit/6b95e7202046dd53207cf79af814614a27d2ab88). It [restored 0.0.6-style Default terrain](https://github.com/Vladeezyy/reterraforged/commit/2ade85a9), fixed port and loader regressions, and developed islands, rivers, presets, mod compatibility and generation checks across several Minecraft lines. |
| [ReTerraForged Enhanced](https://github.com/InduwaraLasindu/reterraforged-enhanced) by InduwaraLasindu | A direct GitHub fork of From the Ashes. Its starting point includes 0.0.37, newer presets, versioned generation fixes and coverage for both loaders. |

The shared Git history connects Enhanced to From the Ashes. The From the Ashes `main` history starts with the source
import, so a Git diff against racoonman2's 1.20.1 branch is a source comparison without a merge base.

Enhanced maintains the `mc/1.21.11`, `mc/26.1.2`, `mc/26.2` and `mc/26.3` branches with version-specific loader
dependencies and pinned compatibility checks. The 26.4 port is tracked in `port/26.4`. The [roadmap](roadmap/README.md)
lists the verification state, CI runs and 210 scoped proposals. Prioritize 26.x and 1.21.11 and use a 1.21.1 backport
when practical. See [maintaining the fork](MAINTAINING.md) for the current version and upstream workflow.

License files for this fork are [LGPL-3.0-only](../LICENSE), [the accompanying GPL-3.0 text](../licenses/COPYING),
[the ReTerraForged MIT notice](../licenses/LICENSE-MIT) and [the TerraForged MIT notice](../licenses/LICENSE-TERRAFORGED-MIT).
The common build bundles them into both loader JARs. See [credits and provenance](CREDITS.md) for their source history.

## Working on the fork

Choose a Minecraft target in the [version matrix](roadmap/README.md#minecraft-targets). For current work, start a
feature branch from the selected 26.x branch or `origin/mc/1.21.11`, then use the Java version listed there.
The example below reproduces the 1.21.1 baseline from `main`.

```bash
git clone https://github.com/InduwaraLasindu/reterraforged-enhanced.git
cd reterraforged-enhanced
git remote add upstream https://github.com/Vladeezyy/reterraforged.git
git fetch upstream --tags
git log --left-right --oneline origin/main...upstream/main
git switch -c enhanced/my-change origin/main
java -version
./gradlew build
```

On Windows, use `gradlew.bat build` from PowerShell and run the shell test tools from Git Bash. Gradle uses the checked-in
8.8 wrapper and downloads the Minecraft, mapping, loader and tooling dependencies. The finished JARs are under
`fabric/build/libs/` and `neoforge/build/libs/`. Use the JAR ending in `-fabric-1.21.1.jar` or
`-neoforge-1.21.1.jar` for the corresponding loader.

| Component | `main` baseline |
| --- | --- |
| NeoForge | 21.1.201 at build and test time |
| Fabric | Loader 0.16.3 and Fabric API 0.102.0+1.21.1 for the build and minimum-version CI test |
| Fabric test server | Loader 0.19.5 and Fabric API 0.116.17+1.21.1 for the default server checks |
| Toolchain | Java 21, Architectury Loom, Mojang mappings and JUnit 5 |

Review upstream changes before bringing them in. For a single fix, identify its `main` commit, apply it to an Enhanced
feature branch and run the relevant checks there. Record the upstream SHA in the PR so later ports can trace it.

## How world generation flows

| Stage | Where to start |
| --- | --- |
| Select and save a preset | The client under [`client/gui/screen`](../common/src/main/java/raccoonman/reterraforged/client/gui/screen) applies a preset when creating a world. [`PresetExport`](../common/src/main/java/raccoonman/reterraforged/data/worldgen/PresetExport.java) supports the datapack export used on dedicated servers. Both loader formats are written into the preset datapack. |
| Decode and register settings | [`Preset`](../common/src/main/java/raccoonman/reterraforged/data/worldgen/preset/settings/Preset.java) decodes, migrates and clamps settings. It builds registry patches consumed by [`PresetNoiseGeneratorSettings`](../common/src/main/java/raccoonman/reterraforged/data/worldgen/preset/PresetNoiseGeneratorSettings.java) and `PresetNoiseRouterData` for Minecraft's overworld density, caves and surface rules. |
| Turn a seed into terrain | [`MixinRandomState`](../common/src/main/java/raccoonman/reterraforged/mixin/MixinRandomState.java) attaches [`GeneratorContext`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/GeneratorContext.java). [`Heightmap`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/cell/heightmap/Heightmap.java) combines continent, region, terrain, river and climate sampling for each column. |
| Generate and read tiles | [`TileGenerator`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/densityfunction/tile/generation/TileGenerator.java), [`WorldFilters`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/WorldFilters.java) and [`TileCache`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/densityfunction/tile/TileCache.java) generate, filter and cache groups of columns. [`WorldLookup`](../common/src/main/java/raccoonman/reterraforged/world/worldgen/cell/heightmap/WorldLookup.java) supplies column data to game queries. The client preview can sample without the cache. |
| Finish the world | The shared [`world/worldgen`](../common/src/main/java/raccoonman/reterraforged/world/worldgen) packages cover biomes, erosion, surface rules, tree templates and structure rules. [`fabric/`](../fabric) and [`neoforge/`](../neoforge) supply loader entry points, mixins and biome modifier implementations. |

### World and preset compatibility

- The `reterraforged` mod ID, registry and datapack namespace tie saved worlds and mod integrations to the generator.
  Enhanced uses those identifiers, so install one version of the mod per instance. Test replacement on a copy of a world
  before relying on it.
- The world preset's `generationFixes` flag enables fixes for islands and related terrain. With the flag on,
  `generationVersion` also gates later changes. The baseline's current version is **1** and includes seed folding,
  strata, erosion, deep structure checks and far columns. An older saved preset may decode with the flag off and
  version zero. Use an explicit opt-in or a generation version for intentional terrain, biome or feature placement changes.
- `settingsVersion` is the serialized preset format version, currently **2**. Handle migrations in
  [`PresetMigration`](../common/src/main/java/raccoonman/reterraforged/data/worldgen/preset/settings/PresetMigration.java).
  Check both a new preset and an older saved datapack when changing a codec default.
- [`WorldTileSize`](../common/src/main/java/raccoonman/reterraforged/config/WorldTileSize.java) saves the tile size
  with the world to avoid seams from later performance configuration changes.

## Checking a change

[Automated playtests](PLAYTEST.md) run Minecraft’s client and dedicated server and save screenshots with the logs.

| Goal | Command |
| --- | --- |
| Build both loaders and run unit tests | `./gradlew build` |
| Run the shared unit tests | `./gradlew :common:test` |
| Boot both dedicated servers, check structures and compare loaders | `bash tools/servertest.sh neoforge fabric` |
| Open a world from the pinned 0.0.37 release and check terrain continuity | `LEGACY=0.0.37 SKIP_SELFTEST=1 SKIP_STRUCTURES=1 bash tools/servertest.sh neoforge fabric` |
| Capture biome and block fingerprints on both loaders | `FINGERPRINT=1 SKIP_SELFTEST=1 SKIP_STRUCTURES=1 bash tools/servertest.sh neoforge fabric` |
| Drive the NeoForge preset UI | `bash tools/clienttest.sh neoforge gui` |
| Check preset settings at different values | `bash tools/stresstest.sh neoforge effects` |

The [Build workflow](../.github/workflows/build.yml) also checks minimum Fabric versions, cross-loader preset exports,
loader parity and fingerprints. Both legacy and fingerprint jobs use the same pinned upstream release. The fingerprint
job runs the release and the proposed build with the baseline preset on the same runner. Base and surface samples must
match. The existing comparator allows up to 10% of full chunk samples to differ due to decoration across chunk borders.
Keep this baseline available as a check for upgrades from From the Ashes when planning an Enhanced release baseline.

For a bug report, capture the mod and loader versions, preset, seed if shareable, relevant coordinates and
`logs/latest.log`. `/reterraforged info` gives generation details. For a worldgen change, compare Default with the
affected preset using the same seeds and coordinates, and attach a fingerprint, height comparison or screenshots.
The [inherited test plan](test-plan/TEST_PLAN.md) records the 0.0.30 investigation and is a starting place for
additional cases.

## Initial development priorities

1. Establish fully verified 26.x and 1.21.11 reference runs on both loaders. Keep artifacts and logs for the full build,
   loader parity, cross-loader export, legacy upgrade and fingerprint checks. Run the
   [third-party compatibility checklist](COMPATIBILITY.md) against those references.
2. Reproduce a focused compatibility bug. [From the Ashes #46](https://github.com/Vladeezyy/reterraforged/issues/46)
   reports that its spawn selection takes precedence over Biome Spawn Point on 1.21.1 NeoForge with 0.0.34. Recheck
   on 0.0.37 with fixed seeds, first with ReTerraForged alone, then with the spawn mod. This is a candidate for
   investigation, with current behavior still to be reproduced.
3. Pick one visible terrain change with a clear success criterion. For example, tune river valleys on a new preset
   and compare river crossings, slopes, and dry valley floors with Default on fixed seeds. The test server's
   `rtf valleys <name> <x> <z> <seed> <spec>` command measures valley shapes for that comparison.
   Keep the old preset available for comparisons.
4. Profile before optimizing tile generation. The baseline already introduced a 128-tile cache limit, and upstream
   [reported 2–5% faster pregeneration](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.37-1.21.1)
   from eliminating repeated sloped-cheese density work on 1.21.1. Use `tools/benchrepeat.sh` for end-to-end runs
   and `TILEBENCH=<tiles>` for tile generation. Compare throughput and heap on the same setup and verify terrain
   fingerprints before and after.
