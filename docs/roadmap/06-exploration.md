# Structures, spawning and exploration

Use `PresetStructureSets`, `MixinStructure`, existing placement rules, `SpawnType` and `SpawnFinderFix`. Keep locators bounded and version-aware.

[Roadmap index](README.md)

### EXP-01 Biome Spawn Point compatibility

- **Wave** 1.
- **Goal** Let compatible spawn-selection mods guide the first spawn on worlds using Enhanced.
- **Implementation** Reproduce upstream #46 on 0.0.37, trace the two spawn hooks and add an explicit integration decision at the final spawn handoff.
- **Verify** Run both launch orders on NeoForge with and without Biome Spawn Point, verify requested biome and ensure safe dry fallback.

### EXP-02 Mineshafts below sea-level rivers

- **Wave** 1.
- **Goal** Allow sufficiently deep mineshafts under river beds.
- **Implementation** Trace the known structure rule threshold, derive clearance against the local channel floor and gate the changed structure placement.
- **Verify** Check deep and shallow fixtures under rivers and lakes, while preserving legacy fingerprints and other underground structures.

### EXP-03 Structure slope thresholds by type

- **Wave** 2.
- **Goal** Let outposts, camps and villages use different terrain restrictions.
- **Implementation** Add slope and relief ranges keyed by structure tag, evaluate them before placement and keep one override per explicit set.
- **Verify** Test flat, sloped and cliff-edge candidates and report specific rejection reasons.

### EXP-04 Village terrain adaptation

- **Wave** 3.
- **Goal** Reduce unsupported houses and awkward path connections.
- **Implementation** Sample planned pieces against local terrain and apply capped placement offsets or foundation pieces for Enhanced-controlled variants.
- **Verify** Inspect foundations, door clearance and village path grades on a fixed varied seed list.

### EXP-05 Mountain outpost placements

- **Wave** 3.
- **Goal** Provide exploration rewards on high ridges using safe structures.
- **Implementation** Define a low-frequency tag-guided rule for outposts on broad stable benches, away from steep spawn points and village sets.
- **Verify** Verify ridge association, access clearance and spacing across simultaneous biome and slope limits.

### EXP-06 River bridges

- **Wave** 3.
- **Goal** Connect paths or trails across crossings in selected settlements.
- **Implementation** Find opposite bank anchors with usable slope and span, choose a bridge template by width and reserve its footprint from incompatible features.
- **Verify** Check bridge ends align with both shores and that water and other structure pieces remain functional.

### EXP-07 Geology landmarks

- **Wave** 2.
- **Goal** Add recognizable rock towers and arches at navigational scales.
- **Implementation** Use rare location keys and local geology tags to select landmarks with capped footprints and deterministic exclusion radii.
- **Verify** Verify spacing, integration with erosion and absence of floating blocks on difficult slopes.

### EXP-08 Remote shelters

- **Wave** 2.
- **Goal** Give travelers occasional small shelters outside villages.
- **Implementation** Place compact terrain-aware camps on tags with bounded resource and loot tables, using version-specific native parts.
- **Verify** Test density, overhead and floor clearance, and avoid overlap with vanilla 26.3 abandoned camps.

### EXP-09 Ancient roads

- **Wave** 3.
- **Goal** Make some point-of-interest clusters feel connected.
- **Implementation** Build local deterministic routes between close compatible structures using slope and crossing costs and limit overlay placement to nearby chunks.
- **Verify** Check continuous routes and deterministic nodes under parallel chunk generation, with large-road mods installed and absent.

### EXP-10 Terrain-aware wayfinding maps

- **Wave** 2.
- **Goal** Show topographic clues on optional explorer map variants.
- **Implementation** Bake simplified river and contour masks around supported targets using bounded map sampling instead of forced chunk generation.
- **Verify** Verify map delivery, target position and unbiased server timings on a set of unexplored targets.

### EXP-11 Trail marker datapack

