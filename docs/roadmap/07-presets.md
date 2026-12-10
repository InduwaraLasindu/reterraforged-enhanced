# Preset editing, accessibility and datapacks

Build on the search, copy, export, preview and migration already present in `PresetListPage`, `PresetEditorPage`, `PresetExport` and `PresetMigration`.

[Roadmap index](README.md)

### UI-01 Undo and redo history

- **Wave** 1.
- **Goal** Let users experiment with sliders and restore earlier settings quickly.
- **Implementation** Record immutable setting edits with coalesced drag events and per-page focus context. Clear history only after the saved preset changes.
- **Verify** Exercise mixed undo/redo chains, slider dragging and page navigation without generating extra exports.

### UI-02 Editable numeric inputs

- **Wave** 1.
- **Goal** Allow exact values for settings currently tuned through sliders.
- **Implementation** Add a numeric entry mode with units and the same validation as the slider. Preserve keyboard focus on invalid input.
- **Verify** Test negative, fractional and localized input, clamping and keyboard-only editing.

### UI-03 Preset comparison inspector

- **Wave** 2.
- **Goal** Explain what changed between any two saved presets.
- **Implementation** Reuse typed preset diff logic to group edits by page, units and inherited defaults. Provide a follow-up action to copy selected values.
- **Verify** Compare old/new and duplicated presets, then verify selected updates remain within valid bounds.

### UI-04 Versioned preset history

- **Wave** 2.
- **Goal** Let creators review and recover previous edits.
- **Implementation** Save a bounded history with timestamps, migration version and changed fields. Offer restoration into a duplicate using existing copy handling.
- **Verify** Round-trip a history across migration versions and recover after deliberately interrupting a save.

### UI-05 Autosaved recovery drafts

- **Wave** 1.
- **Goal** Recover settings after a crash or unexpected quit.
- **Implementation** Stage edits to a separate temporary draft on a short debounce and restore only when the user selects the matching draft.
- **Verify** Interrupt the game during a save and confirm the last valid draft appears with correct base preset identity.

### UI-06 Preset tags and collections

- **Wave** 2.
- **Goal** Make large libraries easier to browse.
- **Implementation** Persist user tags and collections outside the worldgen codec and extend preset search with filter chips and alphabetical sorting.
- **Verify** Search two libraries with duplicate names and verify collections survive a restart and export where requested.

### UI-07 Preset favorite and recent views

- **Wave** 1.
- **Goal** Make everyday presets easy to reopen.
- **Implementation** Store favorite IDs and recent edits as small user preferences and keep search results consistent when a preset is renamed.
- **Verify** Test duplicates, a deleted recent and persistence after restarting the client.

### UI-08 Advanced setting visibility

- **Wave** 1.
- **Goal** Keep the basic editor usable for new players.
- **Implementation** Classify existing settings as common or advanced and persist the visibility choice. Show hidden settings in global search with an opening action.
- **Verify** Confirm one keyboard path reaches every setting and disabled dependency hints stay accessible.

### UI-09 Setting dependency hints

- **Wave** 1.
- **Goal** Explain why an option is unavailable or has limited effect.
- **Implementation** Add dependency descriptors for switches, branches and presets. Show effective behavior in tooltips and numeric previews when possible.
- **Verify** Toggle generation fixes, vegetation and continent mode and verify hints update with correct dependencies.

### UI-10 Accessible tab and focus routing

- **Wave** 1.
- **Goal** Make the editor fully operable with keyboards and narration.
- **Implementation** Define tab order by visible controls, assign readable descriptions and restore logical focus when switching editor pages.
- **Verify** Complete new-world editing using keyboard and narrator with two GUI scales.

### UI-11 Controller-friendly preset controls

- **Wave** 2.
- **Goal** Make precise preset editing usable with controller navigation.
- **Implementation** Add a directional focus graph and separate coarse and fine incremental actions via a small input adapter.
- **Verify** Exercise selection, editing, cancelling and export using a mapped controller on supported clients.

### UI-12 Preset localization audit

- **Wave** 1.
- **Goal** Keep mod text and numbers understandable across locales.
- **Implementation** Extend translation tests to find missing keys and use locale-appropriate units and decimals for comparisons and input.
- **Verify** Run all inherited languages with long-text examples, including GUI scale and truncated label checks.

### UI-13 Datapack import wizard

- **Wave** 1.
- **Goal** Let users inspect presets shared as datapacks before applying them.
- **Implementation** Read ZIP metadata with bounded expansion, validate format and list settings and missing required registries. Import a copy after validation.
- **Verify** Test valid exports from both loaders, corrupted archives, duplicate IDs and archives with unexpected paths.

### UI-14 Preset export manifest

- **Wave** 1.
- **Goal** Make shared packs easy to identify and reproduce.
- **Implementation** Write version, preset hash, supported game line, feature toggles and required keys into namespaced metadata. Keep seed inclusion opt-in.
- **Verify** Round-trip current exports, compare deterministic hashes and verify seed absence by default.

### UI-15 Server-ready export bundles

- **Wave** 2.
- **Goal** Make dedicated-server setup simpler for new administrators.
- **Implementation** Offer an export package with preset datapack, version-specific setup notes and a build ID. Generate a summary of required registries.
- **Verify** Install the bundle into a clean server on each loader and verify the expected preset is active.

### UI-16 Safe preset migration preview

- **Wave** 1.
- **Goal** Show exactly what importing an older preset will convert.
- **Implementation** Produce a migration diff through a dry-run clone of PresetMigration and show settings that are defaulted, renamed or clamped.
- **Verify** Load legacy presets representing each settings version and match previewed operations to serialized results.

### UI-17 Preset validation report

- **Wave** 1.
- **Goal** Give a single place to see invalid ranges and incompatible choices.
- **Implementation** Collect codec and cross-field problems, including overlapping coast points and impossible spawn constraints. Link each finding to the editor control.
- **Verify** Feed invalid presets and confirm reports point to known fields without unsolicited automatic mutation.

### UI-18 Built-in preset recipe cards

- **Wave** 2.
- **Goal** Help players choose presets by common play styles.
- **Implementation** Add short recipe descriptions in translation resources with typical terrain, travel and performance characteristics drawn from fixed-seed measurements.
- **Verify** Verify recipes against preview screenshots and measured land, river and terrain-area ratios.

### UI-19 Partial preset import

- **Wave** 3.
- **Goal** Let creators reuse only rivers, caves or other settings from a preset.
- **Implementation** Merge selected setting groups into an editable duplicate, calculate dependent settings and give an explicit validation summary.
- **Verify** Copy rivers only, then a group with dependencies, and verify independent fields remain equivalent.

### UI-20 Preset data-format compatibility matrix

- **Wave** 2.
- **Goal** Explain which export formats each branch can read.
- **Implementation** Add a decode-only checker that reports renamed keys, missing registries and pack metadata by target Minecraft line.
- **Verify** Compare 1.21.1, 1.21.11 and 26.x fixtures and verify fallback advice matches actual import behavior.

### UI-21 Scoped preset export queue

- **Wave** 2.
- **Goal** Keep large exports responsive and recoverable.
- **Implementation** Use a single owned job per preset with progress for registry patch, data generation and ZIP finalization. Cancel through temporary paths before final replace.
- **Verify** Cancel at each stage, rerun the export, and verify no half-written destination was committed.
