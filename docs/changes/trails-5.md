# Trails.5 preview for Minecraft 26.4

January 1, 2027 • Fabric and NeoForge • New Trails worlds select revision 9. Revisions 1–8 retain their old generation rules. Keep the biome pack with the world.

## Use

In Create World choose Trails and open the preset editor. Choose Watershed, Runoff or Forest potential. Drag to pan, scroll to zoom and choose 64, 128 or 256 samples per side. The plan starts at the configured spawn search center. The final player spawn can differ. Temperature and moisture are separate existing layers. Use Done or Cancel as before. With the default map mode no plan is written.

## Changes

- The climate grid previously applied a moisture multiplier and coast test from the nearest biome center. The new path samples the column's continental field and caps maritime moisture at the configured deep ocean contour. The warped biome pass uses the same column. The late snow guard is unchanged. At heat 0.68 the surface rule already places the snow line above the build limit.
- Open trail approaches now bend on two spatial scales inside surveyed clearance. Gates and tight saddles stay fixed. On 128 flat test regions the worst straight run went from 74 to 33 blocks. The average of each region's longest run fell from 36.70 to 21.26.
- Previously level, linked pools with both radii at most 27 now have a three-block drop, a falling sheet fed by the upper reach, a deeper plunge basin and a submerged outlet to the lower pool. Wide or isolated lakes stay level. 512 synthetic orientations tested. This does not establish live fluid behavior.
- The editor uses the existing generator and finite upstream transport solver. Four 16×16 pages store soil, runoff and downhill links around the map center. Completed pages survive cancellation. Atomic replacement, format version, checksum and resolved source-height fingerprints protect reuse. The Overworld cache under reterraforged-cache uses the generator seed and serialized settings. Provider changes that affect sampled heights invalidate cached transport. Missing pages use the same bounded solver. Panning can add persistent pages. There is no global river graph or unlimited upstream accumulation.
- The shaded map estimates snow and vegetation. It does not place blocks or predict third-party decorations. SRTG's lake views and WWOO's Montane Groves informed the emphasis on terrain silhouettes and broken tree cover. No assets were imported.

## Local evidence

Base b3fcf012 is the documentation commit after 6409461e. Use Java 25. The Gradle 9.8.1 wrapper stopped in Loom's Unix domain socket probe with Operation not permitted. The preview packages overlay compiled classes and language files on the existing Trails.4 loader JARs. They are not clean Gradle releases.

Run tools/SeamSurvey.java with no arguments, then with ocean. The small JVM fixtures use vanilla registry bootstrap and an in-memory registry adapter in place of mod-loader registration. No game or server launch is needed. Run tools/PlanSurvey.java in a temporary working directory. Run tools/ClimateWindows.java with the output CSV path for both revisions. Optional zero-based shard and shard count split the same sites.

| Measurement | Revision 8 | Revision 9 |
|---|---:|---:|
| Moisture jump at −7684, 12340, seed 20261013, scale 3 | 0.244131 | 0.000893 |
| Worst adjacent moisture jump in matrix | 0.164257 | 0.006313 |
| Maximum chunk-edge moisture jump on low slopes | 0.014007 | 0.004941 |
| Mean chunk-edge / interior jump on low slopes | 0.000174 / 0.000218 | 0.000204 / 0.000203 |
| Sampler p95 in microseconds | 34.71 | 45.23 |

32 seeds including 20261013 and 174381 × scales 1, 5 and 10 × 8 windows. 768 seed/scale windows per build, 751 distinct X/Z footprints. All 49,152 columns replayed in reverse submission order on three workers. No height violations. Low slopes use an absolute normalized height delta below 0.002. The largest remaining moisture step was at −23815, 165559, seed 1729903059, scale 1. Timings include different parallel loads and cold misses. Do not infer a speedup. The scale 3 summit at −7048, 12548 and the climate crossing near −1328, −17952 retained their heat values.

8,192 preview columns matched pre-filter generation at scales 3 and 5. The Fabric fixture used 451,516 KiB peak process RSS including registry bootstrap. The two cold plans took 122 and 14 ms and used 50,384 bytes each, excluding the preview image. These are local samples.

## Remaining checks

Run a clean build on a host with Loom socket support. Inspect client controls, snow, cliff banding, lake clipping, fluid ticks, forest boundaries and actual tree support. Check both loaders and providers. Keep Distant Horizons and Voxy separate. The localized tests do not establish playability, full provider compatibility or global hydrology.
