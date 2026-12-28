# Watershed Mosaic • 26.4 implementation map

Source — owner’s revision 1.0 brief dated 2026-12-21, SHA-256 f7157b5658b7edd3ed1fcf7f134846548942551b99321a3ad9b6417e24012c73.
Base — Living Groves 7a1301b9f2840dc60a57117017416affc0f5d442. Java 25. See [checks and limitations](README.md).

## Execution and data contracts

1. RTFFabric and RTFNeoForge enter RTFCommon.bootstrap. RTFRegistries supplies PRESET and NOISE. Both loaders share GeneratorContext, Heightmap and TileGenerator. Heightmap.applySource samples river-free input. Uplands uses quadratic B-splines on seed-indexed nodes and a separate range lattice. Field.ramp uses clamped t²(3−2t). Relief.shape warps regional ridges and dunes. Keep the unmodified source separate from the erosion sampler to prevent recursion.
2. Hillslope.Link stores strict downhill D8 direction, grade, local rainfall, hardness, lee and loose sediment. Soil stores cut, deposit, flow, lee, hardness and grade. Current q = rain + 0.92 Σ upstream q over 1–3 hops. This is a local runoff proxy. BaseRiverGenerator.route and Channel maintain a separate reach graph. The paper’s full cell-area accumulation, spill ranks, endorheic classification and cross-region outlet reconciliation remain open. Do not infer global drainage from local tests.
3. MixinNoiseBasedChunkGenerator invokes WildSurface.build. The 7×7 stencil uses 8-block spacing. gx = (east − west)/16 and gz = (south − north)/16. The existing surface uses rise/run blended with cell.gradient. Its hollow mask clamps (Σ neighbours − 4H)/9. Physical Laplacian uses /64 here. Preserve established masks and keep angle atan(hypot(gx,gz)) in radians separate from grade. Lithology, cover, exposure, snow, soil and rock are evaluated against the real column and protected blocks.
4. MixinChunkGenerator wraps decoration with ForestDecoration.begin/end and Woodland.decorate. TreePlacementEngine.Site holds coordinates, stage, radius, heat, priority and seed. Stable sorting uses priority then X and Z. Reservations include a seed-derived halo. TreeGeometry checks the rotated footprint before writes. Existing pack roles remain intact. Feature writes still require full chunk order testing.
5. Headwaters.CODEC is the preset profile. Version 4 is opt-in. The cache key includes world ownership through the Heightmap instance. Hillslope.Window belongs to a single surface pass. No persistent world or global scratch buffers are introduced. Native biome holders and block registries remain authoritative.

## Technique index

Each row links the implementation or nearest integration point. “Inspect” means related source exists and full acceptance remains unverified. “Changed” identifies the delta under test. Client rows point to the closest generator input or diagnostic. The requirement paragraphs below are from the supplied brief and describe targets, not results.

