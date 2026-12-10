# Climate, biomes and ecological transitions

Use `Climate`, `PresetClimateNoise`, `RTFBiomeSource` and the TerraBlender adapters. Keep vanilla and optional mod biome mappings data driven.

[Roadmap index](README.md)

### BIO-01 Altitude snowline profiles

- **Wave** 2.
- **Goal** Make snow onset respond gradually to latitude and elevation.
- **Implementation** Extend altitude cooling with a bounded profile and expose separate visual/readout and actual biome thresholds.
- **Verify** Sample warm and cold mountains with equal heights and measure monotonic cooling, allowing configured wind exposure.

### BIO-02 Orographic rain shadows

- **Wave** 3.
- **Goal** Give dry valleys and wet windward slopes a coherent cause.
- **Implementation** Estimate upwind relief from shared terrain samples, apply it to a regional humidity field and clamp the moisture correction.
- **Verify** Compare upwind/downwind humidity and verify that switching wind direction reverses the pattern on a fixed ridge.

### BIO-03 Latitude climate bands

- **Wave** 2.
- **Goal** Make seed-scale travel through climate belts predictable.
- **Implementation** Add an optional latitude function with orientation, period and temperature amplitude. Blend with the existing climate rather than replacing local variation.
- **Verify** Verify reproducible belt interval and continuous values at repeating-band boundaries.

### BIO-04 Climate-aware biome ecotones

- **Wave** 2.
- **Goal** Make forest, meadow and scrub transitions feel graduated.
- **Implementation** Use the distance to adjacent biome classification boundaries for feature density and palettes while keeping the underlying biome IDs stable for this mode.
- **Verify** Compare forest-edge density over transects and show that the biome grid is identical with ecotones toggled.

### BIO-05 Cloud forest bands

- **Wave** 3.
- **Goal** Create humid woodland on the middle slopes of tropical mountains.
- **Implementation** Use moisture, elevation and exposure windows to select suitable tagged biomes or a feature profile; fade at both height boundaries.
- **Verify** Measure frequency on wet slopes versus dry slopes and verify fallback in an empty modded biome tag.

### BIO-06 River corridor microclimates

- **Wave** 2.
- **Goal** Make banks support different plant communities from nearby upland.
- **Implementation** Use HYD-08 floodplain distance and moisture decay before optional biome ranking. Offer a feature-only setting for saved worlds.
- **Verify** Check that distance effects disappear outside the corridor and that feature-only mode preserves biome IDs.

### BIO-07 Drought pockets and rain basins

- **Wave** 3.
- **Goal** Give dales localized dry or wet character within the same climate zone.
- **Implementation** Sample depression depth and regional moisture retention separately so narrow rain basins differ from broad drought pockets.
- **Verify** Verify wetness changes correlate with both depression and regional input rather than chunk coordinates.

### BIO-08 Ocean surface temperature map

- **Wave** 2.
- **Goal** Improve transitions between warm, temperate and cold ocean biomes.
- **Implementation** Propagate coastal climate into sea cells with distance decay and add independent deep-water variation. Preserve defined coral temperature bands.
- **Verify** Check smooth temperature transects from shore, plausible warm-ocean adjacency and optional override with pack tags.

### BIO-09 Alpine treeline constraint

- **Wave** 2.
- **Goal** Make forests thin out before rocky summits.
- **Implementation** Compute a climate-adjusted treeline and let biome features consume a probability taper above it. Keep snow placement configured independently.
- **Verify** Measure tree density above and below the line and ensure mountain-snow toggles do not unexpectedly change trees.

### BIO-10 Wetland biome suitability

- **Wave** 2.
- **Goal** Make lowland swamps prefer suitable conditions without scarce-biome starvation.
- **Implementation** Rank swamp candidates by water connectivity, height and temperature with tag-defined overrides and a maximum suitability distance.
- **Verify** Compare coverage for vanilla and modded swamp groups and verify dry basins stay eligible for dry biomes.

