# Compatibility, diagnostics and release engineering

Treat loader entry points, mixins, registry descriptors and versioned fixture seeds as separate verification surfaces. User-facing changes in this file primarily improve diagnosis, interoperability and distribution.

[Roadmap index](README.md)

### COM-01 Minecraft 26.4 port completion

- **Wave** 1.
- **Goal** Bring the latest Java release into the same support workflow as established targets.
- **Implementation** Update dependencies, adapt biome resolver and texture APIs, fix remaining command and registry differences and run the same new-world and cross-loader tests.
- **Verify** Require both JARs, unit tests, dedicated worlds, minimum Fabric and cross-loader datapack parity before calling it supported.

### COM-02 Per-version download routing

- **Wave** 1.
- **Goal** Make the correct JAR obvious for a player or pack maintainer.
- **Implementation** Generate a supported release table from verified game/loader combinations and tag assets with exact version and loader. Include a clear preview status.
- **Verify** Check every link, JAR metadata and status against its Git branch and CI result.

### COM-03 Maintained-branch status report

- **Wave** 1.
- **Goal** Show what is developing, verified or blocked by dependencies.
- **Implementation** Publish each supported branch's Java and loader floor, upstream anchor and recent CI run. Report optional integration separately.
- **Verify** Verify data against branch properties and ensure stale or missing CI is shown as unknown.

### COM-04 Mapped mixin target audit

- **Wave** 1.
- **Goal** Catch moved signatures before players hit world creation errors.
- **Implementation** Check critical mixin methods and fields against the target Minecraft classpath in CI. Record alternatives scoped by version.
- **Verify** Rename a fixture target and confirm the first job identifies its class and expected signature.

### COM-05 Modpack compatibility scanner

- **Wave** 2.
- **Goal** Give pack authors actionable guidance on common worldgen conflicts.
- **Implementation** Read installed mod IDs and configuration signals, match tested version ranges and explain known interactions without changing configs.
- **Verify** Test C2ME, TerraBlender, Terralith, absent mods and an unsupported version range.

### COM-06 Fabric and NeoForge preset conformance

- **Wave** 1.
- **Goal** Keep exports interchangeable on both loaders where their schema allows.
- **Implementation** Extend dual-folder export tests to compare encoded modifiers, schema versions and named profiles in both directions.
- **Verify** Assert each new manifest and feature profile works on both loaders and compare world samples from cross-exports.

### COM-07 Explicit biome modifier precedence

- **Wave** 2.
- **Goal** Let packs understand whether a feature is applied by vanilla, the preset or another mod.
- **Implementation** Trace modifier application in a debug report, expose compatible priority controls and avoid duplicate entries under reload.
- **Verify** Build a three-source fixture and validate the final feature list and displayed order.

### COM-08 TerraBlender coexistence profiles

- **Wave** 2.
- **Goal** Reduce conflicts with multiple biome packs.
- **Implementation** Test Region registration and biome, surface and cave modifications together. Add scoped compatibility switches only when deterministic reproduction calls for them.
- **Verify** Compare vanilla, each biome mod alone and a combined fixture with matching seeds and observed biome counts.

### COM-09 Lithostitched compatibility fixtures

- **Wave** 1.
- **Goal** Catch brittle interactions in registry and density routing changes.
- **Implementation** Use a small documented fixture pack for supported Lithostitched releases and record expected density wrapping and surface rules.
- **Verify** Run both loaders where available and confirm the incompatible version gets a readable diagnostic.

### COM-10 C2ME compatibility profiles

- **Wave** 2.
- **Goal** Allow users to inspect safe fallbacks for parallel or OpenCL generation.
- **Implementation** Detect active modules, report the effective fallback and coordinate only through supported hooks. Record noncompatible features by exact version.
- **Verify** Benchmark CPU output and verify no initialization failure, silent fallback change or fingerprint drift.

### COM-11 Distant Horizons integration diagnostics

