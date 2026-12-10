# Caves, aquifers and underground exploration

Start with `PresetNoiseRouterData`, `PresetConfiguredCarvers`, `CaveSettings` and the dimension-specific generation context. Keep carved shapes and fluid behavior behind a saved-world version or opt-in.

[Roadmap index](README.md)

### CAV-01 Depth-specific cave families

- **Wave** 2.
- **Goal** Make the underground feel different as players descend.
- **Implementation** Split broad cave amplitude controls by upper rock and deepslate, blend across a configurable depth range and keep the present effective weights for legacy decoding.
- **Verify** Measure passage volume by layer and inspect the transition band at several sampled coordinates.

### CAV-02 Large cavern chambers

- **Wave** 3.
- **Goal** Add occasional halls with recognizable ceilings and voids.
- **Implementation** Generate sparse chamber centers independent of chunks and blend a capped cavity field with existing cave density. Gate openings near the surface.
- **Verify** Measure chamber height and spacing and ensure unsupported ceilings do not open accidentally at normal terrain heights.

### CAV-03 Passage connectivity bias

- **Wave** 3.
- **Goal** Create cave systems that link more reliably over long distances.
- **Implementation** Blend low-frequency regional connectors into noodle and spaghetti noise without changing their global frequency. Limit connectors by depth.
- **Verify** Estimate connected components over equal-sized sampled volumes and compare against a vanilla-like preset.

### CAV-04 Vertical shafts and skylights

- **Wave** 3.
- **Goal** Make well-placed vertical entrances connect surface and caves.
- **Implementation** Pick rare height- and slope-qualified columns with an eligible cavity below. Carve a slim corridor with clearance at the surface.
- **Verify** Validate connectivity, spawn exclusion and the maximum entrance count in a fixed terrain area.

### CAV-05 Karst drainage connections

- **Wave** 3.
- **Goal** Link terrain sinkholes to nearby dry galleries where practical.
- **Implementation** Read TER-06 basin locations and scan the density field for a suitable connection at bounded depth. Avoid routing through aquifer barriers.
- **Verify** Test complete, blocked and absent gallery fixtures, and verify blocked candidates leave the surface intact.

### CAV-06 Aquifer pressure bands

- **Wave** 3.
- **Goal** Make underground water bodies feel stratified by geology and elevation.
- **Implementation** Blend pressure proxies into a versioned fluid-level sampler and clamp pressure transitions near caves and sea level.
- **Verify** Check disconnected water basins, lava boundaries and continuity at chunk edges.

### CAV-07 Subterranean rivers

- **Wave** 3.
- **Goal** Add long watercourses through deep chambers.
- **Implementation** Route a bounded low-gradient graph through large cave-rich regions and use exclusive channel fluid selection to preserve neighboring pools.
- **Verify** Verify downstream continuity and no water leaks into dry corridors or lava basins.

### CAV-08 Lava lake shoreline control

- **Wave** 2.
- **Goal** Give pack authors finer control over deep lava pool edges.
- **Implementation** Expose depth and rim-slope settings through CaveSettings and share the derived level with aquifers and carvers.
- **Verify** Use low and high lava settings and check observed table height and lava-free boundaries.

### CAV-09 Lush cave surface relationships

- **Wave** 2.
- **Goal** Let lush cavities favor appropriate moisture and canopy overhead.
- **Implementation** Read surface humidity and per-depth attenuation during cave biome resolution while respecting modded biome priorities.
- **Verify** Count lush cave volume beneath dry and moist biomes and ensure ordinary surface biome assignments match.

### CAV-10 Dripstone and column habitats

- **Wave** 2.
- **Goal** Make dripstone formations respond to roof height and drip availability.
- **Implementation** Adjust placement pools by roof gap and local wetness with explicit bounds on columns that block passage.
- **Verify** Compare dripstone frequency across dry and wet galleries and check player clearance.

### CAV-11 Deep Freeze native ice caves