- **Wave** 2.
- **Goal** Let pack authors add optional navigation cues.
- **Implementation** Support tag-based marker templates and spacing rules along existing terrain routes. Keep registration available to both loaders.
- **Verify** Test a user-defined marker pack and identify route gaps on straight sections and at turns.

### EXP-12 Spawn shortlist preview

- **Wave** 2.
- **Goal** Show players several legitimate start candidates with tradeoffs.
- **Implementation** Present sampled dry spawn options ranked by travel distance and climate. Recheck the selected candidate after generator initialization.
- **Verify** Compare predicted positions to actual first joins and show a safe fallback for missing biomes.

### EXP-13 Spawn safety envelope

- **Wave** 1.
- **Goal** Avoid starts on ice cracks, high cliffs, deep water or cramped terrain.
- **Implementation** Expand SpawnFinderFix safety scoring for breathability, standable blocks and nearby dry space within a strict search budget.
- **Verify** Test a fixed set of island, extreme-sea-level and high-relief worlds on both loaders.

### EXP-14 Later players' spawn policy

- **Wave** 2.
- **Goal** Let server owners choose between shared world spawn and region starts for new players.
- **Implementation** Expose an opt-in policy and store assignment in player data. Retain vanilla bed and anchor respawn handling.
- **Verify** Join multiple players, rejoin them, then respawn by bed and confirm assignments stay stable.

### EXP-15 Structure region quotas

- **Wave** 3.
- **Goal** Keep rare structures from clustering too heavily or becoming absent.
- **Implementation** Add opt-in per-region caps keyed by structure set with deterministic ranking across candidates. Resolve them independently of generation order.
- **Verify** Compare frequencies in contiguous regions and generate chunks in shuffled order to confirm the same chosen starts.

### EXP-16 Structure collision previews

- **Wave** 2.
- **Goal** Show creators where large proposed structures might overlap.
- **Implementation** Track placement candidates with estimated bounding boxes and allow overlay filtering by structure tag. Label confidence where starts depend on terrain.
- **Verify** Compare previews with actual starts and bounds in a fixture containing both vanilla and modded buildings.

### EXP-17 Structure exclusion zones

- **Wave** 2.
- **Goal** Let pack designers protect spawn hubs or scenic landmarks.
- **Implementation** Decode circle and rectangle zones per dimension with tag filters and bounded coordinates. Apply checks before expensive placement.
- **Verify** Verify boundary inclusivity and nested filters, plus expected matching on both loaders.

### EXP-18 Bounded structure locate queries

- **Wave** 1.
- **Goal** Keep large searches responsive across Enhanced terrain.
- **Implementation** Instrument candidate and timeout budgets in the existing location path and surface progress or a clear bounded result to operators.
- **Verify** Test dense and sparse structures plus cancellation and confirm no main-thread freeze at the maximum budget.

### EXP-19 Explorer coordinate links

- **Wave** 2.
- **Goal** Let players copy or visually identify notable locations in reports.
- **Implementation** Generate optional share text containing dimension, coordinates and provenance, with an opt-in seed field. Add keyboard and controller actions.
- **Verify** Verify cross-dimension text, coordinate scaling and seed omission under privacy defaults.

### EXP-20 Cross-version structure fixtures

- **Wave** 1.
- **Goal** Detect lost structure types when Minecraft changes registries.
- **Implementation** Keep small per-version structure-set lists with required vanilla examples and fixture scales. Resolve via registries at runtime.
- **Verify** Run on the five established branches and confirm an intentionally missing structure key yields an actionable failure.

### EXP-21 Travel profile presets

- **Wave** 3.
- **Goal** Offer named exploration pacing for survival and long-distance play.
- **Implementation** Compose structure spacing, spawn profile, terrain relief and transport allowances into documented presets with editable values.
- **Verify** Compare median distance between named landmarks and at least one obtainable early-game structure for each preset.
