# ReTerraForged Enhanced

ReTerraForged Enhanced is a Minecraft world-generation mod for Fabric and NeoForge. It builds on
[ReTerraForged: From the Ashes](https://github.com/Vladeezyy/reterraforged) and aims for more realistic landscapes,
more ways to customize them, better performance and strong compatibility with popular mods.

**Developed with ChatGPT 6.2 Sol.** ChatGPT 6.2 Sol generated parts of the
Enhanced fork's code, planning and documentation. The original work comes from **dags and the TerraForged team**,
**racoonman2 and the ReTerraForged contributors**, **Won-Ton**, **Vladeezyy and the From the Ashes contributors**,
and the contributors to the inherited ports. See the [full credits, source history and licenses](docs/CREDITS.md).

## Minecraft versions

Primary development targets **Minecraft 26.x and 1.21.11**. The **1.21.1** branch gets best-effort backports.
The other 1.21.x branches are historical references. Each game and loader combination uses its own build.
See the [version matrix and build artifacts](docs/roadmap/README.md#minecraft-targets) for current results.

**Upgrading a 26.3 world?** Older ReTerraForged presets can prevent the world from loading in 26.4. Keep the
original save on 26.3 and see the [save compatibility notes](docs/COMPATIBILITY.md#upgrading-263-worlds-to-264)
before trying an upgrade.

## Project plans

- [210 feature ideas in plain language](docs/roadmap/FEATURES.md) with a roadmap diagram and links to each detailed plan.
- [Full roadmap and priorities](docs/roadmap/README.md) with implementation steps and checks for every idea.
- [Mod compatibility and release checks](docs/COMPATIBILITY.md) for LOD renderers, SeedGen, Vulkan, biome mods and rivers.
- [Automated playtests and screenshot downloads](docs/PLAYTEST.md).
- [Change records by version](docs/changes/README.md) and [how we bring in upstream updates](docs/MAINTAINING.md).
