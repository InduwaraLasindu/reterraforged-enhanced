# Continents, landforms and coastlines

Start with `Heightmap`, `TerrainProvider`, the continent samplers and the generation version in `WorldSettings`. Enable new landforms through a new preset or explicit per-world setting.

[Roadmap index](README.md)

### TER-01 Tectonic mountain belts

- **Wave** 3.
- **Goal** Make major ranges form long connected chains with foothills.
- **Implementation** Generate seeded plate boundaries per continent region, convert convergent segments to a ridge mask and blend it into TerrainProvider through Heightmap. Sample a region halo across boundaries.
- **Verify** Track connected ridge length and foothill gradients over three continents and compare adjacent region edges.

### TER-02 Elevation-band terrain profiles

- **Wave** 2.
- **Goal** Give lowlands, foothills and peaks distinct roughness without hard steps.
- **Implementation** Add a normalized elevation curve to terrain settings and evaluate it once per column before secondary detail. Default to an identity curve.
- **Verify** Sweep elevation and assert continuity at each knot and identical legacy fingerprints.

### TER-03 Folded ridge valleys

- **Wave** 3.
- **Goal** Create parallel ridges with intervening valleys in a dedicated mountain family.
- **Implementation** Derive a seeded local ridge orientation and modulate the perpendicular coordinate. Fade directional detail toward other families with the existing terrain blend.
- **Verify** Measure orientation coherence inside ranges and continuity of heights and slopes at the blend edge.

### TER-04 Weathered mountain shoulders

- **Wave** 2.
- **Goal** Round mid-elevation mountain faces while keeping distinct summits.
- **Implementation** Compose a band-limited shoulder mask with the mountain profile. Exclude river channels so RiverCarver continues to set their floor.
- **Verify** Compare convexity by elevation band and check that tagged channel columns keep their bed elevations.

### TER-05 Table mountains and mesas

- **Wave** 2.
- **Goal** Generate flat-topped formations with readable cliff and talus bands.
- **Implementation** Give plateaus a height cap, a rim falloff and a seeded cap height per terrain region. Feed the rim mask to the surface pass.
- **Verify** Measure summit flatness and slope bands on a mesa seed and check neighbor tile continuity.

### TER-06 Karst surface depressions

- **Wave** 3.
- **Goal** Place sinkholes and intermittent exposed limestone in eligible terrain.
- **Implementation** Sample a sparse seeded basin mask on limestone profiles, cap depth and leave aquifer/cave connections to CAV-05.
- **Verify** Count depressions by geology and confirm no depressions leak into ocean or legacy terrain.

### TER-07 Volcanic caldera landforms

- **Wave** 3.
- **Goal** Make volcanoes with broad rims and nested crater floors.
- **Implementation** Extend the volcano terrain provider with separate rim and interior profiles. Store rim geometry per volcano and keep lava an opt-in surface rule.
- **Verify** Inspect ring closure, crater depth and lava confinement with crater settings at both limits.

### TER-08 Dune fields

- **Wave** 2.
- **Goal** Make coherent wind-shaped dunes in dry terrain.
- **Implementation** Generate anisotropic ridge noise from a seeded local wind orientation and fade it by aridity and coast exposure. Share the dune crest mask with sand placement.
- **Verify** Check crest orientation, windward slope and tile seams over a dry region.

### TER-09 Broad alluvial fans

- **Wave** 3.
- **Goal** Shape foothill exits where steep valleys open onto plains.
- **Implementation** Use river junction distance and slope change to build a widening sediment mask with a capped height correction.
- **Verify** Verify widening downstream and continuous terrain where the fans meet both foothills and plains.

### TER-10 Cliff-backed fjords

- **Wave** 3.
- **Goal** Create narrow deep inlets with steep coastal relief.
- **Implementation** Sample valleys that meet cold, elevated coasts and carve connected fjord profiles beneath the shoreline. Reserve freshwater edges for HYD-10.
- **Verify** Trace each fjord to open water and compare cross-sections and spawn safety.

