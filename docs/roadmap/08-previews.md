# Visual previews, maps and creator tools

Reuse `PresetMapDrawer`, the settings preview and the `RTFPreviewMap` test tool. Preserve the existing preview cancellation behavior and label estimated layers.

[Roadmap index](README.md)

### MAP-01 Terrain relief shading

- **Wave** 1.
- **Goal** Make mountain shapes and valleys legible at a glance.
- **Implementation** Add a relief mode based on local height normals and adjustable light direction to the shared map painter. Keep elevation colors separate from the biome palette.
- **Verify** Compare image fixtures with cliffs, flat water and coastlines at multiple GUI scales.

### MAP-02 Contour-line overlay

- **Wave** 2.
- **Goal** Show elevation changes even with a muted map palette.
- **Implementation** Generate contour bands on sampled elevations and add configurable intervals and major lines. Anchor them to the world origin.
- **Verify** Match isolines to reported elevation and check continuity when panning and zooming.

### MAP-03 Hillshade and color-blind palettes

- **Wave** 1.
- **Goal** Make preview contrasts readable for different color vision needs.
- **Implementation** Offer independently selectable high-contrast and color-blind-safe schemes. Retain text labels, symbols and legends where colors overlap.
- **Verify** Test palette contrast, a monochrome screenshot and readable terrain labels at small GUI scale.

### MAP-04 Temperature and moisture layers

- **Wave** 2.
- **Goal** Make climate changes visible before a world is created.
- **Implementation** Expose climate noise samples with numeric legends and consistent normalization per preset. Add a split climate mode beside biome types.
- **Verify** Check values against probe samples and confirm moving climate sliders updates the expected layer.

### MAP-05 Water catchment and basin layers

- **Wave** 2.
- **Goal** Show which creeks feed each river or outlet.
- **Implementation** Read HYD-02 drainage identifiers and draw basin edges, river order and direction arrows. Reuse cached cells between toggles.
- **Verify** Trace click-to-outlet results for nested basins and verify arrows agree with current diagnostics.

### MAP-06 Geology theme map

- **Wave** 2.
- **Goal** Show rock families and visible exposures across regions.
- **Implementation** Sample strata and slope masks and render separate planned geology and predicted exposed-stone views. Describe estimated coverage in the legend.
- **Verify** Compare three fixed samples to in-world rock columns and confirm optional palette names appear.

### MAP-07 Structure density overlay

- **Wave** 2.
- **Goal** Help pack authors see approximate spacing and cluster gaps.
- **Implementation** Draw candidates with different symbols by tag and make actual placement uncertainty explicit. Suppress overlays in seed-private multiplayer views.
- **Verify** Compare overlay counts against structure test output and verify seed visibility settings.

### MAP-08 Chunk and tile grid overlays

- **Wave** 1.
- **Goal** Make boundaries easy to inspect when debugging seams.
- **Implementation** Render independent chunk, quart and tile grids for a viewed seed and show an exact coordinate readout at the cursor.
- **Verify** Check grid alignment at negative coordinates and after switching tile-size settings.

### MAP-09 Seam difference overlays

- **Wave** 2.
- **Goal** Visualize differences between two presets at the same seed.
- **Implementation** Sample two immutable contexts and render height delta, biome-ID changes and optionally surface differences with a signed legend.
- **Verify** Insert a localized known delta, then test pan/zoom and verify matching presets produce an empty difference.

### MAP-10 Side-by-side preset maps

- **Wave** 2.
- **Goal** Let players compare terrain presets while using the same zoom and coordinates.
- **Implementation** Synchronize map viewport and cursor between two independent preview jobs. Reuse cache keys based on settings and seed.
- **Verify** Switch presets and confirm views stay aligned while old jobs are cancelled.

### MAP-11 Preview bookmarks

- **Wave** 1.
- **Goal** Let creators return to the same scenic coordinates across edits.
- **Implementation** Persist local viewport positions, scale and a label per preset or shared seed. Mark dimension and optional seed metadata explicitly.
- **Verify** Save and load multiple bookmarks on negative coordinates and verify behavior for missing presets.

### MAP-12 Pan, zoom and jump controls

- **Wave** 1.
- **Goal** Make precise map navigation easier with keyboard and mouse.
- **Implementation** Add typed coordinate jumps, zoom-to-cursor and a reset-to-spawn action. Keep shortcuts outside active text inputs.
- **Verify** Navigate to seed coordinates with mouse and keyboard at all GUI scales and test coordinate limits.

### MAP-13 3D heightfield preview

- **Wave** 3.
- **Goal** Show terrain depth and silhouettes from an oblique camera.
- **Implementation** Build a low-resolution mesh from the preview heightfield with adaptive detail and a bounded GPU upload queue. Keep the existing map selectable.
- **Verify** Render several landscapes on low and high settings and measure frame time while changing the camera.

### MAP-14 Underground depth and fluid layers

- **Wave** 2.
- **Goal** Let players see caves and fluids at different heights.
- **Implementation** Slice a bounded density volume at a selected Y and recolor existing samples for water, lava and air. Cancel requests on rapid slider changes.
- **Verify** Compare slices to generated chunks and assert the worker discards stale images.

### MAP-15 Preview image export

- **Wave** 1.
- **Goal** Make it easy to share exact maps from a seed or a preset.
- **Implementation** Export PNG at selectable resolution with optional legend, seed, preset name and coordinate scale. Do encoding on a worker.
- **Verify** Check image size, axis orientation, Unicode labels and opt-out of seed metadata.

### MAP-16 Batch seed contact sheets

- **Wave** 2.
- **Goal** Compare several candidate worlds quickly.
- **Implementation** Add a CLI preset preview batch mode with a fixed seed list, shared scales and output filenames that encode seed privacy choices.
- **Verify** Render a mixed preset/seed sheet twice and verify deterministic map pixels and bounded total memory.

### MAP-17 Preview to world waypoint

- **Wave** 2.
- **Goal** Keep selected places available after creating a world.
- **Implementation** Save an optional local waypoint list in the world with preset hash and coordinates. Offer a share/export action for compatible map mods.
- **Verify** Generate a fresh world from a bookmarked view and confirm the saved waypoint matches the chosen location.

### MAP-18 Uncertainty and preview fidelity labels

- **Wave** 1.
- **Goal** Set clear expectations where the preview omits decoration or cave detail.
- **Implementation** Label each layer as direct cell sample, simulated density, estimate or generated-world result. Add a test note to exported metadata.
- **Verify** Verify labels across UI and file exports, with results matching the correct producer.

### MAP-19 Profile preview load times

- **Wave** 1.
- **Goal** Reveal what makes a preset preview slow.
- **Implementation** Record generation, filters, rasterization and upload timings in an opt-in debug view. Keep data local and rate-limited.
- **Verify** Measure busy slider dragging and verify no work runs when the instrumentation is disabled.

### MAP-20 Scenario panels for preset settings

- **Wave** 2.
- **Goal** Show how changing a setting alters one representative scene.
- **Implementation** Define before and after values with a shared seed, dimensions and camera. Add only scenes backed by repeatable fixtures.
- **Verify** Render river width, mountain scale and snowline examples and verify their highlighted effects match measured outputs.

### MAP-21 In-game landscape overlay

- **Wave** 3.
- **Goal** Let players view local height, slopes and river routes while exploring.
- **Implementation** Add a toggled client overlay using compact authorized server samples or local world data. Cap size and stale updates.
- **Verify** Verify it works with a dedicated server and singleplayer and respects performance and permission limits.
