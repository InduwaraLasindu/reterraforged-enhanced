# Trails 0.0.43-trails.3 • 26.4 field preview

Use a fresh Trails world. Revision 7 adds terrain-guided paths and enables waystations in the factory preset. Revisions 1–6 keep the earlier routing rules. Do not remove a generated biome pack from an existing save.

## What changed after Trails.2

- Contour fragments gave way to least-cost paths on an eight-block elevation grid. Candidate crossings require approaches on both sides. Route planning consults the ground sampler and skips sampled sea, wetland, channel, tarn and volcano cells. Curves can move on open land. Steep saddles and crossings remain fixed. The path reserve keeps planned trunk centres and new understory assets off the tread.
- The former optional hut selector ignored the new biomes. Waystations can now face a passing trail inside an eligible Trails biome, subject to the slope, foundation, occupancy, biome and structure checks. They can still be rare.
- The 108 named variants retain vanilla feature order. Revision 7 places them using the regional climate, relief, surrounding depressions and channels at a warped Voronoi site. Rocky uplands favour scree, and sheltered wet locations favour springs. Foreign biome holders bypass this selection. This is a placement bias, not a global adjacency guarantee.
- Raised ribs follow rock hardness and runoff, with limits near low foothills, dry terrain and the height ceiling. Eight small assemblies add cairns, rock shelves, scree, sandstone, driftwood, mossy fallen logs, dead trunks and moss banks. Each checks its rotated footprint before placing blocks.
- Marked magma channels activate from the summit outward on scheduled ticks. Only matching sources with the expected backing block can cool. Vanilla flowing lava still follows its own fluid rules. Tick timing is local to loaded chunks.

## Field survey

Run TrailSurvey with arguments `174381 9 -6 field.bin` after compiling against the common classes and Minecraft registry harness. The bounds are X 1728–2879 and Z −1152 to −1. The survey samples the pre-decoration height every two blocks. It tests both sides of each internal crossing. The file holds a big-endian 32-bit sea level, then 576 × 576 pairs of signed 16-bit elevation and unsigned byte classification (1 path, 2 volcano, 3 lake, 0 other).

The first coastal run exposed four one-sided approaches. After checking both neighbouring route plans, the inland survey found 33 joined internal crossings and zero one-sided ones. Ten of the 36 regions in the inland survey had no planned link. The map shows the intended route. Final surface checks, caves, structures and native features can interrupt it.

| Position | X | Z | Sampled terrain Y |
| --- | ---: | ---: | ---: |
| Lowland path vicinity | 2442 | −718 | 87 |
| High path vicinity | 2022 | −288 | 223 |
| Highest sampled point | 1936 | −170 | 395 |

## Verification limits

The locally assembled preview uses Mosaic.2 loader files and rebuilt common classes, including two locally assembled mixins. A clean Gradle build, loader launches, modded profiles, structure fit, lava ticks, actual route clearance, snowfall and the original lake and tree scenes still need in-game checks. The previous 83-log procedural generator remains in use. No claim of 80 individually constructed models per wood or full mod support. The map is a diagnostic terrain rendering.

For throughput use TrailBenchmark with argument `routes` to include route planning. It counts interior chunks, excluding the tile border. It does not time block conversion, structures, lighting, decoration or rendering.