### BIO-11 Season-provider API

- **Wave** 3.
- **Goal** Give compatible season mods one interface for cosmetic climate changes.
- **Implementation** Define read-only season state per dimension with neutral fallback, register provider priority and keep worldgen using the base climate.
- **Verify** Switch providers during client play and verify no generated-biome fingerprint changes.

### BIO-12 Modded biome abundance inspector

- **Wave** 1.
- **Goal** Show how much land each biome gets before a pack ships.
- **Implementation** Sample biome IDs on a grid with tagged group aggregation and report cutoffs per dimension and preset.
- **Verify** Check counts against known captured samples, including a modded registry and a missing group.

### BIO-13 Biome tag-based climate profiles

- **Wave** 2.
- **Goal** Let datapacks add climate preferences to biome groups.
- **Implementation** Decode optional range, weight and fallback entries keyed by tags. Validate empty tags, ties and incompatible climate dimensions.
- **Verify** Load a test pack, prove the target range gains selection and confirm unknown optional tags produce a single warning.

### BIO-14 Vertical biome continuity

- **Wave** 3.
- **Goal** Reduce abrupt mismatches between cave, cliff and surface climate.
- **Implementation** Blend climate inputs by depth and surface distance while leaving plausible caves eligible. Integrate through the version-specific resolver boundary.
- **Verify** Compare quart samples above and below cliffs and retain target cave biome counts across several seeds.

### BIO-15 Continental interior aridity

- **Wave** 2.
- **Goal** Make broad inland areas dry when far from ocean moisture.
- **Implementation** Apply a configurable coast-distance humidity curve scaled by upwind access and wetland influences.
- **Verify** Measure precipitation proxy from coast to interior while checking rivers keep local wet corridors.

### BIO-16 Forest succession regions

- **Wave** 3.
- **Goal** Give forests seeded variation in age and canopy composition.
- **Implementation** Add an age field per ecological patch and use tags and template pools for young, mature and old-growth mixtures.
- **Verify** Measure age patch sizes and tree composition while preserving deterministic repeated chunk loads.

### BIO-17 Meadow suitability on slopes

- **Wave** 2.
- **Goal** Place meadows on sunny moderate slopes with coherent borders.
- **Implementation** Use slope, aspect and elevation scoring to bias a meadow feature profile. Limit integration to qualifying climate zones.
- **Verify** Verify a target accepted slope range, comparable coverage across loaders and frost fallback.

### BIO-18 Desert oasis pockets

- **Wave** 3.
- **Goal** Create sparse wet refuges without converting entire deserts.
- **Implementation** Use local depression, water proximity and an oasis spacing rule to select vegetation and optional biome fallback.
- **Verify** Validate minimum separation, water availability and continued base desert coverage.

### BIO-19 Biome palette override groups

- **Wave** 2.
- **Goal** Make biome colors tunable for themed presets and accessibility.
- **Implementation** Keep world biome IDs intact and layer client-only map colors for biome tags. Supply default palettes with versioned resource loading.
- **Verify** Verify rendering and export use the active palette, plus a fallback for unrecognized biomes.

### BIO-20 Spawning climate limits by preset

- **Wave** 2.
- **Goal** Offer creators safe biome selection ranges for a new world's start.
- **Implementation** Expose climate score clamps and wet/steep exclusions through SpawnType placement. Run candidates through the same resolver as the final world.
- **Verify** Check a fixed seed set for valid starts and report reason when bounds are impossible.

### BIO-21 Cross-version biome availability report

- **Wave** 1.
- **Goal** Reveal where a planned biome is missing on a supported line.
- **Implementation** Build a startup diagnostic that resolves tag groups and reports actual available vanilla and modded biome keys. Link fallbacks to the feature plan.
- **Verify** Test with registries from 1.21.1, 1.21.11 and one 26.x line, then simulate a missing group.
