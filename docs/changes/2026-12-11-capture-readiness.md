# Capture readiness timing — 11 December 2026

## Evidence

Run 48728285324 completed the build, server checks and client stages for all four SeedGen targets. The failing Voxy targets (1.21.11 and 26.2 Fabric) each reported 34 missing chunks at the first mountain capture. The 1.21.11 Fabric Distant Horizons target reported pending renderer work with zero missing chunks at seven captures. All three clients exited cleanly.

## Change

The old capture check stopped after 60 probes, approximately 30 additional game seconds. The revised check uses a three-minute monotonic deadline from the camera teleport and logs progress every ten seconds during readiness polling. It still requires all checked foreground chunks and three consecutive empty renderer-queue observations. A deadline failure still produces a diagnostic screenshot and a failing report.

The shared runner allows 25 minutes for standard world captures and 45 minutes for SeedGen captures to cover these per-camera deadlines. The workflow job limit is increased from 90 to 180 minutes so the build, server, capture stages, and evidence upload have time to finish; individual stage limits still apply. This batch applies to the existing readiness checks on 1.21.11, 26.2, 26.3 and 26.4. The 26.1.2 and best-effort 1.21.1 branches do not have this check.

## Verification and limitations

Existing offline playtest regression tests pass (14 tests). Full builds and new in-game captures are pending. This is a candidate timing fix. It has not established that the renderer will settle within the longer deadline. Software-rendered evidence cannot establish hardware performance. Save formats, terrain generation and preset behavior are unchanged.
