# Automated Minecraft playtests

[Open Minecraft playtest in GitHub Actions](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/workflows/playtest.yml).

GitHub launches a dedicated server and a real windowed Minecraft client on a virtual monitor. The client uses the
mod's existing playtest controls to open the preset editor, fly to terrain viewpoints and take PNG screenshots.

## Start a run

1. Open **Actions → Minecraft playtest → Run workflow** on the `main` branch.
2. Choose a Minecraft version or **all**, a loader or **both**, and **full** or **world**. The version choices follow
   the [support matrix](roadmap/README.md#minecraft-targets). Enter an optional source ref to check a different
   branch, tag, or exact commit in the fork when comparing two runs.
3. Keep **standard** for a baseline or choose **distant-horizons** to test that renderer alone. For two separate
   clients, select **seedgen** and choose a supported game version. For just one client, select
   **distant-horizons-seedgen** or **voxy-seedgen**. The planner filters **all** and **both** to the available
   combinations below. It explains when a selection has no match.
4. Open the completed run and download its `playtest-<version>-<loader>-<profile>-<attempt>` artifact.

Changes to generator or loader source, resources, build configuration and test tooling trigger a full playtest on
the affected maintained branch. For a change that spans Minecraft versions, use **all** to capture a fresh set across
the matrix. A newer run for the same branch and selection replaces an in-progress run.

`world` exports Default on the dedicated server, starts a new fixed-seed test world and runs the self-checks. The
client reopens a copy, saves and reloads a preset, then captures the preview, mountain, desert, river, spawn
overview and village. The camera also visits two fixed X/Z targets for comparing commits. `full` additionally
changes settings through the editor, creates a world from those settings and captures the editor and creation screens.

## Compare SeedGen with real terrain

Each supported version push schedules the full standard runs plus independent world-only jobs for each matching
SeedGen profile on that exact commit. A playtest tooling PR to main exercises the two Fabric clients on 1.21.11,
Fabric Voxy on 26.2 and NeoForge Distant Horizons on 26.3. These are test targets. See the
[compatibility record](COMPATIBILITY.md) for results.

| Minecraft | Distant Horizons + SeedGen 0.9.1, Fabric and NeoForge | Voxy + SeedGen 0.3.1, Fabric only |
| --- | --- | --- |
| 26.4 | Waiting for the add-on | Waiting for matching releases |
| 26.3 | 3.3.4 | Waiting for the add-on |
| 26.2 | 3.3.3 | 0.2.19-beta with Sodium 0.9.1 |
| 26.1.2 | 3.3.3 | 0.2.18-beta with Sodium 0.9.1 |
| 1.21.11 | 3.3.3 | 0.2.16-beta with Sodium 0.8.12 |

Each job downloads the authors' releases using [pinned Modrinth IDs](../tools/playtest_profiles.py), checks the
loader, game version and SHA-512, and records the exact files. SeedGen 0.9.1 expects a Java `HashMap` in the
Distant Horizons generator registry. DH 3.4.1 changed it to `ConcurrentHashMap`, which broke the add-on's
accessor. The 3.3.x selection applies only to the paired test. When updating, recheck the registry and both loaders.

The dedicated server uses Enhanced without the renderers. It exports Default, runs self-checks and saves height
samples. Each client opens its own copy. The standard profile also runs the long weather scan.

1. Check `logs/lod-mods.json`, `logs/world-client-mods.txt` and `logs/server-mods.txt` for isolation.
2. Read `seedgen.state` in `report.json`. **generated** requires a positive count of Overworld sections from
   Distant Horizons SeedGen or a populated detail level from Voxy SeedGen. The integrated DH server may report
   cumulative `[dhstats]` every 250 sections. For shorter runs, the test reads SeedGen 0.9.1's
   `SeedWorldGenerator.TOTAL_SECTIONS` every ten seconds. See `seedgen.observed_sections` for the highest
   sampled count. Both sources require a positive count after the Overworld queue starts and no other
   dimension queue in the log. An inaccessible counter alone cannot confirm generation. Voxy's
   `seedgen.tiles.populated_in_log` counts populated levels in logged batches, excluding empty attempts.
   The optional `logs/dh-storage.json` counts nonempty rows by detail level in the Overworld
   database. On 26.3 the check looks under `dimensions/minecraft/overworld/data` in the test save.
   On 1.21.11 it uses the save's `data` directory. Ordinary chunks can produce those rows too, so the
   report never uses them as proof of SeedGen.
   Starting a generator, agreeing on nearby columns
   or taking screenshots is insufficient. A failed mixin or shader, an explicit fallback or absent output fails the test.
3. Review the six distant captures in order from `rtf-spot_1664_1915.png` through `rtf-spot_1664_1920.png`.
   Both tests use a 64-chunk LOD radius and hold the same horizontal camera position for about 150 seconds of
   game time. The slightly offset target names show whether gaps fill as the test progresses. The last far image
   looks 480 blocks ahead. Compare it with `rtf-spot_1664_1921.png` (120 blocks away, taken after the first near
   shot ending in `1922`). This river on seed `20261013` is away from the earlier camera route.
   The first view is outside the normal 16-chunk distance. Look for missing water, steps at
   the boundary, floating trees or a change of course when real chunks arrive. A positive output count alone
   cannot establish a visual match. Allow for different camera scale and pitch.

## Review a change

| In the artifact | What it contains |
| --- | --- |
| `index.html` and `screenshots/` | A gallery of original Minecraft PNGs. Open the index after extracting the ZIP. |
| `report.md` and `report.json` | Pass, limited or fail, diagnostics, commit, game version, client and server loaders, profile, seed, timings, terrain hashes and screenshots. |
| `terrain/` | Heights and biome samples, weather samples when available and the exact exported preset. |
| `logs/` | Build and server output, client and graphics output, and any crash reports. |

For before/after reviews, use the same game version, loader, profile, seed and fixed camera targets. A mountain or
river found by searching around spawn can move as the generator changes. Compare those screenshots for overall
appearance and use the fixed targets to examine terrain at the same coordinates. The reference seed is `20261013`.

ChatGPT can retrieve the latest run directly through GitHub. To request a review of a particular commit, share
its **Actions run link**. ChatGPT can read the report, inspect screenshots and diagnose failures from the raw logs. GitHub holds the files for up to 90 days. Record useful
results and links in the [version change notes](changes/README.md). For a longer-lived visual comparison, retain the
chosen before/after images with the release evidence.

The virtual display uses software graphics. When llvmpipe reports GLSL 4.50, the Voxy client tries Zink over
software Vulkan only if its probe reports 4.60. Read `logs/opengl*.log` and `logs/voxy-renderer.txt`. Zink on
software Vulkan is **limited** at best. Shader compilation errors still fail the job. The 1.21.11 Voxy client
uses the branch's Fabric test loader 0.19.5. Its MixinExtras 0.5.5 handles multiple redirect targets in the
SeedGen add-on. The minimum loader stays unchanged for the normal client and the published mod.

The inherited development launcher can hang after `[RTF clienttest] done`. During 26.2 and 26.3 SeedGen
world tests, a Java 25 agent lets idle workers in Architectury's development classpath reader and remapper
retire after five seconds. Running tasks are left alone. The test agents are excluded from released mods.
Read `client_exit` and `warnings`
even if Actions is green. A shutdown watchdog after complete captures gives a **limited** result and a workflow
warning. A timeout, an unrelated failed launch, incomplete captures or missing completion message fails the test.
Automatic screenshots use new worlds. Save upgrades and GPU performance need separate checks.
To use a GPU on Linux, run from an X session with `PLAYTEST_DISPLAY=existing LIBGL_ALWAYS_SOFTWARE=0`.

To repeat all four SeedGen checks, set `JAVA21_HOME` and `JAVA25_HOME` to the matching JDKs and run the
following from the automation checkout. Each client uses a separate disposable worktree. The command
requires a new evidence directory and returns failure for any limited or failed result. Check
`seedgen.devices` in each report and review the distant shots even when all four pass.

```bash
git fetch origin 'refs/heads/mc/*:refs/remotes/origin/mc/*'
python3 -B tools/playtest-gpu.py ~/rtf-gpu-evidence
```

## Add another Minecraft target

Update `BRANCHES` in `tools/playtest_profiles.py` and the workflow picker. Give the branch the same push trigger used
by the maintained branches. The runner reads the branch's game, Java and loader versions from `gradle.properties`
and uses its own `tools/servertest.sh` and `tools/clienttest.sh`. Both helpers need to work on the new version.
Add only published, matching SeedGen dependencies. Update the expected job counts and run `python3 -B tools/test_playtest.py`.

For a local Linux run with the graphics packages installed, use a disposable checkout as the first argument.
The existing client and server helpers recreate their fixture worlds. Use a separate output directory.

```bash
export PLAYTEST_LOADER=fabric PLAYTEST_SUITE=full
bash tools/playtest.sh ../disposable-checkout /tmp/rtf-evidence
python3 tools/playtest-report.py ../disposable-checkout /tmp/rtf-evidence
```