- **Wave** 2.
- **Goal** Make 26.4 ice-cave content reachable alongside Enhanced terrain.
- **Implementation** Inspect vanilla 26.4 biome and feature placement, preserve the native configuration through the noise resolver and test cold-region sampling.
- **Verify** Locate natural ice caves on both 26.4 loaders and verify older targets use only their registered keys.

### CAV-12 Frozen underground lake profiles

- **Wave** 3.
- **Goal** Create thin-ice shelves and exposed water pockets in cold caves.
- **Implementation** Bind cave temperature to shoreline geometry and optional surface replacement with a minimum open-water area.
- **Verify** Compare cross sections on cold cave seeds and keep warm caverns unaffected.

### CAV-13 Geology-driven ore equivalence

- **Wave** 2.
- **Goal** Keep ores available when presets swap host stone.
- **Implementation** Expose host-rock compatibility tags and audit vanilla ore targets in the preset inspector. Warn when a palette excludes most eligible host stone.
- **Verify** Compare ore sample counts by host and depth in vanilla and one custom palette.

### CAV-14 Deep bedrock integrity checks

- **Wave** 1.
- **Goal** Catch holes beneath steep surface and modded cave biome boundaries.
- **Implementation** Add dedicated searches for missing bedrock and unexpected exposure under large cave patches. Include known Ancient Delta and high-lava cases when dependencies exist.
- **Verify** Break a fixture intentionally and confirm the checker reports the exact hole and contributing biome.

### CAV-15 Cave entrances preview layer

- **Wave** 2.
- **Goal** Help players spot likely entrances before world creation.
- **Implementation** Project density samples on a bounded surface grid and show qualifying openings with estimated confidence.
- **Verify** Compare the overlay with generated entrances at the same seed and show cave compatibility settings included in the summary.

### CAV-16 Vertical section preview

- **Wave** 2.
- **Goal** Let users inspect cave shapes and fluid levels along a line.
- **Implementation** Sample the density stack through a cancellable preview worker, display fluid blocks and biome bands and mark the shared cut coordinates.
- **Verify** Compare the section's intersections with a generated transect and verify no stale results after moving the cut.

### CAV-17 Cave biome rarity caps

- **Wave** 2.
- **Goal** Keep rare underground biomes discoverable without letting one dominate.
- **Implementation** Use per-group weights and an exposure cap sampled by cave-region identity. Preserve eligibility ranges and support pack-defined groups.
- **Verify** Measure coverage and nearest distances across seeds with one missing optional biome group.

### CAV-18 Underground structure clearance

- **Wave** 2.
- **Goal** Reduce structures intersecting large unplanned voids.
- **Implementation** Score roof support and cavity openness through a bounded preflight sampler, then use structure-specific tolerances.
- **Verify** Test strongholds, ancient cities and mineshafts under rivers and verify rejection reasons match the fixture.

### CAV-19 Subterranean decoration budgets

- **Wave** 3.
- **Goal** Make costly cave decorations predictable on servers.
- **Implementation** Set per-chunk attempt budgets for large cave features and classify cheap placements separately. Preserve ordering within each profile.
- **Verify** Benchmark feature-stage time and compare decoration counts and crash logs at baseline and extreme presets.

### CAV-20 Cave dimension opt-in

- **Wave** 3.
- **Goal** Allow compatible custom dimensions to use the cave profiles on demand.
- **Implementation** Register dimensions via a datapack tag and construct a local context keyed to each dimension's noise router and heights.
- **Verify** Load two custom and two vanilla dimensions and verify edits on one context do not affect another.

### CAV-21 Cave regression atlas

- **Wave** 1.
- **Goal** Make underground regressions visible before a release.
- **Implementation** Create fixed seeds and cut lines with snapshots of roof, air volume, fluid and bedrock coverage, then compare against stored thresholds.
- **Verify** Inject a changed cave level in a reference run and verify the atlas identifies the affected vertical slice.
