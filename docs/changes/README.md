# Version change records

Create one entry per release or meaningful change batch. Update its evidence as checks finish. Give each player-facing
change a roadmap ID and mention the old and new methods in plain language.

## Current development

| Game line | Before | Current method | Advantage and evidence |
| --- | --- | --- | --- |
| 1.21.1, 1.21.11, 26.3 and 26.4 | Worlds used the original preset tree pools and biome pack trees. | [Enhanced Tree Library](enhanced-tree-library.md) adds an opt-in replacement at eligible tree placements. | More tree shapes with the active biome's placement rules. Existing presets default to off. |
| 26.4, [COM-01](../roadmap/10-compatibility.md#com-01-minecraft-264-port-completion) | The 26.3 generator used a separate surface step and older biome resolver, preview texture and NeoForge editor APIs. | Use the 26.4 terrain builder, explicit vertical anchors and upscaling, the new noise biome resolver and preview textures, and a shared preset-editor hook. | Retains the terrain pipeline and the editor entry point on the new Minecraft line. Fabric, minimum Fabric and NeoForge each passed 50 dedicated-server checks. Both loaders generated identical sampled worlds and each opened the other’s Default preset export. Client preview verification and 26.3-to-26.4 save migration remain open. [26.4 CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48575316174) |
| 26.4 upstream release and save compatibility, [COM-01](../roadmap/10-compatibility.md#com-01-minecraft-264-port-completion) | Enhanced’s version notes predated the first upstream 26.4 release. | Record upstream 0.0.37 separately from the Enhanced preview and link the 26.3 save warning from the README. | From the Ashes reports that 26.3 saves using `minecraft:interpolated` fail to load in 26.4. Enhanced migration remains unverified. [Upstream change](https://github.com/Vladeezyy/reterraforged/commit/a5c8d6b155f05b79f6de1c708c1cee3ac7ea6d14) |
| 26.4 aquifers and test commands | Aquifer fluid overrides depended on the old noise-chunk constructor. Server commands used argument types that 26.4 could not serialize. | Supply fluids where the generator creates each noise chunk and use Minecraft's registered argument types. | Vanilla and Enhanced test worlds can start and export presets. The Enhanced world keeps its configurable lava level. |
| 26.4 rock strata | Strata read the chunk heightmap during the older surface pass. In 26.4 the heightmap is still empty when materials are assigned. | Give each material rule context the current column height from the terrain builder. | Depth bands use the height of the column being built. The same Fabric fixture went from 1.2 to 18.4 average bands over 256 columns, with and without Distant Horizons. Both setups passed all 50 self-checks. |
| 26.3, 26.2 and 26.1.2 | The fork inherited the upstream game lines. Upgrade checks looked for releases in the current repository. | Each branch builds Enhanced for both loaders and checks against a pinned, same-game From the Ashes release. | Reproducible tests for the two loaders, legacy worlds and preset interchange. [Version evidence](../roadmap/README.md#minecraft-targets) |
| 1.21.11 | The cold build timed out during NeoForge remapping. | Give the build runner more time to fetch, compile and remap dependencies. | Both loader builds and the full dedicated-server suite passed. [CI run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48565277561) |
| 1.21.1 | The fork matched From the Ashes 0.0.37-era source. | Build Enhanced under the inherited mod ID and compare old worlds directly against 0.0.37. | Both loaders passed, including fingerprint and datapack interchange. [CI run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48566113872) |

The game-line checks above cover the mod and its loaders. Use the [compatibility checklist](../COMPATIBILITY.md) to
identify third-party combinations that have their own evidence.

## Record for the next change

- **Version and roadmap ID** Include all Minecraft and loader targets.
- **Before** Describe the old method and how to reproduce the behavior.
- **After** Describe the new method and where it lives in source.
- **Advantage** Describe what players or pack authors gain. Cite timings or screenshots when they apply.
- **Existing saves and presets** Record expected output changes, opt-in behavior and actual legacy test results.
- **Verification** Link builds, test mods, exact versions, command output or screenshots.
- **Limits and credits** Record pending combinations, upstream commit links, dependencies and acknowledgements.
