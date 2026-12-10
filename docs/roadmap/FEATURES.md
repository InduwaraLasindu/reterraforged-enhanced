# 210 ideas for ReTerraForged Enhanced

Every row describes what a player, server owner or pack creator would gain. Open its number for the implementation
steps and a check that proves it works. These ideas are planned across three waves.

## How the plan becomes a release

```mermaid
flowchart TD
    A["Wave 1 · Compatibility, fixes and easier controls"] --> B["Wave 2 · Better terrain and more customization"]
    B --> C["Wave 3 · Larger world systems and visuals"]
    A --> D["Test seeds, presets, speed and other mods"]
    B --> D
    C --> D
    D --> E["Build for 26.x and 1.21.11"]
    E --> F["Backport to 1.21.1 when feasible"]
```

Build related changes in small batches. A player should be able to tell what improved, test that change and keep their
existing world behavior. [Read the full roadmap and version matrix](README.md).

## Continents, landforms and coastlines

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [TER-01](01-terrain.md#ter-01-tectonic-mountain-belts) | Tectonic mountain belts | Make major ranges form long connected chains with foothills. |
| [TER-02](01-terrain.md#ter-02-elevation-band-terrain-profiles) | Elevation-band terrain profiles | Give lowlands, foothills and peaks distinct roughness without hard steps. |
| [TER-03](01-terrain.md#ter-03-folded-ridge-valleys) | Folded ridge valleys | Create parallel ridges with intervening valleys in a dedicated mountain family. |
| [TER-04](01-terrain.md#ter-04-weathered-mountain-shoulders) | Weathered mountain shoulders | Round mid-elevation mountain faces while keeping distinct summits. |
| [TER-05](01-terrain.md#ter-05-table-mountains-and-mesas) | Table mountains and mesas | Generate flat-topped formations with readable cliff and talus bands. |
| [TER-06](01-terrain.md#ter-06-karst-surface-depressions) | Karst surface depressions | Place sinkholes and intermittent exposed limestone in eligible terrain. |
| [TER-07](01-terrain.md#ter-07-volcanic-caldera-landforms) | Volcanic caldera landforms | Make volcanoes with broad rims and nested crater floors. |
| [TER-08](01-terrain.md#ter-08-dune-fields) | Dune fields | Make coherent wind-shaped dunes in dry terrain. |
| [TER-09](01-terrain.md#ter-09-broad-alluvial-fans) | Broad alluvial fans | Shape foothill exits where steep valleys open onto plains. |
| [TER-10](01-terrain.md#ter-10-cliff-backed-fjords) | Cliff-backed fjords | Create narrow deep inlets with steep coastal relief. |
| [TER-11](01-terrain.md#ter-11-raised-marine-terraces) | Raised marine terraces | Form shelf-like steps above rocky shorelines. |
| [TER-12](01-terrain.md#ter-12-headlands-and-coves) | Headlands and coves | Break repetitive shorelines into headlands and sheltered bays. |
| [TER-13](01-terrain.md#ter-13-tidal-flats-and-mudflats) | Tidal flats and mudflats | Give shallow, sheltered coasts broad exposed flats. |
| [TER-14](01-terrain.md#ter-14-continental-shelf-width-presets) | Continental shelf width presets | Adjust how quickly shallow seas deepen beyond land. |
| [TER-15](01-terrain.md#ter-15-island-chain-orientation) | Island chain orientation | Lay out chains that feel related across ocean basins. |
| [TER-16](01-terrain.md#ter-16-atoll-generator) | Atoll generator | Provide reef rings with recognizable lagoons. |
| [TER-17](01-terrain.md#ter-17-mountain-pass-routing) | Mountain pass routing | Give contiguous ranges occasional low crossings. |
| [TER-18](01-terrain.md#ter-18-terrain-region-bias-presets) | Terrain region bias presets | Let pack authors steer where terrain families appear by climate and elevation. |
| [TER-19](01-terrain.md#ter-19-long-distance-coordinate-precision) | Long-distance coordinate precision | Keep very distant terrain visually consistent with nearby terrain. |
| [TER-20](01-terrain.md#ter-20-terrain-blending-at-family-borders) | Terrain blending at family borders | Remove abrupt shifts between high-contrast terrain families. |
| [TER-21](01-terrain.md#ter-21-landform-distribution-inspector) | Landform distribution inspector | Give creators a way to understand how often terrain families occur. |

## Rivers, lakes, oceans and wetlands

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [HYD-01](02-water.md#hyd-01-confluence-direction-correction) | Confluence direction correction | Fix upstream issue #47 where river currents meet head-on or reverse along a channel. |
| [HYD-02](02-water.md#hyd-02-flow-accumulation-and-hierarchy) | Flow accumulation and hierarchy | Make streams, tributaries and main rivers visibly distinct. |
| [HYD-03](02-water.md#hyd-03-waterfall-lips-and-plunge-pools) | Waterfall lips and plunge pools | Make steep river drops read as intentional waterfalls. |
| [HYD-04](02-water.md#hyd-04-lake-spillway-routing) | Lake spillway routing | Give lakes outlets that follow the surrounding terrain. |
| [HYD-05](02-water.md#hyd-05-river-delta-distributaries) | River delta distributaries | Form branching mouths on low-gradient shores. |
| [HYD-06](02-water.md#hyd-06-oxbow-lake-cutoff) | Oxbow lake cutoff | Add crescent-shaped remnants beside winding lowland rivers. |
| [HYD-07](02-water.md#hyd-07-braided-gravel-channels) | Braided gravel channels | Give some wide valleys multiple shallow channels around bars. |
| [HYD-08](02-water.md#hyd-08-floodplain-zoning) | Floodplain zoning | Let river edges grade into grass, wet soil and drier land. |
| [HYD-09](02-water.md#hyd-09-spring-fed-headwaters) | Spring-fed headwaters | Make small upland streams begin at believable sources. |
| [HYD-10](02-water.md#hyd-10-estuary-biome-reach) | Estuary biome reach | Give broad tidal mouths a distinct transition from river to ocean. |
| [HYD-11](02-water.md#hyd-11-lake-depth-profiles) | Lake depth profiles | Allow shelves, deep basins and distinct small ponds. |
| [HYD-12](02-water.md#hyd-12-protected-tarns) | Protected tarns | Place small high-elevation lakes in glacial basins. |
| [HYD-13](02-water.md#hyd-13-wetland-connectivity-masks) | Wetland connectivity masks | Produce wider wetland networks without uncontrolled flooding. |
| [HYD-14](02-water.md#hyd-14-waterfall-set-piece-spacing) | Waterfall set-piece spacing | Let players tune how often visible falls appear. |
| [HYD-15](02-water.md#hyd-15-seasonal-stream-appearance) | Seasonal stream appearance | Give optional seasonal packs visual changes along bare riverbanks. |
| [HYD-16](02-water.md#hyd-16-flow-speed-controls-by-channel-order) | Flow speed controls by channel order | Make boat currents and small creeks tunable separately. |
| [HYD-17](02-water.md#hyd-17-current-inspection-overlay) | Current inspection overlay | Show where the water simulation thinks downstream is. |
| [HYD-18](02-water.md#hyd-18-ocean-trenches-and-abyssal-basins) | Ocean trenches and abyssal basins | Give deep ocean exploration larger terrain features. |
| [HYD-19](02-water.md#hyd-19-submerged-shoals-and-sandbars) | Submerged shoals and sandbars | Make shallow aquatic terrain more varied around deltas and islands. |
| [HYD-20](02-water.md#hyd-20-hydrology-profile-import) | Hydrology profile import | Let pack authors define reusable river and lake behavior. |
| [HYD-21](02-water.md#hyd-21-hydrology-regression-maps) | Hydrology regression maps | Make changes to water placement inspectable across revisions. |

## Climate, biomes and ecological transitions

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [BIO-01](03-climate.md#bio-01-altitude-snowline-profiles) | Altitude snowline profiles | Make snow onset respond gradually to latitude and elevation. |
| [BIO-02](03-climate.md#bio-02-orographic-rain-shadows) | Orographic rain shadows | Give dry valleys and wet windward slopes a coherent cause. |
| [BIO-03](03-climate.md#bio-03-latitude-climate-bands) | Latitude climate bands | Make seed-scale travel through climate belts predictable. |
| [BIO-04](03-climate.md#bio-04-climate-aware-biome-ecotones) | Climate-aware biome ecotones | Make forest, meadow and scrub transitions feel graduated. |
| [BIO-05](03-climate.md#bio-05-cloud-forest-bands) | Cloud forest bands | Create humid woodland on the middle slopes of tropical mountains. |
| [BIO-06](03-climate.md#bio-06-river-corridor-microclimates) | River corridor microclimates | Make banks support different plant communities from nearby upland. |
| [BIO-07](03-climate.md#bio-07-drought-pockets-and-rain-basins) | Drought pockets and rain basins | Give dales localized dry or wet character within the same climate zone. |
| [BIO-08](03-climate.md#bio-08-ocean-surface-temperature-map) | Ocean surface temperature map | Improve transitions between warm, temperate and cold ocean biomes. |
| [BIO-09](03-climate.md#bio-09-alpine-treeline-constraint) | Alpine treeline constraint | Make forests thin out before rocky summits. |
| [BIO-10](03-climate.md#bio-10-wetland-biome-suitability) | Wetland biome suitability | Make lowland swamps prefer suitable conditions without scarce-biome starvation. |
| [BIO-11](03-climate.md#bio-11-season-provider-api) | Season-provider API | Give compatible season mods one interface for cosmetic climate changes. |
| [BIO-12](03-climate.md#bio-12-modded-biome-abundance-inspector) | Modded biome abundance inspector | Show how much land each biome gets before a pack ships. |
| [BIO-13](03-climate.md#bio-13-biome-tag-based-climate-profiles) | Biome tag-based climate profiles | Let datapacks add climate preferences to biome groups. |
| [BIO-14](03-climate.md#bio-14-vertical-biome-continuity) | Vertical biome continuity | Reduce abrupt mismatches between cave, cliff and surface climate. |
| [BIO-15](03-climate.md#bio-15-continental-interior-aridity) | Continental interior aridity | Make broad inland areas dry when far from ocean moisture. |
| [BIO-16](03-climate.md#bio-16-forest-succession-regions) | Forest succession regions | Give forests seeded variation in age and canopy composition. |
| [BIO-17](03-climate.md#bio-17-meadow-suitability-on-slopes) | Meadow suitability on slopes | Place meadows on sunny moderate slopes with coherent borders. |
| [BIO-18](03-climate.md#bio-18-desert-oasis-pockets) | Desert oasis pockets | Create sparse wet refuges without converting entire deserts. |
| [BIO-19](03-climate.md#bio-19-biome-palette-override-groups) | Biome palette override groups | Make biome colors tunable for themed presets and accessibility. |
| [BIO-20](03-climate.md#bio-20-spawning-climate-limits-by-preset) | Spawning climate limits by preset | Offer creators safe biome selection ranges for a new world's start. |
| [BIO-21](03-climate.md#bio-21-cross-version-biome-availability-report) | Cross-version biome availability report | Reveal where a planned biome is missing on a supported line. |

## Surface materials, vegetation and visual detail

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [SUR-01](04-surface.md#sur-01-slope-dependent-rock-textures) | Slope-dependent rock textures | Make steep faces show coherent bands of stone, scree and soil. |
| [SUR-02](04-surface.md#sur-02-geology-region-palettes) | Geology region palettes | Make granite, andesite and other rock types vary across broad regions. |
| [SUR-03](04-surface.md#sur-03-sediment-layers-near-water) | Sediment layers near water | Expose thin clay, sand or gravel deposits where rivers slow down. |
| [SUR-04](04-surface.md#sur-04-rockfall-and-talus-fans) | Rockfall and talus fans | Give cliff bases believable scree deposits. |
| [SUR-05](04-surface.md#sur-05-exposed-glacier-polish) | Exposed glacier polish | Create smooth rock bands and sparse boulders in glaciated terrain. |
| [SUR-06](04-surface.md#sur-06-snow-drift-shapes) | Snow drift shapes | Make snow naturally pile on leeward sides. |
| [SUR-07](04-surface.md#sur-07-seasonal-ground-tint) | Seasonal ground tint | Make forests and grass display resource-pack-friendly seasonal shades. |
| [SUR-08](04-surface.md#sur-08-arid-surface-crusts) | Arid surface crusts | Add salt or dry-earth visual variation to exposed flats. |
| [SUR-09](04-surface.md#sur-09-leaf-litter-gradients) | Leaf litter gradients | Make ground cover concentrate under favored trees and forest edges. |
| [SUR-10](04-surface.md#sur-10-flower-succession-bands) | Flower succession bands | Create patches of flowers that follow elevation and biome transitions. |
| [SUR-11](04-surface.md#sur-11-mixed-age-tree-templates) | Mixed-age tree templates | Make forests contain distinct saplings, young trees and old trees. |
| [SUR-12](04-surface.md#sur-12-deadwood-and-snags) | Deadwood and snags | Add fallen logs and standing dead trees at sensible densities. |
| [SUR-13](04-surface.md#sur-13-wind-shaped-treeline-trees) | Wind-shaped treeline trees | Give exposed highland trees a windward lean and sparse crowns. |
| [SUR-14](04-surface.md#sur-14-riparian-vegetation-strips) | Riparian vegetation strips | Add coherent willow, reeds and shrubs along banks. |
| [SUR-15](04-surface.md#sur-15-coastal-strand-vegetation) | Coastal strand vegetation | Make beaches lead into low shrubs, marram or coastal grasses. |
| [SUR-16](04-surface.md#sur-16-caldera-and-lava-edge-palettes) | Caldera and lava-edge palettes | Give active-looking crater rims ash, cinders and cracked ground. |
| [SUR-17](04-surface.md#sur-17-cascading-root-clusters) | Cascading root clusters | Add visible roots under selected trees near cutbanks. |
| [SUR-18](04-surface.md#sur-18-boulder-fields-with-size-bands) | Boulder fields with size bands | Scatter natural rock clusters without flat grids. |
| [SUR-19](04-surface.md#sur-19-geology-and-vegetation-datapack-presets) | Geology and vegetation datapack presets | Let pack authors share palettes and feature pools independently. |
| [SUR-20](04-surface.md#sur-20-dappled-forest-habitat-integration) | Dappled Forest habitat integration | Preserve poplar, shrubs and native ground features on 26.3 and later. |
| [SUR-21](04-surface.md#sur-21-surface-and-vegetation-diagnostics) | Surface and vegetation diagnostics | Explain why a block or plant was chosen. |

## Caves, aquifers and underground exploration

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [CAV-01](05-caves.md#cav-01-depth-specific-cave-families) | Depth-specific cave families | Make the underground feel different as players descend. |
| [CAV-02](05-caves.md#cav-02-large-cavern-chambers) | Large cavern chambers | Add occasional halls with recognizable ceilings and voids. |
| [CAV-03](05-caves.md#cav-03-passage-connectivity-bias) | Passage connectivity bias | Create cave systems that link more reliably over long distances. |
| [CAV-04](05-caves.md#cav-04-vertical-shafts-and-skylights) | Vertical shafts and skylights | Make well-placed vertical entrances connect surface and caves. |
| [CAV-05](05-caves.md#cav-05-karst-drainage-connections) | Karst drainage connections | Link terrain sinkholes to nearby dry galleries where practical. |
| [CAV-06](05-caves.md#cav-06-aquifer-pressure-bands) | Aquifer pressure bands | Make underground water bodies feel stratified by geology and elevation. |
| [CAV-07](05-caves.md#cav-07-subterranean-rivers) | Subterranean rivers | Add long watercourses through deep chambers. |
| [CAV-08](05-caves.md#cav-08-lava-lake-shoreline-control) | Lava lake shoreline control | Give pack authors finer control over deep lava pool edges. |
| [CAV-09](05-caves.md#cav-09-lush-cave-surface-relationships) | Lush cave surface relationships | Let lush cavities favor appropriate moisture and canopy overhead. |
| [CAV-10](05-caves.md#cav-10-dripstone-and-column-habitats) | Dripstone and column habitats | Make dripstone formations respond to roof height and drip availability. |
| [CAV-11](05-caves.md#cav-11-deep-freeze-native-ice-caves) | Deep Freeze native ice caves | Make 26.4 ice-cave content reachable alongside Enhanced terrain. |
| [CAV-12](05-caves.md#cav-12-frozen-underground-lake-profiles) | Frozen underground lake profiles | Create thin-ice shelves and exposed water pockets in cold caves. |
| [CAV-13](05-caves.md#cav-13-geology-driven-ore-equivalence) | Geology-driven ore equivalence | Keep ores available when presets swap host stone. |
| [CAV-14](05-caves.md#cav-14-deep-bedrock-integrity-checks) | Deep bedrock integrity checks | Catch holes beneath steep surface and modded cave biome boundaries. |
| [CAV-15](05-caves.md#cav-15-cave-entrances-preview-layer) | Cave entrances preview layer | Help players spot likely entrances before world creation. |
| [CAV-16](05-caves.md#cav-16-vertical-section-preview) | Vertical section preview | Let users inspect cave shapes and fluid levels along a line. |
| [CAV-17](05-caves.md#cav-17-cave-biome-rarity-caps) | Cave biome rarity caps | Keep rare underground biomes discoverable without letting one dominate. |
| [CAV-18](05-caves.md#cav-18-underground-structure-clearance) | Underground structure clearance | Reduce structures intersecting large unplanned voids. |
| [CAV-19](05-caves.md#cav-19-subterranean-decoration-budgets) | Subterranean decoration budgets | Make costly cave decorations predictable on servers. |
| [CAV-20](05-caves.md#cav-20-cave-dimension-opt-in) | Cave dimension opt-in | Allow compatible custom dimensions to use the cave profiles on demand. |
| [CAV-21](05-caves.md#cav-21-cave-regression-atlas) | Cave regression atlas | Make underground regressions visible before a release. |

## Structures, spawning and exploration

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [EXP-01](06-exploration.md#exp-01-biome-spawn-point-compatibility) | Biome Spawn Point compatibility | Let compatible spawn-selection mods guide the first spawn on worlds using Enhanced. |
| [EXP-02](06-exploration.md#exp-02-mineshafts-below-sea-level-rivers) | Mineshafts below sea-level rivers | Allow sufficiently deep mineshafts under river beds. |
| [EXP-03](06-exploration.md#exp-03-structure-slope-thresholds-by-type) | Structure slope thresholds by type | Let outposts, camps and villages use different terrain restrictions. |
| [EXP-04](06-exploration.md#exp-04-village-terrain-adaptation) | Village terrain adaptation | Reduce unsupported houses and awkward path connections. |
| [EXP-05](06-exploration.md#exp-05-mountain-outpost-placements) | Mountain outpost placements | Provide exploration rewards on high ridges using safe structures. |
| [EXP-06](06-exploration.md#exp-06-river-bridges) | River bridges | Connect paths or trails across crossings in selected settlements. |
| [EXP-07](06-exploration.md#exp-07-geology-landmarks) | Geology landmarks | Add recognizable rock towers and arches at navigational scales. |
| [EXP-08](06-exploration.md#exp-08-remote-shelters) | Remote shelters | Give travelers occasional small shelters outside villages. |
| [EXP-09](06-exploration.md#exp-09-ancient-roads) | Ancient roads | Make some point-of-interest clusters feel connected. |
| [EXP-10](06-exploration.md#exp-10-terrain-aware-wayfinding-maps) | Terrain-aware wayfinding maps | Show topographic clues on optional explorer map variants. |
| [EXP-11](06-exploration.md#exp-11-trail-marker-datapack) | Trail marker datapack | Let pack authors add optional navigation cues. |
| [EXP-12](06-exploration.md#exp-12-spawn-shortlist-preview) | Spawn shortlist preview | Show players several legitimate start candidates with tradeoffs. |
| [EXP-13](06-exploration.md#exp-13-spawn-safety-envelope) | Spawn safety envelope | Avoid starts on ice cracks, high cliffs, deep water or cramped terrain. |
| [EXP-14](06-exploration.md#exp-14-later-players-spawn-policy) | Later players' spawn policy | Let server owners choose between shared world spawn and region starts for new players. |
| [EXP-15](06-exploration.md#exp-15-structure-region-quotas) | Structure region quotas | Keep rare structures from clustering too heavily or becoming absent. |
| [EXP-16](06-exploration.md#exp-16-structure-collision-previews) | Structure collision previews | Show creators where large proposed structures might overlap. |
| [EXP-17](06-exploration.md#exp-17-structure-exclusion-zones) | Structure exclusion zones | Let pack designers protect spawn hubs or scenic landmarks. |
| [EXP-18](06-exploration.md#exp-18-bounded-structure-locate-queries) | Bounded structure locate queries | Keep large searches responsive across Enhanced terrain. |
| [EXP-19](06-exploration.md#exp-19-explorer-coordinate-links) | Explorer coordinate links | Let players copy or visually identify notable locations in reports. |
| [EXP-20](06-exploration.md#exp-20-cross-version-structure-fixtures) | Cross-version structure fixtures | Detect lost structure types when Minecraft changes registries. |
| [EXP-21](06-exploration.md#exp-21-travel-profile-presets) | Travel profile presets | Offer named exploration pacing for survival and long-distance play. |

## Preset editing, accessibility and datapacks

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [UI-01](07-presets.md#ui-01-undo-and-redo-history) | Undo and redo history | Let users experiment with sliders and restore earlier settings quickly. |
| [UI-02](07-presets.md#ui-02-editable-numeric-inputs) | Editable numeric inputs | Allow exact values for settings currently tuned through sliders. |
| [UI-03](07-presets.md#ui-03-preset-comparison-inspector) | Preset comparison inspector | Explain what changed between any two saved presets. |
| [UI-04](07-presets.md#ui-04-versioned-preset-history) | Versioned preset history | Let creators review and recover previous edits. |
| [UI-05](07-presets.md#ui-05-autosaved-recovery-drafts) | Autosaved recovery drafts | Recover settings after a crash or unexpected quit. |
| [UI-06](07-presets.md#ui-06-preset-tags-and-collections) | Preset tags and collections | Make large libraries easier to browse. |
| [UI-07](07-presets.md#ui-07-preset-favorite-and-recent-views) | Preset favorite and recent views | Make everyday presets easy to reopen. |
| [UI-08](07-presets.md#ui-08-advanced-setting-visibility) | Advanced setting visibility | Keep the basic editor usable for new players. |
| [UI-09](07-presets.md#ui-09-setting-dependency-hints) | Setting dependency hints | Explain why an option is unavailable or has limited effect. |
| [UI-10](07-presets.md#ui-10-accessible-tab-and-focus-routing) | Accessible tab and focus routing | Make the editor fully operable with keyboards and narration. |
| [UI-11](07-presets.md#ui-11-controller-friendly-preset-controls) | Controller-friendly preset controls | Make precise preset editing usable with controller navigation. |
| [UI-12](07-presets.md#ui-12-preset-localization-audit) | Preset localization audit | Keep mod text and numbers understandable across locales. |
| [UI-13](07-presets.md#ui-13-datapack-import-wizard) | Datapack import wizard | Let users inspect presets shared as datapacks before applying them. |
| [UI-14](07-presets.md#ui-14-preset-export-manifest) | Preset export manifest | Make shared packs easy to identify and reproduce. |
| [UI-15](07-presets.md#ui-15-server-ready-export-bundles) | Server-ready export bundles | Make dedicated-server setup simpler for new administrators. |
| [UI-16](07-presets.md#ui-16-safe-preset-migration-preview) | Safe preset migration preview | Show exactly what importing an older preset will convert. |
| [UI-17](07-presets.md#ui-17-preset-validation-report) | Preset validation report | Give a single place to see invalid ranges and incompatible choices. |
| [UI-18](07-presets.md#ui-18-built-in-preset-recipe-cards) | Built-in preset recipe cards | Help players choose presets by common play styles. |
| [UI-19](07-presets.md#ui-19-partial-preset-import) | Partial preset import | Let creators reuse only rivers, caves or other settings from a preset. |
| [UI-20](07-presets.md#ui-20-preset-data-format-compatibility-matrix) | Preset data-format compatibility matrix | Explain which export formats each branch can read. |
| [UI-21](07-presets.md#ui-21-scoped-preset-export-queue) | Scoped preset export queue | Keep large exports responsive and recoverable. |

## Visual previews, maps and creator tools

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [MAP-01](08-previews.md#map-01-terrain-relief-shading) | Terrain relief shading | Make mountain shapes and valleys legible at a glance. |
| [MAP-02](08-previews.md#map-02-contour-line-overlay) | Contour-line overlay | Show elevation changes even with a muted map palette. |
| [MAP-03](08-previews.md#map-03-hillshade-and-color-blind-palettes) | Hillshade and color-blind palettes | Make preview contrasts readable for different color vision needs. |
| [MAP-04](08-previews.md#map-04-temperature-and-moisture-layers) | Temperature and moisture layers | Make climate changes visible before a world is created. |
| [MAP-05](08-previews.md#map-05-water-catchment-and-basin-layers) | Water catchment and basin layers | Show which creeks feed each river or outlet. |
| [MAP-06](08-previews.md#map-06-geology-theme-map) | Geology theme map | Show rock families and visible exposures across regions. |
| [MAP-07](08-previews.md#map-07-structure-density-overlay) | Structure density overlay | Help pack authors see approximate spacing and cluster gaps. |
| [MAP-08](08-previews.md#map-08-chunk-and-tile-grid-overlays) | Chunk and tile grid overlays | Make boundaries easy to inspect when debugging seams. |
| [MAP-09](08-previews.md#map-09-seam-difference-overlays) | Seam difference overlays | Visualize differences between two presets at the same seed. |
| [MAP-10](08-previews.md#map-10-side-by-side-preset-maps) | Side-by-side preset maps | Let players compare terrain presets while using the same zoom and coordinates. |
| [MAP-11](08-previews.md#map-11-preview-bookmarks) | Preview bookmarks | Let creators return to the same scenic coordinates across edits. |
| [MAP-12](08-previews.md#map-12-pan-zoom-and-jump-controls) | Pan, zoom and jump controls | Make precise map navigation easier with keyboard and mouse. |
| [MAP-13](08-previews.md#map-13-3d-heightfield-preview) | 3D heightfield preview | Show terrain depth and silhouettes from an oblique camera. |
| [MAP-14](08-previews.md#map-14-underground-depth-and-fluid-layers) | Underground depth and fluid layers | Let players see caves and fluids at different heights. |
| [MAP-15](08-previews.md#map-15-preview-image-export) | Preview image export | Make it easy to share exact maps from a seed or a preset. |
| [MAP-16](08-previews.md#map-16-batch-seed-contact-sheets) | Batch seed contact sheets | Compare several candidate worlds quickly. |
| [MAP-17](08-previews.md#map-17-preview-to-world-waypoint) | Preview to world waypoint | Keep selected places available after creating a world. |
| [MAP-18](08-previews.md#map-18-uncertainty-and-preview-fidelity-labels) | Uncertainty and preview fidelity labels | Set clear expectations where the preview omits decoration or cave detail. |
| [MAP-19](08-previews.md#map-19-profile-preview-load-times) | Profile preview load times | Reveal what makes a preset preview slow. |
| [MAP-20](08-previews.md#map-20-scenario-panels-for-preset-settings) | Scenario panels for preset settings | Show how changing a setting alters one representative scene. |
| [MAP-21](08-previews.md#map-21-in-game-landscape-overlay) | In-game landscape overlay | Let players view local height, slopes and river routes while exploring. |

## Performance, reliability and server operations

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [PER-01](09-performance.md#per-01-tile-memory-budget) | Tile memory budget | Make cache memory predictable with large tile settings. |
| [PER-02](09-performance.md#per-02-world-scoped-generation-metrics) | World-scoped generation metrics | Help administrators diagnose stalls without log spam. |
| [PER-03](09-performance.md#per-03-backpressure-on-generation-jobs) | Backpressure on generation jobs | Prevent a teleport burst from piling up expensive tile futures. |
| [PER-04](09-performance.md#per-04-deterministic-work-cancellation) | Deterministic work cancellation | Free abandoned preview and server work without leaks. |
| [PER-05](09-performance.md#per-05-world-generation-warmup) | World generation warmup | Reduce the first-join wait on valid configured worlds. |
| [PER-06](09-performance.md#per-06-reusable-erosion-buffers) | Reusable erosion buffers | Reduce allocations and garbage collection during droplet simulation. |
| [PER-07](09-performance.md#per-07-adaptive-preview-sampling) | Adaptive preview sampling | Keep sliders responsive even on low-powered clients. |
| [PER-08](09-performance.md#per-08-batch-world-lookup-api) | Batch world lookup API | Let heavy integrations sample terrain efficiently. |
| [PER-09](09-performance.md#per-09-feature-placement-hotspots-report) | Feature placement hotspots report | Identify which vegetation or structure steps cost the most. |
| [PER-10](09-performance.md#per-10-chunk-generation-interruption-reports) | Chunk generation interruption reports | Show what failed before a pending chunk hangs a server. |
| [PER-11](09-performance.md#per-11-low-memory-server-profile) | Low-memory server profile | Give small servers sane configuration starting points. |
| [PER-12](09-performance.md#per-12-pregeneration-pacing-controls) | Pregeneration pacing controls | Let servers keep exploration responsive during long pregeneration jobs. |
| [PER-13](09-performance.md#per-13-cold-and-warm-performance-suite) | Cold and warm performance suite | Distinguish first-run costs from steady-state chunk throughput. |
| [PER-14](09-performance.md#per-14-network-minimization-for-river-currents) | Network minimization for river currents | Reduce repeated updates to clients that stay in the same channel. |
| [PER-15](09-performance.md#per-15-query-and-generation-tile-separation) | Query and generation tile separation | Keep far-away locate and map queries from evicting nearby generation work. |
| [PER-16](09-performance.md#per-16-server-configuration-health-check) | Server configuration health check | Catch invalid threading or tile values before an operator starts a world. |
| [PER-17](09-performance.md#per-17-deterministic-reload-isolation) | Deterministic reload isolation | Keep rebuilt datapacks and modifiers from affecting other worlds. |
| [PER-18](09-performance.md#per-18-performance-profile-snapshots) | Performance profile snapshots | Let administrators save and compare performance without sharing sensitive data. |
| [PER-19](09-performance.md#per-19-concurrent-test-seed-matrix) | Concurrent test seed matrix | Find issues that only occur under parallel generation. |
| [PER-20](09-performance.md#per-20-resource-reload-and-texture-lifetime) | Resource reload and texture lifetime | Keep repeated preview use from consuming growing GPU memory. |
| [PER-21](09-performance.md#per-21-idle-tile-reclamation) | Idle tile reclamation | Let long-running servers reclaim stale terrain work predictably. |

## Compatibility, diagnostics and release engineering

| Plan | Feature | What we want to achieve |
| --- | --- | --- |
| [COM-01](10-compatibility.md#com-01-minecraft-264-port-completion) | Minecraft 26.4 port completion | Bring the latest Java release into the same support workflow as established targets. |
| [COM-02](10-compatibility.md#com-02-per-version-download-routing) | Per-version download routing | Make the correct JAR obvious for a player or pack maintainer. |
| [COM-03](10-compatibility.md#com-03-maintained-branch-status-report) | Maintained-branch status report | Show what is developing, verified or blocked by dependencies. |
| [COM-04](10-compatibility.md#com-04-mapped-mixin-target-audit) | Mapped mixin target audit | Catch moved signatures before players hit world creation errors. |
| [COM-05](10-compatibility.md#com-05-modpack-compatibility-scanner) | Modpack compatibility scanner | Give pack authors actionable guidance on common worldgen conflicts. |
| [COM-06](10-compatibility.md#com-06-fabric-and-neoforge-preset-conformance) | Fabric and NeoForge preset conformance | Keep exports interchangeable on both loaders where their schema allows. |
| [COM-07](10-compatibility.md#com-07-explicit-biome-modifier-precedence) | Explicit biome modifier precedence | Let packs understand whether a feature is applied by vanilla, the preset or another mod. |
| [COM-08](10-compatibility.md#com-08-terrablender-coexistence-profiles) | TerraBlender coexistence profiles | Reduce conflicts with multiple biome packs. |
| [COM-09](10-compatibility.md#com-09-lithostitched-compatibility-fixtures) | Lithostitched compatibility fixtures | Catch brittle interactions in registry and density routing changes. |
| [COM-10](10-compatibility.md#com-10-c2me-compatibility-profiles) | C2ME compatibility profiles | Allow users to inspect safe fallbacks for parallel or OpenCL generation. |
| [COM-11](10-compatibility.md#com-11-distant-horizons-integration-diagnostics) | Distant Horizons integration diagnostics | Explain missing or mismatched LOD terrain in Enhanced worlds. |
| [COM-12](10-compatibility.md#com-12-world-info-copy-improvements) | World info copy improvements | Make issue reports useful with one action. |
| [COM-13](10-compatibility.md#com-13-optional-diagnostics-bundle) | Optional diagnostics bundle | Let users provide reproducible reports in a single file. |
| [COM-14](10-compatibility.md#com-14-issue-reproduction-generator) | Issue reproduction generator | Turn a reported seed and preset into a runnable fixture. |
| [COM-15](10-compatibility.md#com-15-datapack-schema-migration-adapters) | Datapack schema migration adapters | Reduce breakage when old packs are opened on a new game line. |
| [COM-16](10-compatibility.md#com-16-upstream-change-tracking) | Upstream change tracking | Let maintainers quickly decide which upstream fixes to port. |
| [COM-17](10-compatibility.md#com-17-reproducible-benchmark-documentation) | Reproducible benchmark documentation | Make performance claims comparable between releases. |
| [COM-18](10-compatibility.md#com-18-save-compatibility-test-fixtures) | Save compatibility test fixtures | Provide real evidence that updates preserve existing worlds. |
| [COM-19](10-compatibility.md#com-19-cross-version-client-smoke-tests) | Cross-version client smoke tests | Catch GUI failures on versions that pass dedicated-server checks. |
| [COM-20](10-compatibility.md#com-20-release-artifact-check-and-provenance) | Release artifact check and provenance | Make releases verifiable and discoverable. |
| [COM-21](10-compatibility.md#com-21-automated-release-candidate-checklist) | Automated release candidate checklist | Make shipping a multi-version feature release repeatable. |
