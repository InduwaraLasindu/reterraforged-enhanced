# Watershed Mosaic • 0.0.42-mosaic.1

Experimental common-code branch for Minecraft 26.4, dated 2026-12-28. Based on [Living Groves](https://github.com/InduwaraLasindu/reterraforged-enhanced/commit/7a1301b9f2840dc60a57117017416affc0f5d442). No loader release or in-game approval yet.

[144-technique map](techniques.md) · [Local test log](checks.txt) · [Template census](templates.csv) · [Palette bands](palettes.csv) · [Pack checksums](SHA256SUMS)

## Use in a new test world

Choose **Watershed Mosaic** in the preset list. Default scale is 3. Leave procedural trees off for imported templates. Turn the enhanced tree library off to retain native tree features. The existing level 10 spans −2032 through 2031 inclusive, or 4,064 vertical blocks. No 4,096-block summit is promised.

The profile below belongs under the miscellaneous settings of an Epic Wildlands preset. Keep the profile fixed after creating the world. Old worlds keep their saved profile. A client or server using an older codec cannot read revision 4. Keep a backup before switching mod builds.

```json
{"headwaters":{"revision":4,"quality":2,"erosion":65,"patchSize":100,"rainShadow":65,"channels":true,"braids":true,"outposts":false}}
```

Quality 1–3 sets the transport horizon and spacing. Erosion and rain shadow are percentages from 0 to 100. Patch size is 50–200 percent. Outposts remain opt-in. Server test preset values include `mosaic`, `mosaic:10`, `mosaic:native`, `mosaic:crowns` and `mosaic:outposts`.

## Implementation and evidence

| Stage | Previous behavior | Change and limit |
|---|---|---|
| Relief | Existing uplift and local erosion | High runoff lowers high-altitude non-arid valley floors. Dry shelves track slope and hardness. Coast, roof and vent masks fade the added displacement. Local shaping only. |
| Material transitions | One displaced donor biome | Sixteen weighted climate donors give dryland coverage. Coherent weathering modulates the boundary. River and coast owners remain local. |
| Growth | Regional humidity alone fed stand moisture | Soil flow, drainage, lee and bank proximity affect trees and understory. Mature templates try offsets −1, −2, then 0, subject to the whole preflight. |
| Shape eligibility | 116 packed variants missed all candidate height and radius combinations | Keep original valid bands. Assign each excluded variant to its smallest fitting band. No block, radius, structure check or placement budget changed. |
| River mouths | A synthetic join at t=1 contributed 150 of 300 effective units | Clip both transition endpoints to the parent reach. Trapezoidal rainfall integration and bounded square-root width and depth use effective wet length. 505 triple-join cases passed. This is not a hydrological discharge measurement. |
| Surface sampling | 65 stencil queries and four atomic node reads per soil lookup | Reuse the 49-position grid and lazily read 4–9 nodes per chunk. Each surface pass owns its mutable interpolation view. Consume immediately. Never store or share it. |
| Survey | Heights and block totals | Server survey exports actual floor Y, contiguous water above it, material and biome. Analytical estimates include terrain, climate, transport, plant moisture and potential canopy. Actual tree counts require a separate in-world check. |

### Performance

Temurin 25.0.5.1, reported Intel Xeon Platinum 8573C, four active JVM processors. The isolated benchmark samples 1,048,576 columns over 4,096 chunks at level 3 and quality 2 using a synthetic height source. Median of seven alternating runs after warmup. Scalar 46.22 ms and 67,225,080 allocated bytes. Window 20.22 ms and 673,272 bytes. Exact equality on six fields for 622,080 additional columns across ten scales and three quality levels. Thread allocations include cache fills. No end-to-end chunk speed, memory ceiling or FPS claim. A separate rock-math cache was removed after inconclusive timings.

### Asset boundaries

The [tree import record](../enhanced-tree-library.md) identifies source revision 6f8a819. Separate license terms for that export could not be confirmed. Existing pack files remain byte-for-byte unchanged. 12 packs contain 2,220 unique templates and 1,943,249 voxels. 92 log/leaf palette pairs use 81 distinct log IDs. Candidates can occur in multiple bands and several palettes share shapes. Empty bush bands remain empty. Eligibility does not guarantee placement or 200 variants per species.

The auditor validates bounds, states, origin log, unique voxel coordinates, 26-neighbour wood paths to base logs, six-face leaf distances and exposed log axes. All leaf distances matched. No disconnected wood was detected. Exposed ends are counted before bark substitution. The audit cannot verify a modded block registry or prove in-world ground contact. Use `python3 tools/audit-groves.py` to compare the reviewed data. Only regenerate with `--record` after an intentional asset change and source review.

### Verification

Run from the root with Java 25 and Python 3.

```sh
bash tools/check-mosaic.sh
python3 tools/audit-groves.py
python3 tools/test-mosaic-atlas.py
bash tools/check-living.sh
bash tools/checkhighlands.sh
python3 tools/checkwoodland.py
bash tools/check-headwaters.sh
./gradlew :common:test :fabric:build :neoforge:build
PRESET=mosaic SEED=20261013 bash tools/servertest.sh fabric
python3 tools/mosaic-atlas.py run/server-fabric
```

The local log covers the standalone checks and nine JUnit tests. The changed common sources were compiled with javac against cached 26.4 server libraries and the 0.0.39 Highlands common development JAR, including all Java deltas from Highlands. Gradle stopped during Loom initialization at build.gradle line 13. CurrentPlatform.isUnixDomainSocketsSupported raised SocketException, operation not permitted. Local loader dependencies were unavailable. GitHub returned no run for the validation commits at the time of review. No new JARs, real chunk atlas or screenshots are included.

The diagnostic command `rtf heights` on Mosaic exports eight 48×48 neighbourhoods. Keep each server export with its matching preset ZIP. The atlas records seed, preset SHA-256, scale, bounds, elevation, water fraction and steepest coordinates. Slopes are radians. Laplacian is positive in hollows. Missing margins stay blank. Run the atlas tool with multiple server folders to rank all sites across seeds with the same preset. Synthetic fixtures verify the analysis and are never reported as Minecraft terrain.

### Remaining gates

- Both loaders need clean builds, full generation order comparisons, save/reload, structure and spawn tests. Test C2ME, TerraBlender and Biomes O’ Plenty, Lithostitched, and the remaining compatibility matrix separately. Keep Distant Horizons and Voxy separate, with distinct SeedGen tests.
- Global drainage reconciliation, regional road networks, complete biome coverage, rendering, actual lighting, real-world reference review and 20 in-game 4K views remain open. Do not port or promote this experimental preset on the strength of isolated tests.
- Preserve upstream author credits and license files. Prior work includes ChatGPT 6.2 Sol as documented by the project. This pass used Codex assistance.
