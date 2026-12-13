# Compatibility batch 02

This batch covers Minecraft 26.4 and 1.21.11 on Fabric and NeoForge. The test matrix keeps structure mods that can
replace the same vanilla structures in separate worlds. Dungeons and Taverns is also tested with Biomes O’ Plenty and
TerraBlender. Towns and Towers runs with its required Cristel Lib and Cloth Config builds on 1.21.11. Missing loader
releases are reported as skipped. The structure probe locates a natural start, generates its chunk to FULL status,
and checks that the start has stored pieces. The tests also require a sampled
Biomes O’ Plenty biome where applicable, and the same 1,413 terrain samples after a clean reopen.

Previously an unversioned dependency could select a newer library before another mod’s exact requirement was read.
The runner now resolves exact dependencies from the selected mods first and rejects conflicting pins and declared
incompatibilities. This applies to tests only. Fabric API remains installed by the server launcher. If metadata
declares an exact API file, the runner checks the launcher’s configured API against it.

The rock-layer cache now builds missing entries outside the concurrent map and retains the first completed entry.
This ports the [26.3 nested-generation fix](https://github.com/InduwaraLasindu/reterraforged-enhanced/commit/4d3a02f6069f0d64a041af1addf8bbece0e24b9e)
to Minecraft 26.4 and 1.21.11. The old implementation could throw a recursive update when a chunk worker re-entered
the cache during a class load. The cached path still takes one lookup. Competing cold requests can repeat the first
calculation using the same seed. The preset format and world generation choices stay the same. The dedicated-server
self-test exercises a nested request for the same entry.

The 26.4 Fabric library profile samples Biomes O’ Plenty through TerraBlender and uses a test-only datapack to
verify Biolith and Lithostitched placement separately. Biolith replaces plains with warped forest. Lithostitched
replaces sparse jungle with crimson forest. Both changes must appear in the Enhanced Overworld and persist
across a clean reopen. The two biome IDs are test markers absent from an ordinary Overworld. The 1.21.11
library profile checks coexistence and natural Biomes O’ Plenty placement.
