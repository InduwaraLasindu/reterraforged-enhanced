# Version change records

Create one entry per release or meaningful change batch. Update its evidence as checks finish. Give each player-facing
change a roadmap ID and mention the old and new methods in plain language.

## Current development

| Game line | Before | Current method | Advantage and evidence |
| --- | --- | --- | --- |
| 26.4 | The inherited 26.3 generator used its own surface step and the older biome resolver, preview texture and NeoForge preset-editor APIs. | The experimental port uses the 26.4 terrain builder, explicit vertical anchors and upscaling, the new noise biome resolver and preview textures, and a shared preset-editor hook. | Both loader JARs compiled and the shared unit tests passed. Runtime failures are tracked on the port branch before promotion. [26.4 branch](https://github.com/InduwaraLasindu/reterraforged-enhanced/tree/port/26.4) |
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
