# Wildlands • terrain scale for new worlds

In **World → Customize**, select **Wildlands**, edit it and open **World**. Start with **Terrain scale**. Adjust world height, depth, biome size, mountain width and height, snow line or river width afterwards. Moving the scale again resets the linked sizes. It preserves the tree switch. For the reference seed use `20261013`. The new default is **3**.

A world created with a previous Wildlands export has no `epicScale`. It keeps the previous terrain path. Create a new world for this generator. Replacing a live dimension or adding a second world-height pack risks losing chunks. Back up worlds before changing builds.

## Size reference

The height slider sets the **exclusive ceiling**, and depth measures how far the world extends below zero. Sea level stays at 63. Biome size is the mean spacing of climate cells, so rivers, coasts and neighbouring cells can shorten or extend a biome.

| Level | Buildable Y | Total blocks | Biome size setting | Snow line near Y |
| ---: | --- | ---: | ---: | ---: |
| 1 | −64 … 319 | 384 | 225 | 202 |
| 2 | −80 … 431 | 512 | 340 | 262 |
| 3 | −112 … 575 | 688 | 480 | 340 |
| 4 | −160 … 719 | 880 | 680 | 418 |
| 5 | −240 … 895 | 1,136 | 960 | 513 |
| 6 | −352 … 1087 | 1,440 | 1,320 | 616 |
| 7 | −544 … 1311 | 1,856 | 1,780 | 737 |
| 8 | −800 … 1551 | 2,352 | 2,320 | 867 |
| 9 | −1248 … 1791 | 3,040 | 3,050 | 997 |
| 10 | −2032 … 2031 | 4,064 | 4,096 | 1126 |

Level 1 uses vanilla vertical bounds and the inherited Default biome setting. Level 10 uses the [Java dimension limits](https://minecraft.wiki/w/Dimension_type) and gives mountains room to rise toward Y 2031. A peak needs clearance at the top, so even in the highest preset the mountain itself cannot be 4,096 blocks tall. The extra depth below sea level adds underground space. Tall worlds have many more sections to generate and light. Use level 3 or 4 for a first playtest.

## Changes since the previous Wildlands preview

| Area | Before | Current generation |
| --- | --- | --- |
| TER-03, TER-04 | Short crests, a fixed uplift and unscaled volcanoes | Smooth the incoming heights over a widening area, preserve crater profiles, lift broad ranges toward the selected ceiling, and cut an occasional steep summit face. Gentle coasts feed into wider valleys. |
| SUR-01, SUR-02 | Small rectangular random material groups | Keep ordinary soil intact. Use continuous stone and deepslate beds, cobblestone scree, snow by elevation, sand sheets, terracotta bands and channel deposits. |
| TER-04, BIO-04 | Frequent short fins, even-looking tree coverage | Use rare large spans with shared support heights, groups of spires, pedestals and stepped pillars. Trees and understory use a shared cover map. Original library shapes and native species selection remain intact. |
| HYD-08, HYD-12 | Separate upland pools and steep riverbanks | Test surrounding heights before joining a second pool at the same elevation. Shape shallow benches above the river and keep existing fluid movement. |
| CAV-01, CAV-02 | Random surface cuts and frequent entrances | Disable default ravines and cave carvers in the new preset, keep deep noise caves and cover them with a roof. A few vaulted rooms can have narrow entrances or a larger shaft or sloping entrance with a radius up to 96 blocks. Water and terrain tests reject unsuitable sites. |
| COM-01 | A narrow density interval and a tile-dependent lookup | Advertise the full peak range. Allow direct column sampling without a tile cache. Add separate renderer, SeedGen, Streams Reflowing and C2ME checks. |

## Verification

The export command accepts `rtf exportpreset wildlands:1` through `rtf exportpreset wildlands:10` wherever the server test commands are enabled. The existing `wildlands` form chooses level 3. `tools/epic-playtest.sh` uses the built JARs to check dimensions against noise settings, actual height samples, bedrock, water direction and isolated mod profiles. Inspect the profile logs and status files. **UNAVAILABLE** means the mod had no matching Fabric file and was never launched. A successful client launch alone cannot establish distant terrain accuracy.

To repeat the math checks on a JDK 21 or newer, run from the root in Bash.

```bash
src=common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands
mkdir -p build/epic-check
javac -d build/epic-check "$src"/{Field,EpicScale,Relief,Caverns,Badlands,Sinkhole}.java tools/EpicTerrainCheck.java
java -cp build/epic-check EpicTerrainCheck
```

The math checks cover all ten scale envelopes, beach gradients, deterministic parallel evaluation and 20,000 candidate regions. The radius reached 96. These are candidate checks before biome, water and slope tests.

## Scope and reproducibility

This preview targets Fabric and NeoForge on [26.4](https://github.com/InduwaraLasindu/reterraforged-enhanced/pull/28), [26.3](https://github.com/InduwaraLasindu/reterraforged-enhanced/pull/29), [1.21.11](https://github.com/InduwaraLasindu/reterraforged-enhanced/pull/27) and [1.21.1](https://github.com/InduwaraLasindu/reterraforged-enhanced/pull/26). The 1.21.1 backport is best effort.

The [first 26.4 run](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50421249047) exposed a sampling problem. Level 3 reached only Y 70 in the origin grid. The [level 10 preview](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50421249047/job/155573033346) was 91.8% water, despite successfully loading a 4,064-block dimension. The revised preset reduces continental spacing, jitter and the chance of skipping continents. The test keeps all 1,089 origin columns, searches beyond them using the continent scale and checks the ground in a fully generated chunk. The level 10 sample must reach above the configured snow line. Coordinates appear in the server log under `RTF summit`.

Review the [current checks](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/workflows/build.yml?query=branch%3Aenhanced%2Fcustom-trees-1.21.11) for this branch. Download the terrain and renderer artifacts to inspect actual screenshots and timestamps. The Distant Horizons and Voxy client profiles run separately. The Streams Reflowing and C2ME profiles check flowing water with their respective mod loaded. A version lacking a matching mod file remains unverified. Fabric 26.4 had no matching Voxy, Streams Reflowing or Distant Horizons SeedGen file during the first run.

## Follow-up from the fixed-seed captures

The [26.4 playtest](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/50423096862) found a sharp change at the forest and desert near X 5872, Z 208. A river biome could paint a dry shelf with exposed sediment. The bank pass now samples nearby water on the same grid as aridity, runs the transition through shores and only deposits the riverbed clay or gravel under water. Recreate the area in a fresh world for a direct comparison.

The server test now allows extra time for a 4,064-block column survey and more memory for the second, distant chunk. The renderer check raises the camera over ridges between the camera and spawn, waits for complete terrain, honours the add-on release's declared dependencies, and handles spaces in SeedGen filenames. An unavailable add-on or failed render remains unverified.

## Material pass on the earlier versions

The 26.3, 1.21.11 and 1.21.1 surface hooks could return before applying Wildlands when the erosion decorator was off. The first height checks therefore passed even though the dry edge at X 5872, Z 208 stayed abrupt. The two operations now run independently as on 26.4. The Wildlands tests require a log entry after a material write and readback in a generated chunk. Compare the same forest edge in the client captures. This change requires fresh terrain to see the result.

The server check allows Streams Reflowing more time to prepare a watershed before spawn. The Voxy test tries Mesa Zink on the software runner. A renderer error or a missing mod version remains unverified.
