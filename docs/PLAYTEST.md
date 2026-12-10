# Automated Minecraft playtests

[Open Minecraft playtest in GitHub Actions](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/workflows/playtest.yml).

GitHub launches a dedicated server and a real windowed Minecraft client on a virtual monitor. The client uses the
mod's existing playtest controls to open the preset editor, fly to terrain viewpoints and take PNG screenshots.

## Start a run

1. Open **Actions → Minecraft playtest → Run workflow** on the `main` branch.
2. Choose a Minecraft version or **all**, a loader or **both**, and **full** or **world**. The version choices follow
   the [support matrix](roadmap/README.md#minecraft-targets). Enter an optional source ref to check a different
   branch, tag, or exact commit in the fork when comparing two runs.
3. Keep **standard** for the baseline or choose **distant-horizons** for its normal rendering. Choose
   **distant-horizons-seedgen** or **voxy-seedgen** for a separate client with just that renderer and its SeedGen add-on.
   Voxy uses Fabric. The pinned profiles cover 1.21.11, 26.1.2 and 26.2 for both renderers, and 26.3 for Distant
   Horizons only. Neither SeedGen profile has a matching 26.4 release. Use a single matching target and loader.
4. Open the completed run and download its `playtest-<version>-<loader>-<profile>-<attempt>` artifact.

Changes to generator or loader source, resources, build configuration and test tooling trigger a full playtest on
the affected maintained branch. For a change that spans Minecraft versions, use **all** to capture a fresh set across
the matrix. A newer run for the same branch and selection replaces an in-progress run.

`world` exports Default on the dedicated server, starts a new fixed-seed test world and runs the self-checks. The
client reopens a copy, saves and reloads a preset, then captures the preview, mountain, desert, river, spawn
overview and village. The camera also visits two fixed X/Z targets for comparing commits. `full` additionally
changes settings through the editor, creates a world from those settings and captures the editor and creation screens.

The SeedGen profiles download the authors' matching releases at test time and record their file hashes. They use a
copy of the control world and photograph the same river bend from outside and inside Minecraft's 16-chunk view.
The report requires evidence that the add-on actually generated distant terrain. A fallback to normal generation or
a client without SeedGen output is listed separately. Compare both pictures by eye before claiming terrain parity.

## Review a change

| In the artifact | What it contains |
| --- | --- |
| `index.html` and `screenshots/` | A gallery of original Minecraft PNGs. Open the index after extracting the ZIP. |
| `report.md` and `report.json` | Pass/fail, failures, commit, game version, loader, profile, seed, timings, terrain hashes and a list of screenshots. |
| `terrain/` | Heights and biome samples, weather samples when available and the exact exported preset. |
| `logs/` | Build and server output, client and graphics output, and any crash reports. |

For before/after reviews, use the same game version, loader, profile, seed and fixed camera targets. A mountain or
river found by searching around spawn can move as the generator changes. Compare those screenshots for overall
appearance and use the fixed targets to examine terrain at the same coordinates. The reference seed is `20261013`.

ChatGPT can retrieve the latest run directly through GitHub. To request a review of a particular commit, share
its **Actions run link**. ChatGPT can read the report, inspect screenshots and diagnose failures from the raw logs. GitHub holds the files for up to 90 days. Record useful
results and links in the [version change notes](changes/README.md). For a longer-lived visual comparison, retain the
chosen before/after images with the release evidence.

The virtual display uses software graphics. The screenshots and functional results reflect that setup. Use a GPU
machine for shader, driver or frame-rate comparisons. Automatic screenshots use new test worlds and their copies.
Upgrade testing for a player's existing save remains a separate test.
To use a GPU on Linux, run from an X session with `PLAYTEST_DISPLAY=existing LIBGL_ALWAYS_SOFTWARE=0`.

## Add another Minecraft target

Point the workflow's target map and picker at the new game branch and give that branch the same push trigger used
by the maintained branches. The runner reads the branch's game, Java and loader versions from `gradle.properties`
and uses its own `tools/servertest.sh` and `tools/clienttest.sh`. Both helpers need to work on the new version.

For a local Linux run with the graphics packages installed, use a disposable checkout as the first argument.
The existing client and server helpers recreate their fixture worlds. Use a separate output directory.

```bash
export PLAYTEST_LOADER=fabric PLAYTEST_SUITE=full
bash tools/playtest.sh ../disposable-checkout /tmp/rtf-evidence
python3 tools/playtest-report.py ../disposable-checkout /tmp/rtf-evidence
```
