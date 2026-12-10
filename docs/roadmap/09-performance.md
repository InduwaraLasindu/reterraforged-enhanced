# Performance, reliability and server operations

Reuse `TileCache`, `TileGenerator`, `WorldLookup`, `ThreadPools`, `tools/servertest.sh` and `tools/benchrepeat.sh`. Engine-only optimizations require fingerprint evidence and a repeatable timing comparison.

[Roadmap index](README.md)

### PER-01 Tile memory budget

- **Wave** 1.
- **Goal** Make cache memory predictable with large tile settings.
- **Implementation** Track estimated bytes for each tile, retain LRU order and evict by budget while preserving owned in-flight tiles. Keep the current count cap as a default ceiling.
- **Verify** Benchmark peak heap and hit rate at tile sizes two through five with identical reference outputs.

### PER-02 World-scoped generation metrics

- **Wave** 1.
- **Goal** Help administrators diagnose stalls without log spam.
- **Implementation** Expose sampled tile queue depth, hit rate and wait time per dimension. Reuse existing opt-in diagnostics and avoid metrics work in the hot path when disabled.
- **Verify** Compare profiling on and off and verify metrics reset on world shutdown and restart.

### PER-03 Backpressure on generation jobs

- **Wave** 2.
- **Goal** Prevent a teleport burst from piling up expensive tile futures.
- **Implementation** Cap queued tasks per dimension and prioritize chunks nearest active players, accommodating background pregeneration with a fair share.
- **Verify** Stress simultaneous teleports and measure peak queue size and mean time to nearby terrain.

### PER-04 Deterministic work cancellation

- **Wave** 1.
- **Goal** Free abandoned preview and server work without leaks.
- **Implementation** Audit the job lifecycle from tile scheduling to world shutdown. Cancel queued work and make completion release references exactly once.
- **Verify** Load, quit and reopen quickly while injecting failure in active workers and check handles and heap are released.

### PER-05 World generation warmup

- **Wave** 2.
- **Goal** Reduce the first-join wait on valid configured worlds.
- **Implementation** Offer an optional bounded warmup for spawn tiles after registries are ready. Let operators observe or cancel progress.
- **Verify** Measure time to playable spawn with buffers disabled and enabled, keeping generated results equivalent.

### PER-06 Reusable erosion buffers

- **Wave** 2.
- **Goal** Reduce allocations and garbage collection during droplet simulation.
- **Implementation** Pool scratch arrays by tile size and ownership, reset before use and release them on completion or failure.
- **Verify** Benchmark allocation rate and heap while comparing exact base/surface fingerprints.

### PER-07 Adaptive preview sampling

- **Wave** 2.
- **Goal** Keep sliders responsive even on low-powered clients.
- **Implementation** Start with a coarser grid during drag, debounce full resolution and keep identified settings and input seeds attached to each job.
- **Verify** Drag one setting continuously and verify final resolution and time-to-first-update against fixed targets.

### PER-08 Batch world lookup API

- **Wave** 2.
- **Goal** Let heavy integrations sample terrain efficiently.
- **Implementation** Expose an internal batch of columns sorted by tile key and preserve single-column semantics. Add an optional read-only facade for integrators after API review.
- **Verify** Compare single and batch outputs and count tile lookups and latency on a mixed sample list.

### PER-09 Feature placement hotspots report

- **Wave** 1.
- **Goal** Identify which vegetation or structure steps cost the most.
- **Implementation** Add optional counters by step and feature key with capped collection. Export a compact report for the existing benchmark tools.
- **Verify** Confirm a deliberately slow test feature is flagged and instrumentation overhead is measured.

### PER-10 Chunk generation interruption reports

- **Wave** 1.
- **Goal** Show what failed before a pending chunk hangs a server.
- **Implementation** Link exceptions to dimension, coordinates and worker queue state using a bounded summary with seed redaction.
- **Verify** Trigger the existing fault test and verify an actionable report precedes shutdown without duplicate logging.

