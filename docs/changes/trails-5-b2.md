# Trails.5 preview B2 | January 1, 2027

Based on ea8c10a4 for 26.4. Keep Trails revision 9 and the existing loader metadata. This patch changes only persistent cache admission. No terrain parameters, saved worlds or water edits changed. Use the Trails preset, scale 3, seed 20261013 near X −7048 Z 12548.

## Cache regression

The 4,096-page read snapshot did not constrain writes. With 4,095 entries, two overlapping jobs produced 4,101. The new code counts under a JVM publication lock before admitting a new page. Replacement remains atomic. Excess pages stay in memory and fall back to deterministic computation on eviction. A concurrent name set protects readers. The same test now finishes at 4,096 and verifies all 1,536 nodes in the union and 256 persisted nodes. No old files are pruned.

The cap is per settings directory (4,096 × 12,596 bytes, about 49.2 MiB of payload). Separate JVMs can race. Old oversized directories and different settings can exceed that total. The directory scan adds work on writes, outside terrain sampling. Benchmark large directories before release. The independent forward test routes rainfall downhill with 0.92 attenuation and compares 768 nodes against the finite recursive solver across three quality levels. This does not simulate a global river network.

## Climate evidence

On the unchanged Fabric climate path, 32 seeds × 3 scales × 8 windows gave 768 windows, 751 different footprints and 49,152 columns. All passed block bounds and reverse concurrent replay. The p95 was 41,482 ns under four concurrent shards. No speed comparison is implied. The largest moisture step remains 0.00631285 from X −23816 to −23815, Z 165559, scale 1, seed 1729903059. Original summit, crossing, moisture and deep-ocean probes passed. Four filtered 128-block tiles agreed throughout their common 8×8 corner at −128, −128, including chunk lookup identity, height, moisture, heat, biome edge and river mask.

Compare each crossing to interior pairs on the same transect with identical signed block rise. Exclude tile edges from the chunk row.

| Boundary | Matched | Unmatched | Moisture edge / control | Heat edge / control |
| --- | ---: | ---: | --- | --- |
| 16 | 5036 | 340 | .000211 / .000214 | .000120 / .000121 |
| 128 | 2865 | 207 | .000171 / .000175 | .000141 / .000140 |

The longest straight .68 heat crossing was five cells inside a window. None crossed the aligned edges sampled. The windows cap runs at eight. Surface snow remains unverified.

## Reproduction

Use JDK 25 and the 26.4 vanilla classes and dependencies with one preview JAR. Run in scratch. Set CP to absolute classpath entries. Keep standalone adapters out of JUnit, production and all packages. The NeoForge standalone run initially lacked NeoForgeRegistries. Its extra adapter supplies only the registry needed for noise bootstrap.

```sh
mkdir -p "$WORK/fixtures"
javac -cp "$CP" -d "$WORK/fixtures" tools/standalone/RegistryUtil.java tools/{ClimateWindows,SeamSurvey,PlanSurvey,LayerSurvey}.java
# Only for NeoForge in a separate fresh fixture directory
# javac -cp "$WORK/fixtures:$CP" -d "$WORK/fixtures" tools/standalone/BiomeModifiersImpl.java
export CLASSPATH="$WORK/fixtures:$CP"
repo="$PWD"
cd "$WORK"
java SeamSurvey
for mode in ocean residual corner; do java SeamSurvey "$mode" || exit 1; done
java ClimateWindows windows.csv
python3 "$repo/tools/climate_edges.py" windows.csv
java PlanSurvey
java raccoonman.reterraforged.client.gui.screen.presetconfig.LayerSurvey
```

For four shards pass partN.csv N 4 to ClimateWindows for N from 0 through 3 and supply all CSVs to the Python script. Use the normal common suite including DrainagePlanTest without adapters.

## Package verification

Both B2 JARs passed 202/202 common tests each with zero skips. Per loader, 8,192 preview columns at scales 3 and 5 matched the local sampler. Three layers at 64, 128 and 256 samples per side matched 576 colors after rebuilding neighbor stencils from independent columns with negative offsets. The same color function runs on both inputs. Cancellation before work and after progress passed. This tests data parity, not the UI, artistic quality or widget input.

These are byte-checked overlays on the previous previews, replacing only DrainagePlan and its Page class. Clean Gradle/Loom build remains pending due to socket restrictions. No game or workflow launched. Client rendering, live fluids, provider compatibility, actual loader startup and Claude's unpushed water change remain unverified.

| Loader | SHA-256 |
| --- | --- |
| Fabric | 16d14da42516f958d6291ef6e82c4bbe1bff92ebf170bb10497029528513deb0 |
| NeoForge | be051158188224fe27c66f4a44f5b86d33c4e13856d99fcefb6fbda77d3b1a1b |
