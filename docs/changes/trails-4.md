# Trails 0.0.43-trails.4 • 26.4 playtest

Select Trails when creating a fresh world. This selects revision 8. Saved revisions 1 through 7 retain their previous generator paths. Keep the biome pack with the save.

## Changes since Trails.3

- Broadleaf crowns previously used a shared radial fork system. Sixteen authored branch plans now set the azimuth and split and terminal heights of each limb. Three trunk treatments and six growth stages vary the silhouette. Birch leaders, flat savanna crowns, hanging blooms and spreading forks vary by species. Specialist palms, cane clusters, Joshua trees and spires keep the earlier generators. These are procedural models.
- The 108 biomes inherited parent features and used a parent palette and habitat mask. Each now has its own substrate, stand scale, recruitment multiplier and growth ceiling. A common noise field links soil to stand density. Scree thins trees and exposes rock, springs respond to moisture and windswept moors limit height. The new ground pass skips foreign owners, banks, coasts, water and snow. Trail beds take priority.
- Supplemental maples used three unavailable leaf IDs on Biomes O' Plenty 26.3.0.0.31 for Minecraft 26.4. Prefer existing shades, then resolve matching pink, magenta or purple leaves. Verify native tags and properties before placement. Unknown compatible broadleaf pairs can select specialist silhouettes from the supplied log path. Trees requiring custom decorators or roots can retain provider behavior.
- The Headwaters workflow verifies the preset and reports the measured rate of 72 synchronous FULL requests. Loaded chunks may count. Use a fresh world and the same seed for comparisons.

## Evidence and limits

The local preview overlays compiled changes and two assembled mixins on Mosaic.2 loader files. Architectury Loom failed during a local Unix socket probe. Neither loader was launched locally.

- 195 common tests passed against each packaged jar. All 108 exported biomes decoded and their floor recipes were distinct.
- 83 wood IDs × 288 models passed extent, face connectivity and leaf distance checks. The smallest set contained 266 distinct voxel hashes. The preview sheet uses generator voxels with illustrative colours. It cannot test grounding after world decoration.
- Run python3 tools/audit-trail-providers.py with provider jars. The cached BOP file resolved 13 of 13 catalog pairs including three alternates. Resource presence alone cannot confirm registry behavior. The Regions Unexplored 0.6.3 sample targets 1.21.1 and lacks two catalog pairs. It was excluded from 26.4 testing.
- TrailBenchmark routes on the final Fabric preview measured 693.82 and 714.95 chunks/s over 1,024 interior chunks each. Earlier development measurements varied with host load. This excludes surface blocks, decoration, structures, lighting and rendering.

## In-game checks still required

Survey lakes across chunk boundaries, snow next to warm provinces, high banks and tree foundations on steep ground. Compare canopy spacing in two adjacent habitats, check BOP maple colours with TerraBlender, and follow a trail across a pass to a waystation. Revisit active volcanic channels after server ticks. Compare both loaders, with Distant Horizons and Voxy in separate runs. No universal provider support or complete game throughput result is claimed.

## First clean build and server checks

[Headwaters 52449267290](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/52449267290) superseded the local overlay build. Both clean jars matched CI hashes and passed the 195 common tests again. Both loaders booted and placed procedural crowns. The provider job passed with TerraBlender and BOP, including a confirmed custom redwood. The standalone self-tests each flagged two issues.

- The old test required eight different swamp positions from seven observed trunks. The revised test requires every trunk to have a distinct local position in samples of five to seven. The corner guard and eight-position rule for larger samples remain.
- The nearest summit rose one block above the altitude cutoff. Trails deliberately uses climate, so the revised test locates a cold summit by field elevation and heat before reading blocks. The minimum 50 eligible columns, 95% snow and depth thresholds remain. The standalone survey also checks for snow on warm ground.
- The workflow now requires the procedural crown log. The old grove marker only fires for library placement, which Trails bypasses.

The original 72-request surveys measured Fabric 5.02, NeoForge 7.88 and Fabric with providers 5.52 chunks/s on separate hosts. These rates include synchronous requests for neighbours already available. A 1,089-point provider height survey included 65 Trails biome samples. In-game rendering and visual quality still require client inspection.

[Second survey](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/52450724129) found 15,354 snowy columns out of 15,354 eligible on a cold peak. It exposed a depth-test conflict. DecorateSnowFeature explicitly reserves deep snow for snow blocks in Trails. Vanilla can frost exposed stone with one layer. The revised diagnostic uses the supporting block to choose the expected depth, checks both classes separately at 95%, and requires at least 50 deep samples on a summit above the depth range. No terrain generation code changed in the diagnostic commits.

## Final validation • 29 December 2026

[Run 52452205391](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/52452205391) passed all four jobs for commit 6409461e. Use these clean artifacts in place of the early overlays. Both verified jars passed all 195 common tests per loader. Each standalone server passed 54 checks including 6,866 correct snowbank depths and 8,468 correct dustings at the cold summit near X −7048 Z 12548. Seed 20261013, fresh Trails preset, scale 3.

| Server | 72 synchronous FULL requests in chunks/s |
| --- | ---: |
| Fabric | 7.14 |
| NeoForge | 4.87 |
| Fabric with TerraBlender and Biomes O' Plenty | 5.37 |

These measurements can include previously generated chunks, vary across hosts and do not rank loaders. The isolated terrain and route planner measured 646.93 and 640.54 chunks/s. The provider job logged procedural redwood and fir placements. Of 18,432 paired ground samples, 114 had different materials including 36 with different ground heights, concentrated in dappled forest and bamboo jungle. Those figures describe sampled ground after removing leaves and logs. They do not establish block parity. The structure suite was skipped. Client visual checks and the wider mod matrix are outstanding.