### PER-11 Low-memory server profile

- **Wave** 2.
- **Goal** Give small servers sane configuration starting points.
- **Implementation** Publish a coherent tile/cache/warmup combination and estimate heap before world startup. Warn on conflicting limits.
- **Verify** Run a fixed pregeneration route within the lower heap target and verify configuration guardrails.

### PER-12 Pregeneration pacing controls

- **Wave** 2.
- **Goal** Let servers keep exploration responsive during long pregeneration jobs.
- **Implementation** Expose timing knobs for Enhanced-owned work and optional Chunky integration feedback through documented callbacks.
- **Verify** Benchmark with active players and confirm reduced tail latency without starvation of either job class.

### PER-13 Cold and warm performance suite

- **Wave** 1.
- **Goal** Distinguish first-run costs from steady-state chunk throughput.
- **Implementation** Record climate, tile, registry and feature timing for a fixed workload after restore and after warm cache. Keep fixtures hardware-neutral.
- **Verify** Run twice on the same runner and verify metrics, machine details and the two sample modes are clearly labeled.

### PER-14 Network minimization for river currents

- **Wave** 2.
- **Goal** Reduce repeated updates to clients that stay in the same channel.
- **Implementation** Send changed current regions with a bounded TTL and reset clients on dimension changes. Version the payload with a safe compatibility fallback.
- **Verify** Measure byte counts for stationary and moving players, then verify direction and reconnect behavior.

### PER-15 Query and generation tile separation

- **Wave** 2.
- **Goal** Keep far-away locate and map queries from evicting nearby generation work.
- **Implementation** Separate request classes with a small bounded read cache and promote data only when normal chunk generation claims it.
- **Verify** Stress map previews, locates and actual exploration together and compare nearby hit rates and memory.

### PER-16 Server configuration health check

- **Wave** 1.
- **Goal** Catch invalid threading or tile values before an operator starts a world.
- **Implementation** Validate config ranges, warn about mismatched world-fixed tile size and report effective values through diagnostics.
- **Verify** Load missing, malformed and extreme config files, then check server startup and world-fixed overrides.

### PER-17 Deterministic reload isolation

- **Wave** 1.
- **Goal** Keep rebuilt datapacks and modifiers from affecting other worlds.
- **Implementation** Audit registry and feature ownership per server run and pin in-flight jobs to the registry snapshot they began with.
- **Verify** Use reload and sequential world fixtures on both loaders and verify no duplicate features or stale cache entries.

### PER-18 Performance profile snapshots

- **Wave** 2.
- **Goal** Let administrators save and compare performance without sharing sensitive data.
- **Implementation** Export a compact JSON record with timings, mod and game versions, anonymized world identifier and optional coordinates.
- **Verify** Round-trip snapshots and verify seeds and absolute file paths are absent by default.

### PER-19 Concurrent test seed matrix

- **Wave** 1.
- **Goal** Find issues that only occur under parallel generation.
- **Implementation** Run reference presets with one and several workers and compare reproducible base/surface samples plus decorated-chunk tolerance.
- **Verify** Verify a synthetic order-dependent test is flagged and compare results on both loaders.

### PER-20 Resource reload and texture lifetime

- **Wave** 1.
- **Goal** Keep repeated preview use from consuming growing GPU memory.
- **Implementation** Audit map texture creation and close ownership across texture reload, resize and switching presets. Add debug counters for live textures.
- **Verify** Loop through presets and resize the window, then confirm live texture count returns to baseline.

### PER-21 Idle tile reclamation

- **Wave** 2.
- **Goal** Let long-running servers reclaim stale terrain work predictably.
- **Implementation** Distinguish completed tiles from player-held and structure-held references, reclaim only inactive entries and sample expiry cheaply.
- **Verify** Run exploration then idle, and check heap recovery without extra tile rebuilds for still-active players.