| ID | Technique | Integration point | Evidence or boundary |
|---|---|---|---|
| [T001](#t001) | Macro terrain | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T002](#t002) | Multi-scale terrain | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T003](#t003) | Organic curves | [Field.noise](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Field.java) | Inspect |
| [T004](#t004) | Asymmetry | [Uplands.elevation](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Uplands.java) | Inspect |
| [T005](#t005) | Variable slopes | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T006](#t006) | Mountain ridgelines | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T007](#t007) | Mountain foothills | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T008](#t008) | Natural terraces | [Mosaic.land](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Dry shelves |
| [T009](#t009) | Terrain smoothing | [Uplands.weight](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Uplands.java) | Inspect |
| [T010](#t010) | Selective roughness | [Uplands.elevation](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Uplands.java) | Inspect |
| [T011](#t011) | Overhangs | [Badlands.span](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Badlands.java) | Inspect |
| [T012](#t012) | Terrain depressions | [Landforms.basin](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Landforms.java) | Inspect |
| [T013](#t013) | Hydraulic erosion | [Hillslope.node](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Inspect |
| [T014](#t014) | Thermal erosion | [Hillslope.link](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Inspect |
| [T015](#t015) | Sediment deposition | [Hillslope.node](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Inspect |
| [T016](#t016) | Rock hardness | [Hillslope.hardness](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Inspect |
| [T017](#t017) | Geological strata | [Weathering.stratum](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T018](#t018) | Scree slopes | [Weathering.scree](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T019](#t019) | Talus cones | [Succession.relief](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T020](#t020) | Glacial erosion | [Mosaic.land](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Valley incision |
| [T021](#t021) | Wind erosion | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T022](#t022) | Fractured rock | [Weathering.joint](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T023](#t023) | Exposed bedrock | [WildSurface.rock](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T024](#t024) | Weathering variation | [Weathering.patch](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T025](#t025) | Block gradients | [Mosaic.contact](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Exposure blend |
| [T026](#t026) | Dominant materials | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T027](#t027) | Accent materials | [WildSurface.rock](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T028](#t028) | Clustered textures | [Weathering.patch](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T029](#t029) | Directional texturing | [WildSurface.rock](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T030](#t030) | Slope-based palettes | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T031](#t031) | Height-based palettes | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T032](#t032) | Moisture-based palettes | [Weathering.moisture](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T033](#t033) | Curvature-based texturing | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T034](#t034) | Material patch sizing | [Weathering.patch](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T035](#t035) | Contact blending | [Mosaic.weight](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Lattice filter |
| [T036](#t036) | Geological consistency | [Weathering.stratum](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T037](#t037) | Watershed generation | [BaseRiverGenerator.route](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/cell/rivermap/river/BaseRiverGenerator.java) | No global basin reconciliation |
| [T038](#t038) | River meandering | [RiverCarver.carve](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/cell/rivermap/river/RiverCarver.java) | Inspect |
| [T039](#t039) | Tributaries | [BaseRiverGenerator.generateForks](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/cell/rivermap/river/BaseRiverGenerator.java) | Endpoint flow fixed • 505 cases |
| [T040](#t040) | Variable river width | [Channel.bank](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Channel.java) | Bounded width • monotonic tests |
| [T041](#t041) | Variable river depth | [Channel.depth](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Channel.java) | Bounded depth • monotonic tests |
| [T042](#t042) | Asymmetric riverbanks | [Channel.bend](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Channel.java) | Inspect |
| [T043](#t043) | Natural riverbeds | [Succession.energy](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T044](#t044) | Riparian vegetation | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Inspect |
| [T045](#t045) | Mountain lakes | [Landforms.basin](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Landforms.java) | Inspect |
| [T046](#t046) | Lake networks | [Succession.companion](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Companion lakes only |
| [T047](#t047) | Braided rivers | [Channel.bar](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Channel.java) | Gravel bar model |
| [T048](#t048) | Coastal variation | [WildSurface.shore](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T049](#t049) | Species-specific silhouettes | [TreeGeometry.family](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Pack identity checked |
| [T050](#t050) | Tapered trunks | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Inspect |
| [T051](#t051) | Natural branching | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Inspect |
| [T052](#t052) | Asymmetric crowns | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Inspect |
| [T053](#t053) | Leaf clustering | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Inspect |
| [T054](#t054) | Canopy gaps | [Succession.stand](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T055](#t055) | Root systems | [TreeGeometry.place](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Changed • Root depth order |
| [T056](#t056) | Tree age variation | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Size eligibility • PackedTreeTest |
| [T057](#t057) | Tree height variation | [TreeGeometry.placePlanned](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Size eligibility • PackedTreeTest |
| [T058](#t058) | Schematic libraries | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | All 12 packs decoded |
| [T059](#t059) | Canopy overlap | [TreeGeometry.preflight](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Geometry checked • world overlap open |
| [T060](#t060) | Environmental adaptation | [Mosaic.moisture](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Water balance |
| [T061](#t061) | Forest stratification | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Inspect |
| [T062](#t062) | Patch-based forests | [TreePlacementEngine.heat](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreePlacementEngine.java) | Inspect |
| [T063](#t063) | Natural clearings | [Succession.stand](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T064](#t064) | Gradual forest edges | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Inspect |
| [T065](#t065) | Understory vegetation | [Understory.dress](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Understory.java) | Changed • Understory moisture |
| [T066](#t066) | Fallen trees | [Woodland.deadwood](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Woodland.java) | Inspect |
| [T067](#t067) | Standing deadwood | [Woodland.deadwood](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Woodland.java) | Standing snag coverage unverified |
| [T068](#t068) | Forest litter | [Woodland.floor](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Woodland.java) | Inspect |
| [T069](#t069) | Mushroom habitats | [Succession.fungi](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T070](#t070) | Flower colonies | [Understory.dress](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Understory.java) | Inspect |
| [T071](#t071) | Natural boulders | [Woodland.stones](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Woodland.java) | Inspect |
| [T072](#t072) | Disturbance zones | [Weathering.disturbance](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T073](#t073) | Regional biome identity | [Province.of](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Province.java) | Inspect |
| [T074](#t074) | Large-scale biome regions | [EpicScale.of](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/EpicScale.java) | Inspect |
| [T075](#t075) | Ecotones | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Changed • Dry edge filter |
| [T076](#t076) | Elevation zones | [Relief.treeLine](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T077](#t077) | Natural snowlines | [Weathering.snowBias](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Inspect |
| [T078](#t078) | Slope-sensitive snow | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T079](#t079) | Aspect-sensitive climates | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T080](#t080) | Microclimates | [ForestDecoration.plantMoisture](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Changed • Plant moisture |
| [T081](#t081) | Rain shadows | [Hillslope.link](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Inspect |
| [T082](#t082) | Biome subregions | [TreePlacementEngine.heat](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreePlacementEngine.java) | Inspect |
| [T083](#t083) | Wind-shaped dunes | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T084](#t084) | Biome-specific caves | [WildSurface.carve](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T085](#t085) | Focal points | [Badlands.at](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Badlands.java) | Inspect |
| [T086](#t086) | Visual hierarchy | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T087](#t087) | Foreground layering | [Understory.dress](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Understory.java) | Inspect |
| [T088](#t088) | Leading lines | [Landforms.guide](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Landforms.java) | Inspect |
| [T089](#t089) | Negative space | [TreePlacementEngine.heat](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreePlacementEngine.java) | Inspect |
| [T090](#t090) | Scale contrast | [EpicScale.of](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/EpicScale.java) | Inspect |
| [T091](#t091) | Natural framing | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | No view corridor solver |
| [T092](#t092) | Colour harmony | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T093](#t093) | Visual rhythm | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T094](#t094) | Silhouette design | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T095](#t095) | Detail hierarchy | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T096](#t096) | Scenic reveals | [RTFWorldChecks.heights](../../../common/src/main/java/raccoonman/reterraforged/server/RTFWorldChecks.java) | Survey only |
| [T097](#t097) | Terrain-integrated buildings | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T098](#t098) | Foundation integration | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T099](#t099) | Regional architecture | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T100](#t100) | Massing | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T101](#t101) | Structural depth | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T102](#t102) | Roof variation | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T103](#t103) | Natural road networks | [Courtyard.plan](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Courtyard.java) | Courtyard paths only |
| [T104](#t104) | Path wear | [Courtyard.plan](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Courtyard.java) | Inspect |
| [T105](#t105) | Settlement organization | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | One shelter only |
| [T106](#t106) | Environmental storytelling | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T107](#t107) | Overgrowth | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T108](#t108) | Functional decoration | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Inspect |
| [T109](#t109) | Natural skylight | [WildSurface.carve](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T110](#t110) | Canopy light patterns | [Succession.stand](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Inspect |
| [T111](#t111) | Atmospheric perspective | [RTFPreviewMap.run](../../../common/src/main/java/raccoonman/reterraforged/server/RTFPreviewMap.java) | Client or visual review |
| [T112](#t112) | Volumetric lighting | [RTFPreviewMap.run](../../../common/src/main/java/raccoonman/reterraforged/server/RTFPreviewMap.java) | Client or visual review |
| [T113](#t113) | Water reflections | [WildSurface.shore](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Client or visual review |
| [T114](#t114) | Soft shadows | [Succession.stand](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Succession.java) | Client or visual review |
| [T115](#t115) | Ambient occlusion | [WildSurface.rock](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Client or visual review |
| [T116](#t116) | Warm/cool lighting | [Waystation.build](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Waystation.java) | Client or visual review |
| [T117](#t117) | Natural light sources | [WildSurface.carve](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T118](#t118) | Weather variation | [Weathering.snowBias](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Weathering.java) | Snow response only |
| [T119](#t119) | Time-of-day composition | [RTFPreviewMap.run](../../../common/src/main/java/raccoonman/reterraforged/server/RTFPreviewMap.java) | Client or visual review |
| [T120](#t120) | Distant landscape visibility | [RTFPreviewMap.run](../../../common/src/main/java/raccoonman/reterraforged/server/RTFPreviewMap.java) | Client or visual review |
| [T121](#t121) | Domain warping | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | Inspect |
| [T122](#t122) | Terrain-family blending | [Uplands.elevation](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Uplands.java) | Inspect |
| [T123](#t123) | Volcano system | [Relief.shape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Relief.java) | No lava history model |
| [T124](#t124) | Karst terrain | [Sinkhole.at](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Sinkhole.java) | Inspect |
| [T125](#t125) | Mesa and canyon hierarchies | [Badlands.span](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Badlands.java) | Inspect |
| [T126](#t126) | Extreme-height feature scaling | [EpicScale.of](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/EpicScale.java) | 4064 total vertical blocks |
| [T127](#t127) | Analytical plus voxel hybrid | [WildSurface.carve](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T128](#t128) | Climate-informed water balance | [Mosaic.moisture](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Mosaic.java) | Changed • Plant water balance |
| [T129](#t129) | Wetlands and floodplains | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T130](#t130) | Geological surface rules with depth | [WildSurface.surface](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/WildSurface.java) | Inspect |
| [T131](#t131) | Regional plant competition | [TreePlacementEngine.plan](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreePlacementEngine.java) | Inspect |
| [T132](#t132) | Habitat diversity profiles | [ForestDecoration.stage](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Inspect |
| [T133](#t133) | Placement support and air checks | [TreeGeometry.preflight](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | Root preflight changed • placement open |
| [T134](#t134) | Tree template audit | [TreeGeometry.readShape](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/TreeGeometry.java) | audit-groves.py • license and world check open |
| [T135](#t135) | Registry-safe compatibility | [ForestDecoration.begin](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/ForestDecoration.java) | Inspect |
| [T136](#t136) | Feature arbitration | [Woodland.decorate](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template/Woodland.java) | Inspect |
| [T137](#t137) | Chunk-edge continuity | [Hillslope.window](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Changed • Window parity |
| [T138](#t138) | Region cache lifecycle | [Hillslope.node](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Hillslope.java) | Changed • Window lifetime |
| [T139](#t139) | Deterministic degradation | [Headwaters.CODEC](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Headwaters.java) | Inspect |
| [T140](#t140) | Scenic atlas and reference board | [RTFPreviewMap.run](../../../common/src/main/java/raccoonman/reterraforged/server/RTFPreviewMap.java) | MosaicSurvey.record • analytical fixtures |
| [T141](#t141) | Automated seed scouting | [RTFWorldChecks.heights](../../../common/src/main/java/raccoonman/reterraforged/server/RTFWorldChecks.java) | mosaic-atlas.py • fixture ranking only |
| [T142](#t142) | Versioned data profiles | [Headwaters.CODEC](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Headwaters.java) | Preset codec round-trip |
| [T143](#t143) | Legacy world policy | [Headwaters.OFF](../../../common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands/Headwaters.java) | Legacy profile tests |
| [T144](#t144) | Evidence-based release gating | [CheckMosaic.main](../../../tools/CheckMosaic.java) | CI checks added • execution unverified |

## Supplied acceptance criteria and algorithms

### T001

Effect: coherent continents, mountain chains and large valleys read clearly at long distance. Implementation: reuse continentalness and regional landform fields, define low-frequency uplift and ocean basins, then blend terrain families by continuous regional weights. Elevation derives first from regional form and relief; higher octaves cannot dominate it. Ensure sea level and broad elevation distributions make sense. Validate: region-scale elevation map and panoramic views show connected ranges and wide lowlands, not scattered identical cones.

### T002

Effect: interesting from thousands of blocks away and when walking. Implementation: separate macro silhouette, meso ridges/tributary valleys and small surface detail, with different amplitudes and mask gating. Add fine noise only after a valid base shape; restrict amplitude relative to slope and landform. Use multi-resolution region fields plus small inexpensive analytic details. Validate: aerial and eye-level screenshots, spectral/roughness diagnostics; no high-frequency acne or featureless stretched terrain.

### T003

Effect: natural shores, paths and ridgelines avoid obvious ruler lines. Implementation: use curved splines or continuous warped fields and rasterize smoothly; preserve genuine straight geological faults and dunes when intentional. BlueNerd's manual-build heuristic about short straight runs is not a universal numerical rule for regional terrain. Validate: no axis-aligned seams or repeated stair patterns attributable to tiling.

### T004

Effect: mountains and hills have distinct sides. Implementation: vary ridge weight, aspect, prevailing wind, directional erosion and cross-section profiles; combine independent long-wavelength functions on either side of the ridge. Do not use unbounded noise to create symmetry-breaking spikes. Validate: multiple cross sections show meaningful gentle and steep faces.

### T005

Effect: walkable foothills beside dramatic cliffs. Implementation: terrain-family profiles supply preferred slope distributions; use nonlinear response curves and localized cliff masks, erosion and slope constraints. Use the 3D density stage for true vertical/undercut shapes. Validate: histograms show variation; inspect abrupt transitions for accidental walls, and test traversable routes.

### T006

Effect: peaks form connected alpine ranges. Implementation: seed uplift corridors, anisotropic/ridged noise, or a ridge graph; derive ridge crests and saddles with shared lower envelopes. Erode gullies off the sides. Keep rare isolated volcanoes a distinct terrain family. Validate: topographic maps reveal chains, branching ridges and saddles rather than rows of cones.

### T007

Effect: believable transition to plains. Implementation: define foothill masks based on distance from high uplift/ridge zones, with smooth relief ramps and gradually declining local roughness. Allow deeply incised valleys or cliffs as exceptions. Validate: ground traversals from plains to high peaks show coherent changes in relief, rock and flora.

### T008

Effect: mesas, rock shelves and benches. Implementation: model lithologic boundaries or erosion-resistant layers; quantize height softly within a local mask, jitter layer thickness and blend edges. Use river terraces near appropriate floodplains. Avoid globally quantized elevation. Validate: terraces are local, geo-aligned, varied in width and do not create artificial layered wedding cakes.

### T009

Effect: remove unintended chunky bumps without erasing peaks. Implementation: apply small regional edge-aware kernel/anisotropic diffusion; preserve sharp cliff, crest, channel and shore masks. Generate with overlapping halos and consistent tile ownership, avoid smoothing independently per chunk. Validate: before/after height roughness and same-seed cliffs; no boundaries at chunk/tile edges.

### T010

Effect: exposed rock is fractured, meadows softer. Implementation: scale micro detail by lithology, steepness, erosion and landform; soil/sediment cover damps roughness. Use actual surface noise scale rather than independent block randomness. Validate: roughness heatmap and representative plots show strong rocky/meadow distinction.

### T011

Effect: authentic ledges, rock shelters and occasional arches. Implementation: base solid density roughly H−y, then add bounded 3D noise or analytic signed fields in approved cliff/lithology masks. Preserve bulk connectivity and avoid fluid-edge/structure interference. A 2D heightmap alone cannot make an overhang. Validate: cross-section, roof support, no floating debris floods or unexpectedly exposed aquifers.

### T012

Effect: natural bowls, hollows and basins. Implementation: broad concavity fields or local analytic basins integrated with drainage. Classify real closed basins (lakes/endoreic) versus accidental digital pits to remove during hydrology. Validate: depression outlets and water levels are physically coherent; no tiny pit field.

### T013

Effect: water-carved gullies and drainage-connected terrain. Implementation: prefer existing upstream erosion where sound. On regional height grids, estimate runoff/flow, transport sediment from high stream power and deposit where capacity falls. Candidate stream power E=k*Q^m*S^n with Q flow and S gradient; clamp incision to maintain relief and avoid negative/infinite values. Recompute drainage if materially changed; bound iterations. Particle erosion is optional offline or cached at region scale. Validate: erosion follows drainage, mass accounting within defined tolerance, no wall seams.

### T014

Effect: loose material slopes settle naturally. Implementation: if neighbor height difference exceeds talus threshold tan(angle)*distance, transfer a bounded amount downhill using double-buffered, mass-conserving deltas. Rock and soil have different effective angles. Protect cliffs designated stable rock and avoid oscillation. Validate: debris angles stabilize while hard cliff silhouettes remain.

### T015

Effect: deposits appear below steep slopes and in slower water. Implementation: track potential transport and deposition, favor low slope/concavity and declining flow speed. Choose grain class by source and transport energy (coarse upstream, finer in quiet water, calibrated). Use deposition fields for material rules, not just height. Validate: gravel bars, floodplain soil and talus align with their causes.

### T016

Effect: some rocks create sharp resistant features, others round off. Implementation: define broad lithology profiles with hardness, permeability, typical fracture scale, palette and erosion coefficient. Scale incision/thermal erosion by resistance. Blend or sharply transition at geologically meaningful contacts; never sample hardness randomly per block. Validate: two lithologies under equal runoff weather differently.

### T017

Effect: coherent stone and sediment layers continue across cliff faces. Implementation: use stratigraphic coordinate y−fold(x,z)−tilt(x,z), thickness bands, limited faults/offsets, and regional lithology IDs. Integrate natural depth gradients and surface rule precedence. For badlands, use extensive terracotta horizons rather than isolated red/yellow blocks. Validate: follow a band across hundreds of blocks without arbitrary chunk discontinuities.

### T018

Effect: broken rock accumulates beneath cliffs. Implementation: detect steep exposed rock source; estimate downslope paths and a distance/transport mask, deposit coherent fine/coarse rock patches on lower slopes. Stone, gravel, cobblestone and appropriate modded analogs follow lithology. Validate: scree is beneath source cliffs, not spread across intact meadow.

### T019

Effect: fan-like debris wedges beneath gullies. Implementation: from suitable cliff/gully outlets, create tapered downslope fan masks with variable radius/angle and graded sediment size. Blend into terrain and prevent blockage of main channel unless modeling a deliberate obstruction. Validate: recognizable localized fans with sourced material.

### T020

Effect: dramatic alpine cirques, U-shaped valleys and sharp ridges. Implementation: in cold high-relief domains, identify ice accumulation and drainage corridors; use broader cross-section valley carving and bowl masks near headwaters, preserving resistant peaks. Optional moraines at former ice margins. Do not apply glacial forms to tropical lowlands. Validate: U-shaped cross sections differ from fluvial V valleys and lake basins align naturally.

### T021

Effect: dunes, wind-scoured surfaces and desert rock. Implementation: generate continuous regional wind vector, anisotropic dune height waves warped slowly in x/z; model broad windward ramps and steeper slip faces with asymmetric profile. Use exposure/low moisture to limit dunes and add exposed rock where sand cover thin. Validate: coherent orientations and dune sizes, no random sand spikes.

### T022

Effect: crags and fissures show a logical geological structure. Implementation: add localized directional line/cellular fields or 3D fracture plane masks aligned to regional stress/layer orientation; vary width and spacing; expose darker compatible material/shadow in cracks. Keep cracks bounded in density so caves/blocks remain stable. Validate: joint patterns visible from near and mid distance without a grid artifact.

### T023

Effect: cliffs and scoured ridges expose intact geology. Implementation: derive soil depth from slope, wear, deposition, wetness and lithology. Where cover is thin, expose corresponding rock with precedence over grass. Never default all high land to deepslate; specific rock comes from geology. Validate: bare cliff coverage matches steepness/wear and stable flats retain soil.

### T024

Effect: ancient/weathered surfaces differ from fresh fractures. Implementation: calculate exposure, moisture, rock age proxy, drainage and surface curvature; use related material classes (weathered vs fresh vs moss-covered) and varying patch sizes. Ensure localized high contrast only in logical places. Validate: contextual comparisons across exposed and sheltered sides.

### T025

Effect: transition between value/color groups creates cohesive visual shading. Implementation: design ordered per-lithology palettes with compatible luminance, hue and texture; map a continuous field (wetness/exposure/geology) to overlapping weight bands. Dither only neighboring palette steps at the boundary, with spatial correlation; avoid skipping dark-to-light layers except purposeful accents. Validate: compare adjacent-block outlier and patch metrics plus screenshots.

### T026

Effect: each region reads as one material family. Implementation: define base block class per lithology/biome; assign dominant probability/coverage calibrated at patch scale; permit other blocks only in secondary masks. Illustrative mountain aggregate targets 55% stone, 20% andesite, 12% deepslate, 8% cobble, 5% gravel are NOT universal requirements and should vary by rock type. Validate: dominant material actually dominates sampled surfaces.

### T027

Effect: rare contrast emphasizes cracks, strata, boulders or wet sections. Implementation: cap accent mask area by profile; select low-frequency clusters with suitable geological/environmental context. Avoid bright unrelated ore-like blocks for decoration; preserve actual ore logic. Validate: no scattered single-block high contrast where no cause exists.

### T028

Effect: readable rock/soil patches instead of salt-and-pepper. Implementation: generate correlated region material IDs with blob/warped noise, thresholds, minimum patch size and blended borders; sample field in world coordinates. Use microvariation only among similar blocks. Validate: connected component distribution, singleton rate and cross-border material test.

### T029

Effect: bands and streaks reflect natural forces. Implementation: orient anisotropic fields along strata, downhill flow, wind or fracture direction; calculate direction from stable regional vectors, not x/z grid. Blend where direction uncertain. Validate: streak orientation corresponds to terrain context rather than arbitrary stripes.

### T030

Effect: grass on gentle soil and rock on cliffs. Implementation: derive slope mask with soft thresholds (starter grass <25°, rock increasingly >40°, local calibration); modify by wetness, soil and rock hardness. Avoid hard bands at threshold; use broad terrain samples. Validate: distributions by slope bin and no unrealistic grass carpet on vertical faces.

### T031

Effect: ecological and geological changes with elevation. Implementation: normalize elevation relative to sea level, regional relief and climate; derive alpine transitions via temperature and exposure. Do not use one absolute y threshold for all scale levels. Validate: equivalent relative climates at different presets and mountain heights.

### T032

Effect: wet pools, shaded valleys and river edges have appropriate moist blocks. Implementation: combine climate moisture, distance to water, topographic wetness/flow and canopy shade proxy; map high moisture to mud/moss only with suitable biome, slope and soil. Validate: adjacent dry ridge vs wet basin, no moss in hot dry dune interiors.

### T033

Effect: ridges exposed; recessed gullies gather soil, snow or moisture. Implementation: compute multiscale curvature; convert with documented sign to convex/recessed masks, then combine with slope and flow. Validate: ridge and gully materials differ even at equal elevation.

### T034

Effect: texture visible at the intended distance. Implementation: select per-class correlation length, e.g. 16–96 blocks for broad rock bodies, 4–16 for soil, 1–3 for subtle details. Scale major patches with relief, preserve local walk-scale details. Validate: overhead and eye-level views, patch area percentiles.

### T035

Effect: neighboring material zones transition plausibly. Implementation: use distance-to-boundary fields or overlapping masks, neighboring palette transitions and small coherent erosion-shaped edge variations. Keep sharp interfaces where lithology or water genuinely requires them. Validate: no hard biome squares or unsupported checkerboard border.

### T036

Effect: adjacent cliff surfaces look like the same underlying geology. Implementation: make lithology a shared field for surface, caves, erosion hardness and subsurface material. Resolve precedence: protected structures/engine blocks > fluid/bedrock rules > snow/soil cover > exposed lithology > accents. Adapt to real code; do not overwrite ore/feature blocks post hoc. Validate: cross-sections and caves agree with surface layers and ores remain functional.

### T037

Effect: rivers are connected and drain downhill. Implementation: analyze preliminary regional height; route water through shared boundary-aware drainage graph or overlapping DEM. Priority-Flood can resolve unintended sinks; explicitly preserve designated lakes and closed deserts. Compute flow directions/accumulation in topological order. D8 is simple; multiple-flow routing optional for hillslope runoff. Global/hierarchical outlets must be consistent across regions; a tile-local edge pretending to be sea is wrong. Validate: no cycles, orphan channels or uphill water; outlet data matches neighboring tiles.

### T038

Effect: naturally winding lowland rivers. Implementation: follow drainage corridor, then use continuous spline or bounded lateral curvature based on low slope and discharge. Constrain meanders to valley floor, maintain downhill longitudinal water profile and avoid self-intersection unless valid oxbow/braiding. Validate: lowland curvature greater than steep headwater channels.

### T039

Effect: streams branch into larger channels. Implementation: threshold accumulated runoff and assign graph edges; merge at consistent confluence elevation and propagate discharge/order. Strahler order can classify reaches, but width primarily reflects accumulated flow. Validate: tributaries meet main river rather than ending a block short or crossing unconnected.

### T040

Effect: thin headwaters, broad downstream rivers. Implementation: use width = w0 + a*Q^b, bounded by terrain family and floodplain width; smooth along reaches, expand at confluence. Use physically interpretable flux or contributing area units, calibrate coefficients. Validate: downstream width generally grows with discharge, exceptions explained by narrow bedrock gorge.

### T041

Effect: deep channels and shallow edges. Implementation: depth = d0 + c*Q^e with bounds; shape cross section with normalized distance from centerline, bed gradient and channel type. Ensure water surface connects, channel bottom remains below it and shallow margins function. Validate: cross sections, swimming/boats and no floating water planes.

### T042

Effect: eroding cut banks and deposited point bars. Implementation: derive signed curvature of river centerline and local channel side; increase steepness/depth outside bend; form gentler inside bank with deposition. Avoid aggressive widening in narrow gorge. Validate: curved reaches show plausible opposite bank profiles.

### T043

Effect: sediment appropriate to flow and local geology. Implementation: choose coarse rock/gravel in energetic headwaters, sand/gravel in bars and finer sediment in low-energy pockets; preserve water blocks and use surface rule layering. Group deposits, not every block randomly. Validate: underwater screenshots; no material incompatible with local water environment.

### T044

Effect: lush strips and wetlands along water where climate allows. Implementation: derive distance-to-channel, flood frequency proxy, water depth and soil moisture; select reeds, willows or appropriate local species; root on valid ground excluding channel/structure footprints. Validate: vegetation follows banks, no general forest underwater.

### T045

Effect: still lakes in believable alpine basins. Implementation: catalog basins by spill elevation, shelf geometry, catchment and volume; select water level equal to lowest valid spill with downstream connection unless intended closed lake. Shape shores and depth; preserve aquifer semantics. Validate: consistent water surface across chunks, no leakage or impossible hanging lake.

### T046

Effect: chains of lakes, streams and falls. Implementation: connect compatible lake nodes along basin outlets with non-increasing water-surface elevation; create short steep connecting reaches where necessary. Do not connect every lake or drain intentionally closed basins. Waterfalls use normal supported fluid physics, not suspended sheets. Validate: graph, shoreline inspections and water flow.

### T047

Effect: multi-channel gravel islands in wide sediment-rich flow. Implementation: optional branch graph within low-gradient floodplain, splitting/rejoining across stable bars with conserved flow and compatible water elevations. Prevent absurd dense channel grids. Validate: thread connectivity and navigable main channel.

### T048

Effect: coastlines contain sandy beaches, rocky headlands, mud flats, cliffs and estuaries. Implementation: calculate coast distance, wave/wind exposure proxy, slope, lithology, river discharge and sediment. Select profiles by masks; vary beach width naturally, form deltas only where conditions support them. Avoid universal sand borders around rivers. Validate: multiple coast archetypes, connected sea, no coastline chunk seams.

### T049

Effect: species identifiable even at distance (oak broad crowns, spruce tapered spires, willow drooping branches, bamboo pole-like stems). Implementation: use metadata on the approved existing tree pack, with species ID, height, footprint, crown radius, leaf/log states, age class, habitat, rarity. Select original templates by their real tags. Import missing metadata by analyzing or reviewing actual geometry, not modifying it. New assets only if separately approved or absent and created under project rules. Validate: side by side renders, correct species/biome, no generic reskinned silhouettes.

### T050

Effect: trunks generally narrow upward; larger lower trunks support larger crowns. Implementation: preserve approved templates exactly; add metadata/QA for trunk profile, flag unnatural new variants. For future original assets only, use tapered centerline/radius, branching junctions and appropriate blocks/log axes. Do not mutate templates during placement. Validate: template block-state hashes pre/post integration agree except legal transform and explicitly permitted palette substitutions.

### T051

Effect: branches support distinct foliage masses, not arbitrary exposed sticks. Implementation: classify template architecture by species; prefer valid branch structure with appropriate wood axes and connections. For original future assets, use skeleton with tapered child branches then attach local foliage clusters; respect species (bamboo has no artificial large woody branches). Validate: aerial and ground views; no unsupported or awkward isolated protrusions.

### T052

Effect: non-identical trees and irregular outlines. Implementation: use approved asymmetric variants and choose orientation with stable hash. Allowed transforms must handle all state properties and avoid changing shapes; constrain orientation by wind or slope where appropriate. Avoid mirror/scale modifications without permission. Validate: same-species neighboring trees not obviously clones, and every placed variant equals its source geometry.

### T053

Effect: foliage reads as separate layered masses instead of featureless balls. Implementation: choose approved templates with coherent leaf groups around branch skeleton. For any new asset creation, union irregular ellipsoids/cluster masks then prune isolated leaves; ensure logs stay hidden from above where the species should cover them. Do not alter existing pack. Validate: canopy-volume and exposed-log diagnostics plus imagery.

### T054

Effect: realistic light patches and varied density. Implementation: choose sparse/dense template classes and vary crown overlap. New original templates may leave small intentional gaps, with leaf distance handling so leaves do not unexpectedly decay. Never punch random holes into approved assets. Validate: light/leaf integrity, species-appropriate canopy and no huge unintended bare spots.

### T055

Effect: trees stand firmly on realistic ground. Implementation: define template anchor and grounded footprint; sample ground at trunk and support roots, then select valid vertical offset (project owner permits sinking roughly 1–2 blocks when appropriate). Reject impossible slope/ledge placements or select naturally rooted variants; optional embedding should not generate hovering trunks or bury entire crowns. Preserve shape, avoid arbitrary foundation pillars; do not overwrite caves/structures. Validate: every accepted trunk root has support, including cross-chunk and steep terrain tests.

### T056

Effect: lifecycle from saplings and bushes to ancient giants. Implementation: classify existing variants by size/age metadata, assign age distribution per forest patch and disturbance. Make old-growth rare or concentrated in suitable groves, not uniform everywhere. Tree pack target is over 200 variants per wood type where feasible; audit actual pack counts and report gaps, never claim missing assets exist. Validate: age histograms by region and visually varied stands.

### T057

Effect: irregular canopy skyline. Implementation: select varied approved height templates conditioned on forest age, species, local exposure and competition. Keep nearby heights somewhat correlated, with occasional emergent trees. Do not stretch source geometries to generate variants. Validate: canopy-height variability and size distributions, preserve correct lowland/alpine contrasts.

### T058

Effect: handcrafted tree quality at procedural scale. Implementation: inspect the existing RTF-Tree-Generation-Enhanced repository, actual asset license, schemas, orientation, anchors and block-state mapping. Compile validated immutable templates by compatible version; precompute bounds/footprints/checksum. Weight choices by species, rarity, habitat and age; use efficient placement without parsing files per tree. Exclude unavailable mod blocks or use explicitly permitted mappings. Custom trees toggle off restores original tree features. Validate: manifest count, checksums, fixture render and deterministic placement.

### T059

Effect: natural continuous forest cover without trunk collisions. Implementation: hard minimum trunk/root spacing; softer canopy competition radius; permit selected leaf/leaf overlap and reject trunk/trunk or leaf/structure conflicts. Use globally deterministic anchor candidate ordering including neighboring cells before placement. Do not choose based on which chunk happened to generate first. Validate: coverage, spacing, cross-border order test and no logs cutting through inappropriate crowns.

### T060

Effect: species and tree forms correspond to climate, elevation, moisture, slope and wind exposure. Implementation: define suitability scores per species/age. Multiply climate, soil, region, slope, exposure and land use masks; normalize eligible choices; select flags for rare specialty trees (e.g. ornamental fence/glass/trapdoor designs only in intentional appropriate contexts, very low frequency). If none eligible, retain supported original flora rather than silently erasing biome vegetation. Validate: sample habitats and registry-dependent fallbacks.

### T061

Effect: emergent trees, canopy, understory, shrubs, herbs and litter make a forest three-dimensional. Implementation: separate feature passes and masks: primary crowns establish estimated shade/coverage, understory responds to it, then herb and understory ground cover. Define vertical strata by habitat, not fixed absolute y. Place with clearance checks and normal block update rules. Validate: cross sections and walking views reveal multiple layers without impossible overlaps.

### T062

Effect: stands of varying density and species. Implementation: low-frequency patch fields plus stable anchors. Combine suitability, climate, disturbance and regional grouping; avoid uniformly random placements. Species and age may share patch IDs to produce coherent groves. Validate: density variance by neighborhood and readable forest texture from aerial view.

### T063

Effect: pockets of light and scenic contrast. Implementation: generate a sparse clearing field using coherent masks, with variable sizes and shapes; reduce tree density rather than hard-cutting circular holes. Make some clearings correspond to wetness, rock, disturbance or meadows. Keep them sparse in rainforest. Validate: open ground is accessible, soft edges and no obvious identical circles.

### T064

Effect: forest transitions naturally to open land. Implementation: compute forest suitability gradient or distance to stand edge; lower density and select shorter/lighter crowns near edge, increase shrubs/herbs, blend widths controlled by biome and scale. Honor biome IDs while varying features, not forcing a replacement. Validate: density transects and no straight walls of trees.

### T065

Effect: ground-level richness beneath and around larger trees. Implementation: evaluate canopy cover/estimated light, moisture, soil and clearance; use smaller tree/bush templates and shade-appropriate flora. Prefer native/modded plants by tags; avoid decorating all open biomes with forest shrubs. Validate: shaded and sunny understory differences and traversability.

### T066

Effect: realistic natural deadwood on forest floor. Implementation: approved fallen-log schematics or original habitat-specific deadwood assets; choose lengths/orientation based on slope/stand/environment, sample support along full footprint and water intersection. Place in suitable age/disturbance patches, prevent floating horizontal logs and literal all-downhill uniformity. Validate: grounding at multiple points and rarity/spacing.

### T067

Effect: old forests and disturbance zones contain snags. Implementation: select naturally shaped dead/stag templates, separate rarity by forest age/health, include occasional lightning/fire history as static visual context without simulation of destructive events. Exclude from healthy young stands unless plausible. Validate: dead/live ratio and vertical silhouette.

### T068

Effect: mature forests have textured organic soil. Implementation: use canopy cover, moisture, species and decay proxy to choose podzol, rooted/coarse dirt, moss or native leaf-litter blocks. Form correlated small patches. Preserve existing mod soil/floor features where compatible; avoid replacing all grass uniformly. Validate: forest floor visually differentiated from surrounding meadow and other forest types.

### T069

Effect: fungi occur in shade and moisture. Implementation: filter by biome/mod mushroom tags, light requirements where applicable, damp ground, nearby deadwood and suitable substrate. Use clustered features with density caps, preserve biome restrictions. Validate: no mushrooms everywhere and placement remains valid after lighting/updates.

### T070

Effect: natural flower fields and species groups. Implementation: generate colony anchors with variable radius and species selection by climate/native profile; plant within kernel and microhabitat. Layer a few compatible species in edge/mixed meadow zones. Avoid one-block rainbow scatter and flowers on unsuitable substrates. Validate: colony size and species composition per biome.

### T071

Effect: visible rock fragments and interesting landscape scale. Implementation: place original or licensed rock shapes conditioned on exposed bedrock, talus, streams, glacial history and local geology. Ground/embed footprint, size distribution from small debris to rare house-size rocks, no uniform spherical noise dots. Validate: boulders match neighboring rock class and have stable support.

### T072

Effect: uneven-aged forest shaped by past events. Implementation: static seeded patch history (regrowth, windthrow, landslide, natural clearings) drives age, deadwood and canopy cover; use masks consistent with slope/exposure. Avoid live fire spread, gratuitous destruction or permanent gameplay changes. Validate: recognizable pockets of regrowth and intact older forest, not repeated identical rings.

### T073

Effect: biomes differ in landform, color and ecology, not only grass tint. Implementation: create data-driven environment profiles mapping biome IDs/tags to allowed terrain families, climate ranges, soil/rock palettes, hydrology, canopy and native vegetation. Keep separation between registry biome and visual profile; allow mod-specific overrides and fallback. Validate: a comparison sheet for every supported biome family, not one example per mod.

### T074

Effect: coherent giant biomes compatible with giant landscapes. Implementation: scale low-frequency climate/region fields with horizontal scale, preserve local subregions and transitions. Weight climate instead of independently assigning per-chunk categories. Keep village/spawn availability considered. Validate: measure connected biome component area and traverse across biome centers at each scale.

### T075

Effect: subtle transitions between forests, mountains, deserts and wetlands. Implementation: evaluate continuous ecological suitability or boundary distance; blend decoration/material probabilities over configurable width. A registry biome at a position remains discrete unless platform supports smooth blending; don't pretend arbitrary blending of biome IDs is possible. Preserve vanilla climate tint and feature ownership. Validate: transects across boundaries, no sudden geometric edges.

### T076

Effect: forest at low/mid elevations, alpine meadows and rock higher up. Implementation: adjust local temperature via normalized elevation/lapse proxy and exposure, then choose vegetation and snow. Use world-scale model rather than a literal Earth lapse rate per Minecraft block unless calibrated; otherwise 4096-block mountains become unrealistically frozen. Validate: relative zones at all scale presets and warm/cold climates.

### T077

Effect: snow starts gradually and reaches more continuous coverage near high peaks. Implementation: compute local snow probability from temperature, snow climate, altitude, moisture and drift; blend through transition band with coherent patches rather than one horizontal line. Preserve tree line lower than extreme snow where suitable. Validate: snowline varies across aspects/regions, no grass/snow checkerboard.

### T078

Effect: snow settles on suitable ledges and slopes, with exposed steep faces visible. Implementation: snow retention = climate potential * slopeRetention * shelter/deposition, with bounded exception for perched ledges. Use actual topmost valid surface and appropriate snow layer/block semantics. Avoid coating exposed vertical cliffs. Validate: compare steep cliffs vs nearby sheltered shelf and ensure valid block placement.

### T079

Effect: exposed and sheltered slopes differ in snow and vegetation. Implementation: use downhill normal/aspect dot wind and a configured sun direction or latitude proxy, with slope relevance and regional climate. Avoid hardcoded northern-hemisphere realism claims if world has no latitude model. Important: not actual live lighting simulation; static ecological proxy. Validate: opposite mountain faces differ plausibly at similar height.

### T080

Effect: sheltered valleys remain wetter or warmer/cooler than adjacent ridges. Implementation: derive local moisture/temperature offsets from topographic wetness, concavity, elevation, exposure and proximity to water. Clamp so local variation does not erase regional biome identity. Validate: local valley/ridge profiles and smooth boundaries.

### T081

Effect: mountain windward side wetter, lee side drier. Implementation: at coarse region scale sweep moisture transport along prevailing wind; uplift increases rain, intervening terrain removes moisture, evaporation/coast replenishes. Use consistent boundary initialization/overlap or broad analytic approximation with finite upwind sampling. Avoid horizontal tile artifacts and unjustified deserts. Validate: downwind moisture profile over major ranges.

### T082

Effect: each biome has varied glades, rocky sectors, marshes and groves. Implementation: nested coarse patch masks define habitat/terrain variants inside native biome profile; preserve regional character and registry identity. Vary species and cover within valid tag rules; avoid homogeneous or every-feature mosaics. Validate: several distinctive subregions in a large biome, measurable diversity.

### T083

Effect: immense smooth deserts with coherent dune orientation. Implementation: use elongated anisotropic wave fields combined with local dune family (linear, crescentic, star-like where winds differ), variable wavelength/height and inter-dune flats. Use asymmetric windward/leeward profiles, mineral patches tied to sand cover. Do not mix random bright blocks across every dune. Validate: aerial pattern and slope profiles; dunes show connected shapes at large scale.

### T084

Effect: underground geology/habitats reflect surface region and depth. Implementation: design 3D cave density/carver profiles for limestone chambers, lava tubes, canyon caverns, lush caves and existing biome systems. Use lithology, groundwater, depth, temperature, cave biome tags and structural constraints; maintain ore, aquifer and feature integration, avoid punching implausible surface holes. Validate: underground and cross-section tests, spawn, fluid containment and modded cave features.

### T085

Effect: memorable landmarks such as peaks, waterfalls, arches, ancient groves. Implementation: choose rare regional anchor candidates from existing landforms, rank salience by local prominence, contrast and uniqueness; allow terrain family to create suitable features rather than forcing a random landmark every chunk. Validate: major region contains meaningful focal points but not landmark overload.

### T086

Effect: major landform dominates while nearby detail supports it. Implementation: cap micro/meso noise amplitude relative to local relief and allocate rare events by importance; reduce decorative competition adjacent to visually dominant features. Validate: distance previews preserve dominant silhouette and are not equally noisy everywhere.

### T087

Effect: near features frame middle/distant landscape. Implementation: in suitable terrain plan patch edges, trees, boulders and clearings around valleys/ridges; preserve openings and allow naturally layered ridges behind. Avoid placing vegetation uniformly along every viewpoint. Validate: multiple walking-level images show foreground, midground and background without special camera editing.

### T088

Effect: rivers, roads and ridges visually guide exploration. Implementation: maintain continuous connected features, curved paths and ridge lines with clear readable direction; use material/vegetation edges to reinforce them. Validate: panoramas show visually trackable lines without artificial global straight lines.

### T089

Effect: quiet meadows, open snow or dunes contrast dense detail. Implementation: explicit low-detail/open-habitat masks and caps on accent coverage, rare landmarks and vegetation. Preserve vast clear areas where ecological profile supports it. Validate: terrain includes calm areas; dense features don't fill all playable land.

### T090

Effect: streams, paths and trees communicate immense mountains. Implementation: preserve ordinary feature sizes at higher terrain scale while adding rare large ecological/geological landmarks of appropriate size. Use foothills and smaller streams within giant regions. Validate: player-scale and aerial views at level 10 both read naturally.

### T091

Effect: mountains can be seen through valley openings, arches or forest edges. Implementation: derive high-point sightline potential from coarse height profiles; avoid fully occluding selected natural passes/clearings. Treat this as optional bounded enhancement, not exhaustive visibility search per chunk. Validate: a sample of natural vantage points offers unobstructed impressive views.

### T092

Effect: palettes feel coherent across landscapes. Implementation: curate regional material palette groups based on actual module texture colors/variation, including tint differences, avoid unrelated high-contrast accent blocks. Separate palette data from algorithms, support user/mod overrides. Validate: screens in vanilla resource pack and optional representative shader/resource pack, no reliance on client graphics to hide palette issues.

### T093

Effect: repeated related shapes with controlled variation. Implementation: terrain and vegetation anchor patterns combine correlated patches, spacing constraints, jitter, species/shape alternatives, and variable size. Avoid both grids and pure white-noise distribution. Validate: examine repeated motifs across large maps for obvious repeating tiles.

### T094

Effect: distinct mountains, volcanoes, cliffs and dunes recognizable in outline. Implementation: define terrain-family shape profiles and inspect elevation skyline before texture/feature changes. Preserve strong primary shapes through erosion and smoothing. Validate: silhouette-only render or heightmap profiles on reference seeds.

### T095

Effect: fine detail visible nearby while distant terrain retains large readable features. Implementation: scale field wavelengths and material patches by visual purpose; high-frequency effects contribute low amplitude and are filtered appropriately in LOD rendering. Do not modify actual saved blocks according to player distance. Validate: full-detail and compatible LOD views maintain consistent large shapes and colors.

### T096

Effect: explorers encounter new views as they round bends or crest hills. Implementation: preserve topographic concealment and natural openings; design pathways/river valleys with varied bends, passes and changing terrain families. Optional scenery score estimates route opportunities without selecting one scripted camera. Validate: walk recorded routes and capture multiple naturally revealed vistas.

### T097

Effect: settlements conform to hill/shore shapes. Implementation: expose reliable precomputed height/slope to existing structure placement; select suitable terrain and use footprint-local blending or existing terrain adaptation hooks, not massive global flattening. Validate: inspect structures on slopes, rivers and plains; preserve structure placement validity.

### T098

Effect: no floating floors, awkward stilts or subterranean entrances. Implementation: read actual template foundation footprint and terrain-adaptation capabilities, extend appropriate foundations to valid support and blend local soil where approved. Protect buried rooms and water-sensitive features. Validate: every structural base has expected support or intentionally engineered stilts, entries accessible.

### T099

Effect: settlements use locally appropriate forms and materials. Implementation: only for original/authorized structures and supported biome pools, define regional template families with data-driven tag rules; let modded packs provide their own styles. Avoid copying specific proprietary or community builds without permission. Validate: architecture varies by region and required blocks resolve.

### T100

Effect: buildings feel designed through varied adjoining volumes. Implementation: if generating original structure templates, compose main volume and secondary wings/towers at compatible junctions, footprints and heights; preserve clearance and interiors. Use curated template pools for deterministic variety. Validate: screenshots and structural connection checks; no collision/roof intersections.

### T101

Effect: walls have readable recesses and projections. Implementation: author or select templates with recessed windows, beams and trim where design supports them; ensure block state orientation, collisions and navigability. Avoid algorithmically decorating other mods' buildings without permission/config. Validate: facade and interior walkability.

### T102

Effect: regional buildings display appropriate roof pitch, outline and size. Implementation: use roof profile variants (gable, hip, flat, etc.) tied to approved style and climate, rotations correct; snow/water runoff compatibility through block rules. Validate: roofs enclose required spaces and complement surrounding scenery.

### T103

Effect: roads connect settlements logically and follow contours. Implementation: optional regional graph, connect centers with cost-weighted pathfinding (slope, river crossing, biome, obstacles); use bounded A*/coarse routing and smooth local paths. Coordinate with actual village paths/templates; bridges at viable crossings. Never force roads through buildings or drain rivers. Validate: connectivity, slope cost and no cross-chunk discontinuity.

### T104

Effect: trampled ground follows use. Implementation: distance-to-road/settlement activity masks, coherent path/gravel/dirt transitions, sparse vegetation on margins; valid walkable surface. Preserve path ownership, do not remove native features outside path. Validate: visual gradient and traversal, no random dirt confetti.

### T105

Effect: farms on suitable land, ports on water, housing near roads. Implementation: score candidate footprints for slope, water access, climate and connectivity, optional zoning for original structures; respect vanilla/mod spacing and exclusions. Avoid monopolizing generation. Validate: settlement layout, accessibility and structure mod compatibility.

### T106

Effect: places have implied history. Implementation: use rare original/authorized ruin or abandoned-site templates, contextual rock/vegetation/debris masks and coherent nearby features; deterministic rarity and loot balance with existing systems. Do not copy published maps or add arbitrary lore text. Validate: context, no excessive structure density, gameplay loot consistent.

### T107

Effect: ruins appear reclaimed by vegetation. Implementation: age/abandonment metadata on owned templates enables moss, vines and suitable flora in bounded positions, respecting exposed surfaces, support and access. Roots may be preauthored features; never overwrite player structures or externally owned templates automatically. Validate: overgrowth makes sense and does not obstruct mandatory entrances/chests.

### T108

Effect: objects imply activity rather than gratuitous clutter. Implementation: use template markers and data-driven contextual decoration pools (farm equipment, fences, jetties, etc.) only at appropriate settlements/structures. Resolve modded blocks and placement states. Validate: purpose, spacing, collision and access checks.

### T109

Effect: landscape opens or blocks daylight naturally. Implementation: shape cave mouths, canopy gaps, ravines and cliff shelters; use valid normal chunk lighting/heightmaps. Do not manually spoof skylight or leave invalid light arrays. Validate: vanilla lighting at daytime and during reload, no black chunk artifacts.

### T110

Effect: mottled light in forests. Implementation: choose leaf canopy density/gaps and overlapping approved templates per ecology; retain valid leaf block states and natural light propagation. Shader shadows are optional. Validate: daylight screenshots and ground light distribution without unsafe spawn assumptions.

### T111

Effect: distant scenery is visually softened. Implementation: generation cannot guarantee client fog; build coherent silhouettes with depth layering, document compatible shader fog and client settings optional. Validate: baseline vanilla and supported renderer/shader comparisons; mark client-dependent.

### T112

Effect: rays through mist, foliage and clouds. Implementation: provide canopy apertures and valley shapes that support it; leave actual effect to compatible shader pack; avoid depending on specific renderer hooks. Validate: optional shader-on scene and functional shader-off baseline.

### T113

Effect: lakes reflect surroundings when supported. Implementation: coherent surface water levels and uncluttered lake areas; shader handles reflections, no fake reflective blocks. Validate: connected surfaces, normal fluids and optional renderer screenshots.

### T114

Effect: smooth perceived depth. Implementation: geometry and material choices stand alone; use supported optional shader settings for soft shadows, not modified block lighting. Validate: crisp appearance without shader and enhanced appearance when supported.

### T115

Effect: contact shading highlights crevices and depth. Implementation: create believable recesses and support contacts; rely on vanilla/client AO or shader implementation. Do not bake dark blocks at every seam to imitate AO. Validate: compare shader/vanilla screenshots; no excessive dark speckle.

### T116

Effect: warm sun contrasts shaded cool rock and forests. Implementation: choose balanced regional palette under normal lighting; optional shader config suggestions only. Avoid forcing altered time or unnatural block color as a substitute. Validate: material readability across daytime/sunset and resource pack settings.

### T117

Effect: occasional luminous berries/fungi add atmosphere. Implementation: use native luminous flora/blocks where biome, substrate and light requirements permit; sparse cave or fantasy profiles; do not add arbitrary hidden light blocks throughout wilderness. Validate: actual gameplay light, generation rules and peaceful/normal behavior.

### T118

Effect: rain, snow and mist complement different climate zones. Implementation: use correct biome temperature/precipitation rules in the supported platform, preserving other seasonal/weather mods. Document client visual dependencies; do not override global weather simulation by default. Validate: rain/snow behavior and compatibility test where weather mods exist.

### T119

Effect: world stays attractive under different lighting. Implementation: create geometry/palette contrast independent of sun angle. Capture test viewpoints at noon, low sun and optionally night, no forced game-time modifications for players. Validate: repeated evidence across times without relying on cinematic-only settings.

### T120

Effect: immense mountains are visible far away. Implementation: preserve dimension height, chunk serialization, heightmaps and normal terrain query contracts; test separately with Distant Horizons and Voxy/Voxygen, optional SeedGen, supported versions only. Do not implement a competing LOD renderer in RTF or claim external mods support custom height without testing. Validate: compare distant terrain silhouettes to full chunks, no seams, missing sections, crashes or false claims.

### T121

Shift sample coordinates using smooth vector fields to remove regular noise patterns. Use independently salted x/z channels, amplitude below the feature wavelength and consistent world coordinates. Protect river/climate topology by using the same coordinate system or explicit inverse mapping. Test for foldover/artifacts and preserve regional seams.

### T122

Define independent landform profiles (rolling, alpine, karst, volcanic, fluvial, desert, plateau, coast), with soft climate/geological boundaries. Normalize weights; use explicit dominance for rare distinct silhouettes. Blend height and relevant fields consistently. Test all pairwise common borders and fallback when no profile matches.

### T123

Construct a rare shield, stratovolcano or eroded volcanic family with original profiles, crater/caldera, optional crater lake, radial drainage and coherent volcanic rock/lava-flow deposits. Use bounded 3D features for lava tubes. Lava and fluid interactions must use actual engine rules and appropriate spawn exclusions. No uniform giant cone every few chunks. Validate relative relief at scale levels and safe playable approaches.

### T124

In suitable limestone-like lithology, use connected sinkholes, dolines, steep residual hills and subterranean voids. Classify drainage sinks and cave connectivity rather than treating every hole as a lake or flooding it. Preserve stable surface and structure exclusions. Validate openings, underground routes and water consistency.

### T125

Create resistant plateau tops, branching incisions and tiered cliff layers. Main canyon width follows regional flow and scale; tributary gullies narrower. Terracotta horizons must remain continuous. Validate from far LOD, canyon floor and cross sections.

### T126

Scale vertical relief, region widths and hydrology separately; preserve local tree/grass and block-scale details. Map all terrain outputs into legal dimension min/max with roof margin. At high levels increase regional computation spacing or hierarchical tile range instead of 16x per-chunk samples. Validate height budget and actual terrain distributions across all ten presets.

### T127

Compute inexpensive 2D fields for most terrain, use localized 3D density modifiers for cliff overhangs, caves, arches and rock towers. Limit 3D sampling to relevant y ranges and use actual density interpolation/caching contracts. Test discontinuities, performance and rendering.

### T128

Estimate runoff from rainfall/evaporation/infiltration profiles, scale water flux with contributing area, and distinguish intermittent desert streams from humid permanent rivers. Do not create fluid changes at runtime unless explicitly designed. Verify drainage and regional wet/dry differences.

### T129

Use low elevation relative to water surface, shallow slope and wetness to form marshes, swamp channels, oxbows and sediment flats. Vary wetland flora by biome and water depth. Prevent uniform muddy border around all rivers and avoid destroying native swamps. Validate stable water and player traversal.

### T130

Model topsoil/organic cover, subsoil, weathered bedrock, intact rock with a depth budget; sample lithology and erosion consistently down the column. Preserve bedrock, ores and fluids; do not apply surface palettes to every subterranean block. Validate vertical sections and ore distribution.

### T131

Use deterministic anchor competition with variable exclusion radius and canopy allowance; choose successful candidates in stable priority order over a finite influence neighborhood. Avoid global mutable Poisson state. Validate chunk-order independence, hard trunk spacing and acceptable canopy overlap.

### T132

Use separate species distribution, canopy coverage, density, age and ground flora parameters. Diversity can be quantified by Shannon index H=−sum(p*ln(p)), but compare to species-appropriate targets, not maximize blindly. Validate both monoculture-specific habitats and mixed forests.

### T133

Analyze entire solid footprint relative to ground, acceptable slope, water, free air and structure reserves. Use allowed embedding and reject impossible locations. Account for tree bounds crossing chunks without direct unsafe neighbor writes; use platform-supported placement facilities or deterministic per-chunk clipping with shared anchor. Validate supports and no duplicate/truncated shapes.

### T134

Create tool/report with actual species/age counts, bounding boxes, anchors, unsupported states, license provenance, preview fixture, exposed-log and connectivity diagnostics. Preserve templates (owner's existing tree pack as-is), report gaps separately. Validate with checksum manifest and original-vs-placed geometry.

### T135

Resolve tags, biome IDs and block states on data/registry reload at appropriate stage; filter absent optional IDs, report unknowns. Use stable adapters per loader/version; no direct linkage to optional classes when absent. Validate clean startup under absent, present and incompatible versions.

### T136

Track ownership of tree, vegetation, structure and terrain features per biome/profile. When custom trees enabled, replace only recognized target tree features, not every configured biome feature; keep original feature path when custom profile unavailable. Prevent double generation. Validate native feature counts and custom on/off.

### T137

Derive decisions in absolute coordinates and shared regional data. Use halos whose width covers every contributing filter/feature and canonical core ownership. Compare separately generated neighbors in multiple generation orders. No independent per-chunk random seeds for continuous terrain.

### T138

Cache immutable bounded data keyed by seed/dimension/config/algorithm version/region indices. Use thread-safe single-flight computation or equivalent, eviction and failure handling; no deadlocks via recursive region loads. Measure memory and cache hit rate. Validate with concurrent generation and forced eviction.

### T139

Low quality setting may reduce erosion iterations, sample resolution or cosmetic density, but world-affecting quality is fixed per world. Do not change terrain dynamically based on TPS. Define explicit generator version and config migration. Validate equal seeds/configs and no unexplained terrain changes on load.

### T140

Curate original real-world reference photos and permitted Minecraft examples per landform. Extract shape, slope, material, water and ecology criteria rather than copying a specific map. Produce generated debug atlas and compare to design criteria. No AI-generated images passed as game screenshots.

### T141

Generate bounded debug preview regions for a fixed list of seeds, compute elevation, slope, water, forest and landmark metrics, automatically select representative and pathological locations. Do not cherry-pick only flattering views. Save seed and coordinates for replication.

### T142

Store terrain, geology, hydrology, ecosystem and palette definitions as reloadable/validated data where architecture supports it. Version schema, document defaults and fallback, safe overrides and ranges. World-affecting config should be pinned per world, not silently hot-reloaded.

### T143

Changing terrain algorithms can produce borders with existing chunks. Preserve prior generator version/config when possible, otherwise require explicit new world or documented migration. Never regenerate existing player builds silently. Test old-world loading and new chunk generation separately.

### T144

Compile all target branches, run determinism and invariant tests, runtime smoke/playtest, compatibility scenarios and visual review. Do not release on green compilation alone. Record FAIL/BLOCKED/NOT RUN independently and provide exact tested JAR commit hashes.