### TER-11 Raised marine terraces

- **Wave** 3.
- **Goal** Form shelf-like steps above rocky shorelines.
- **Implementation** Apply two softly blended bands relative to sea level with seeded regional amplitude. Apply only where exposure and relief meet a threshold.
- **Verify** Verify bands move with configured sea level and preserve rivers cutting through terraces.

### TER-12 Headlands and coves

- **Wave** 2.
- **Goal** Break repetitive shorelines into headlands and sheltered bays.
- **Implementation** Add tangential low-frequency warp to coastline distance and apply a continuity cap near key control points.
- **Verify** Measure coast curvature and check that deep ocean, beach and inland control points stay ordered.

### TER-13 Tidal flats and mudflats

- **Wave** 3.
- **Goal** Give shallow, sheltered coasts broad exposed flats.
- **Implementation** Classify low-gradient sheltered shore cells separately and build shallow land shelves with gradual height change. Share the class with surface rules.
- **Verify** Measure flats by exposure and ensure paths to open water stay connected.

### TER-14 Continental shelf width presets

- **Wave** 2.
- **Goal** Adjust how quickly shallow seas deepen beyond land.
- **Implementation** Add asymmetric control-point interpolation for separate protected and exposed shelves. Validate point ordering through PresetLimits.
- **Verify** At extreme valid widths confirm continuous depth, no reversed slopes and a stable configured sea level.

### TER-15 Island chain orientation

- **Wave** 2.
- **Goal** Lay out chains that feel related across ocean basins.
- **Implementation** Add a seeded directional clustering mode to existing archipelago placement. Keep it separate from the existing island seed offset and individual island scale.
- **Verify** Measure chain orientation and nearest-neighbor distances, then vary scale while holding placement fixed.

### TER-16 Atoll generator

- **Wave** 3.
- **Goal** Provide reef rings with recognizable lagoons.
- **Implementation** Place ring masks in eligible warm ocean regions, reserve openings to the sea and hand the protected lagoon class to biome and vegetation rules.
- **Verify** Verify a navigable opening, submerged or dry rim options and unchanged terrain outside the island mask.

### TER-17 Mountain pass routing

- **Wave** 3.
- **Goal** Give contiguous ranges occasional low crossings.
- **Implementation** Locate saddles in the regional ridge mask and lower a limited corridor with monotonic falloff. Expose pass positions to explorer overlays.
- **Verify** Check cross-sections for traversable grades, preserved neighboring peaks and bounded route density.

### TER-18 Terrain region bias presets

- **Wave** 2.
- **Goal** Let pack authors steer where terrain families appear by climate and elevation.
- **Implementation** Add a weight table to TerrainSettings and sample it before the current family blend. Normalize empty or zero rows to current weights.
- **Verify** Round-trip custom weight tables and show the selected terrain frequencies shift on a fixed multi-seed sample.

### TER-19 Long-distance coordinate precision

- **Wave** 3.
- **Goal** Keep very distant terrain visually consistent with nearby terrain.
- **Implementation** Prototype double or cell-relative coordinates in the continent and warp inputs, then pass local offsets to noise modules through a generation-version gate.
- **Verify** Compare continuity at eight and sixteen million blocks, plus timings and legacy fingerprints.

### TER-20 Terrain blending at family borders

- **Wave** 2.
- **Goal** Remove abrupt shifts between high-contrast terrain families.
- **Implementation** Blend secondary detail with slope-aware weights shared by Heightmap and preview sampling. Test pairwise family boundaries before enabling a preset.
- **Verify** Measure worst adjacent-column gradients at boundary fixtures and inspect saddle and river crossings.

### TER-21 Landform distribution inspector

- **Wave** 1.
- **Goal** Give creators a way to understand how often terrain families occur.
- **Implementation** Add a seeded sampling command that counts TerrainType by area, elevation and distance from coast. Export CSV with sample extent and version.
- **Verify** Compare reported totals to manual cell classification and ensure diagnostic sampling leaves generated chunks unchanged.
