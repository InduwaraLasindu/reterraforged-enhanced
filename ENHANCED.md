# ReTerraForged Enhanced for Minecraft 26.4

This branch tracks the experimental 26.4 port from the 26.3 Enhanced branch. It uses Java 25, Fabric Loader 0.20.1
with Fabric API 0.169.3, and NeoForge 26.4.0.2-beta. The older TerraBlender API is a compile-only dependency. Validate
a compatible 26.4 TerraBlender release separately before claiming integration support.

The compatibility gate for this preview is a working Fabric and NeoForge build, a new preset world on both loaders,
minimum Fabric and cross-loader preset checks. This branch has no From the Ashes release for a same-version upgrade check.

See [the 26.4 migration primer](https://github.com/neoforged/.github/blob/main/primers/26.4/index.md) and the
[Enhanced roadmap](https://github.com/InduwaraLasindu/reterraforged-enhanced/blob/main/docs/roadmap/README.md).

## 26.4 world-generation changes

| Before | Current method | Benefit |
| --- | --- | --- |
| The 26.3 surface step and rule APIs supplied chunk height after density generation. | The 26.4 terrain builder passes the current noise-column height to the rock rules during fill. | Strata retain distinct rock bands as Minecraft assigns materials. |
| The aquifer hook took settings directly from the noise-chunk constructor. | The generator chooses preset fluids at its 26.4 noise-chunk factory. | Lava and sea levels still follow the preset. |
| Bulk sampling still wrote terrain columns in 26.3 order after 26.4 swapped the horizontal axes in its buffer. Slopes and rivers broke at every chunk edge. | Place each sampled column using 26.4's own volume index. Compare rectangular and square batches to independent column samples in the server test. | Ground height, terrain-dependent biomes and river channels receive samples from their actual coordinates. |
| The old preset editor and preview used version-specific registration and texture APIs. | The shared preset editor hook and Minecraft's new texture API serve both loaders. | Both builds use the 26.4 client entry points. The preset screen still needs a graphical check. |

The local Fabric dedicated test used seed `20261013` and the Default export. All 50 server self-checks passed with
and without Distant Horizons 3.4.1-26.4, and the strata check found an average of 18.4 bands across 256 columns in both.
See [two-loader CI](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48575316174) and
[the compatibility record](https://github.com/InduwaraLasindu/reterraforged-enhanced/blob/main/docs/COMPATIBILITY.md).

Chunks already saved by the affected 26.4 preview keep their blocks. A fresh world with the same preset and seed
generates corrected terrain. New chunks in a copied preview save can meet previously generated chunks at a seam.
