# ReTerraForged Enhanced feature roadmap

**210 planned changes across 10 areas.** Each entry has a tracking ID, an implementation path and a check that
shows whether it works. The entries are proposals. Read the [plain-language list and visual roadmap](FEATURES.md) for
the player benefits, or use this page for engineering and version status. The [compatibility checklist](../COMPATIBILITY.md)
applies to each release candidate.

## What we inherited

From the Ashes already offers continents, archipelagos, river networks with a current, erosion, strata, structure
controls, a live preset map and loader-portable preset exports. Enhanced builds on those systems. The proposals
extend the current architecture, targeting known gaps and adding distinct new options.

| Upstream evidence | Where it informs the roadmap |
| --- | --- |
| [From the Ashes source and README](https://github.com/Vladeezyy/reterraforged) and [0.0.37 release](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.37-1.21.1) | Baseline controls, tile and preview lifecycle, both loader paths, generation rules and performance measurements |
| [#47 river current](https://github.com/Vladeezyy/reterraforged/issues/47) and [#46 spawn selection](https://github.com/Vladeezyy/reterraforged/issues/46) | HYD-01 and EXP-01 start with a reproducible problem before changing behavior |
| [#29 valley shapes](https://github.com/Vladeezyy/reterraforged/issues/29), [#38 islands](https://github.com/Vladeezyy/reterraforged/issues/38) and [#28 lowlands and snow](https://github.com/Vladeezyy/reterraforged/issues/28) | Existing controls are the reference for new landforms, river networks, new climate fields and wetland composition |
| [#37 plant placement](https://github.com/Vladeezyy/reterraforged/issues/37), [#40 chalk cliffs](https://github.com/Vladeezyy/reterraforged/issues/40), [#43 bedrock](https://github.com/Vladeezyy/reterraforged/issues/43) and [#44 biome modification crash](https://github.com/Vladeezyy/reterraforged/issues/44) | Preserve past fixes when adding palettes, vegetation, cave changes and optional integrations |
| [Inherited 0.0.30 test plan](../test-plan/TEST_PLAN.md) and [Enhanced development guide](../DEVELOPMENT.md) | Worldgen entry points, existing tests and which old findings need a fresh reproduction |
| [Mojang 26.4 release](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-4), [Fabric port notes](https://fabricmc.net/2026/12/08/264.html) and [26.4 migration primer](https://github.com/neoforged/.github/blob/main/primers/26.4/index.md) | 26.4 port requirements, native content and client rendering changes |

## Minecraft targets

| Minecraft Java | Branch | Java | Fabric and NeoForge evidence |
| --- | --- | --- | --- |
| 1.21.1, best-effort backports | `main` | 21 | [Enhanced build and world checks](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48566113872) |
| 1.21.11 | [`mc/1.21.11`](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/mc/1.21.11) | 21 | [Version branch CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48565277561) |
| 26.1.2 | [`mc/26.1.2`](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/mc/26.1.2) | 25 | [Version branch CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48383806650) |
| 26.2 | [`mc/26.2`](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/mc/26.2) | 25 | [Version branch CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48383813761) |
| 26.3 | [`mc/26.3`](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/mc/26.3) | 25 | [Version branch CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48383833727) |
| 26.4, released 8 December 2026 | [`port/26.4`](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/port/26.4) | 25 | Preview. All seven [two-loader CI jobs](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48575316174) passed, including new worlds, exchanged presets and terrain parity. |

Prioritize the latest 26.x release and 1.21.11. The 26.x matrix covers the latest patch of the 26.1 line and each
subsequent game drop listed here. The other 1.21.x lines are historical references. On a build run, open **Artifacts**
and download **jars**. Use the file ending in `-fabric-<minecraft>.jar` or `-neoforge-<minecraft>.jar` for the matching
loader and game. Use the Fabric API version required for that game.
The Enhanced 26.4 preview started from the 26.3 branch before From the Ashes published its first 26.4 release.
The Enhanced preview targets Fabric Loader 0.20.1 with Fabric API 0.169.3 and NeoForge 26.4.0.2-beta.
[From the Ashes 0.0.37 for 26.4](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.37-26.4) is a
separate release for Java 25, Fabric Loader 0.20.1 with Fabric API 0.169.3, and NeoForge 26.4.0.16-beta.
The existing 26.1.2, 26.2 and 26.3 branches each keep their own Minecraft and loader dependencies.

## Feature plans

| IDs | Plans | Focus |
| --- | --- | --- |
| TER-01 to TER-21 | [Terrain](01-terrain.md) | Continents, cliffs, mountains, dunes, coasts and islands |
| HYD-01 to HYD-21 | [Water](02-water.md) | Currents, waterfalls, wetlands, lakes, rivers and ocean terrain |
| BIO-01 to BIO-21 | [Climate and biomes](03-climate.md) | Climate fields, biome borders, ecology and modded distributions |
| SUR-01 to SUR-21 | [Surface and vegetation](04-surface.md) | Geology, trees, snow, vegetation, palettes and surface diagnostics |
| CAV-01 to CAV-21 | [Caves and aquifers](05-caves.md) | Cave forms, fluids, bedrock, deep features and test slices |
| EXP-01 to EXP-21 | [Exploration](06-exploration.md) | Spawn, placement, villages, landmarks, maps and travel |
| UI-01 to UI-21 | [Presets and datapacks](07-presets.md) | Editor UX, accessibility, migration, imports and exports |
| MAP-01 to MAP-21 | [Maps and previews](08-previews.md) | Cartography, overlays, image exports and navigation |
| PER-01 to PER-21 | [Performance and reliability](09-performance.md) | Caches, generation scheduling, diagnostics and benchmarks |
| COM-01 to COM-21 | [Compatibility and releases](10-compatibility.md) | Ports, loader parity, interoperability, CI and distribution |

## Implementation order

| Wave | Objective | Suggested first work |
| --- | --- | --- |
| 1 | Establish repeatable builds, fix reproducible bugs and add low-risk quality-of-life changes. | COM-01, COM-03, COM-04 and COM-18 for the baseline. Reproduce HYD-01 and EXP-01. Ship UI-01, UI-02, MAP-01 and MAP-04 once their individual checks pass. |
| 2 | Ship configurable worldgen refinements with existing components and visible evidence. | Build TER-02, HYD-08, BIO-04 and SUR-01 on shared masks. Follow with CAV-01 and EXP-03. Add UI-03 and MAP-09 to make comparisons usable. |
| 3 | Introduce opt-in systems that change world shape or require broader integration. | Prototype TER-01 and HYD-02 first. Stage HYD-05, BIO-02 and CAV-05 after their masks or geometry exist. Keep costly previews and route systems measurable with PER-13. |

**Dependencies that matter.** HYD-02 supplies flow order to HYD-05, HYD-16 and MAP-05. HYD-08 supplies river distance
to BIO-06 and SUR-14. TER-06 comes before CAV-05, and BIO-11 comes before cosmetic seasonal effects in HYD-15 and
SUR-07. MAP-09 benefits from UI-03, and COM-18 provides a shared safety check for generator or codec changes. COM-01
and COM-19 gate the 26.4-only content in CAV-11.

## How to implement and accept a proposal

- **Scope the first patch.** Put one feature or a small dependency in a PR. Link its ID and record whether the
  change is client-only, an engine change intended to preserve output, or a versioned worldgen change.
- **Version new generation.** Use a serialized opt-in, new preset or explicit generation version. Old datapacks must
  still decode with their original effective settings. Designer-facing controls should share codec bounds and defaults.
- **Use a sample set.** Start with Default plus the most affected preset. Include valleys, island coasts and steep
  slopes with fixed seeds and coordinates. Add inland, cold or dry fixtures as needed. Compare map images and in-world
  samples where a proposal changes visuals.
- **Verify every affected branch.** Start shared work on a current 26.x line or 1.21.11, then port to the other
  maintained targets using their native APIs. Backport to 1.21.1 when feasible. Run both loaders and the relevant
  [mod compatibility checks](../COMPATIBILITY.md) before advertising support for a feature.
- **Record evidence.** Attach checks for codec and preset changes, server startup and loader parity for runtime
  changes, and client screenshots or UI smoke tests for visual changes. Attach before/after fingerprints when changing
  engine internals and record a reason for expected differences on an opt-in preset.
