# Version change records

Create one entry per release or meaningful change batch. Update its evidence as checks finish. Give each player-facing
change a roadmap ID and mention the old and new methods in plain language.

## Current development

### 26.4 terrain continuity and SeedGen testing

**Short SeedGen runs on 1.21.11, 26.2 and 26.3** — The [earlier run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48712965636)
could miss DH completions below the first 250-section log entry. The test now samples the add-on's success
counter and distinguishes populated Voxy tiles from attempts. Idle Architectury workers can retire during
26.2 and 26.3 development tests so they need not keep the JVM open after capture. The reporting tests cover
empty output, mixed dimensions, software rendering and duplicate batches. The four live clients still need
verification. These changes affect the test harness only and leave player saves and shipped mods unchanged.

**SeedGen compatibility on the game branches** — [1.21.11](https://github.com/InduwaraLasindu/reterraforged-enhanced/commit/f35cad3c4760aa83717ffe5d263fd96bd8a69cfc)
recovers a missing DH biome ID only when the destination registry contains its key.
[26.3](https://github.com/InduwaraLasindu/reterraforged-enhanced/compare/ad44d58...e70a15e)
passes the top-level feature to Minecraft's biome check when SeedGen paints filtered features, including
sand, gravel and clay. Both fixes are client-only and require both mods. They leave real chunks and
saves unchanged. [26.2](https://github.com/InduwaraLasindu/reterraforged-enhanced/commit/03e8c4ff1dd5d09e6d8efce8450584ef25241265)
and 1.21.11 now use the 26.3 foreground check instead of relying on a fixed delay alone. Check the
client logs for missing chunks, omitted features and invalid biome IDs. Use the [GPU check](../PLAYTEST.md#review-a-change)
for hardware verification. The standard runs cover both loaders on
[1.21.11](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48727531889),
[26.2](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48727539550) and
[26.3](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48728140315).

**Terrain on 26.4 · COM-01** — The old code wrote sampled columns in 26.3 order. Minecraft 26.4 stores the
horizontal axes in the opposite order, which broke slopes and river channels at chunk borders. The
[correction](https://github.com/InduwaraLasindu/reterraforged-enhanced/pull/4) uses the game's own volume
index. Compare the [before](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48627818970/attempts/2)
and [after](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48636833301) mountain and
river captures on seed `20261013`, Default. Fabric and NeoForge each passed 51 server checks with zero mismatches
across 291 terrain columns. All 1,413 sampled rows matched between loaders. Each client completed 43 captures,
including the preset editor, before a development shutdown watchdog fired. The [merged build](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48708052707)
passed both loaders, minimum Fabric, parity and preset exchange. Existing preview chunks keep their blocks.
Use a fresh world to see the whole correction. Back up older saves before exploring new terrain.

**Rock layers on 26.3** — A [NeoForge client](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48707983408/job/149723913440)
crashed when a second chunk tried to initialize rock layers on the same thread. The
[cache change](https://github.com/InduwaraLasindu/reterraforged-enhanced/commit/4d3a02f6069f0d64a041af1addf8bbece0e24b9e)
creates missing layers outside the map and shares the first completed result. The old method reproduced the
exception in isolation. The new method passed the nested request and 800 concurrent requests in a standalone
Java check. No random inputs, saved blocks or preset formats changed. The [26.3 build](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48709610339)
passed both loaders, existing worlds, fingerprints, parity and preset exchange. The [NeoForge client](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48710033062/job/149730761304)
completed the nested test and opened the world. The distant render still needs independent verification.

**LOD testing on 1.21.11 and 26.1.2 through 26.3** — Earlier tests could show ordinary chunks even when
SeedGen failed. The [separate profiles](../PLAYTEST.md#compare-seedgen-with-real-terrain) verify the installed
files and require positive generation counts. The far view now precedes the close view at a river away from
previous camera positions. These test-only settings leave player worlds unchanged. Software graphics and
shutdown issues appear separately in the reports. See the [compatibility record](../COMPATIBILITY.md).

### Earlier development

| Game line | Before | Current method | Advantage and evidence |
| --- | --- | --- | --- |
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