- **Wave** 2.
- **Goal** Explain missing or mismatched LOD terrain in Enhanced worlds.
- **Implementation** Record sampler mode and dependencies seen by the active Distant Horizons generation path. Compare selected full-resolution and LOD heights.
- **Verify** Use a repeatable far-terrain fixture and record discrepancies from both valid and intentionally incompatible setups.

### COM-12 World info copy improvements

- **Wave** 1.
- **Goal** Make issue reports useful with one action.
- **Implementation** Include preset hash, feature flags, loaded versions and selected coordinates through a redaction-aware copy command. Keep server seed private by default.
- **Verify** Copy reports in dedicated and local worlds and inspect fields for omitted private data.

### COM-13 Optional diagnostics bundle

- **Wave** 2.
- **Goal** Let users provide reproducible reports in a single file.
- **Implementation** Gather named log excerpts, effective configs and versions into a reviewed local ZIP. Exclude logs and paths unrelated to the selected world.
- **Verify** Inspect contents for expected fields and seed/path redaction with a deliberately diverse fixture.

### COM-14 Issue reproduction generator

- **Wave** 2.
- **Goal** Turn a reported seed and preset into a runnable fixture.
- **Implementation** Export a short server-test command and sanitised preset patch with optional coordinates and structure/biome expectations.
- **Verify** Replay selected fixtures on both loaders and verify the command fails clearly when required mods are missing.

### COM-15 Datapack schema migration adapters

- **Wave** 3.
- **Goal** Reduce breakage when old packs are opened on a new game line.
- **Implementation** Define versioned adapter stages for resource paths, registry IDs and settings, with deterministic dry-run previews and downgrade messages.
- **Verify** Migration tests cover each supported old format, unknown tags and a pack that cannot downgrade.

### COM-16 Upstream change tracking

- **Wave** 1.
- **Goal** Let maintainers quickly decide which upstream fixes to port.
- **Implementation** Record merged upstream SHAs per line and generate a small report of unpicked fixes. Flag gameplay-changing commits for preset/version review.
- **Verify** Run the report on the current five baselines and verify it distinguishes fork-only and already integrated work.

### COM-17 Reproducible benchmark documentation

- **Wave** 1.
- **Goal** Make performance claims comparable between releases.
- **Implementation** Record commands, seeds, loaders, Java, mod set, hardware and range for each benchmark run. Link artifacts and test summary in release notes.
- **Verify** Repeat a benchmark with the same seed and demonstrate that output includes enough setup detail to compare the result.

### COM-18 Save compatibility test fixtures

- **Wave** 1.
- **Goal** Provide real evidence that updates preserve existing worlds.
- **Implementation** Keep one bounded legacy-world fixture by loader per established line, with stored preset metadata and old/new sample coordinates.
- **Verify** Regenerate reference results, verify terrain continuity and make a deliberate codec change fail clearly.

### COM-19 Cross-version client smoke tests

- **Wave** 1.
- **Goal** Catch GUI failures on versions that pass dedicated-server checks.
- **Implementation** Run the existing GUI/client harness for preset list, preview, editor apply and resource reload using an available display backend.
- **Verify** Require each target's screenshot, no mod errors and successful world creation on supported client configurations.

### COM-20 Release artifact check and provenance

- **Wave** 1.
- **Goal** Make releases verifiable and discoverable.
- **Implementation** Build both loader JARs, check mod metadata and bundled licenses, publish SHA-256 values and link exact commit and compatibility evidence.
- **Verify** Verify artifacts on each release target and reject archives with unexpected loader, namespace or missing license texts.

### COM-21 Automated release candidate checklist

- **Wave** 2.
- **Goal** Make shipping a multi-version feature release repeatable.
- **Implementation** Summarize version-specific test suites, blockers and changelogs from GitHub Actions. Keep the release action separate from checks so previews can be reviewed.
- **Verify** Run a candidate with one failing target and confirm the report singles it out without marking the set ready.
