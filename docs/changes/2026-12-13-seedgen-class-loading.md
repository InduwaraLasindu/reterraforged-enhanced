# NeoForge 26.3 SeedGen development client

In [run 48838277277](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48838277277/job/150171213822),
the client crashed during chunk generation before it captured any terrain. The exception was a
`ClassCircularityError` for `MaterialRuleContext`. A suppressed stack shows an Architectury development transform
waiting for TinyRemapper input while the same worker ran another chunk task that needed the class being defined.

With SeedGen installed, the NeoForge development client now loads the material context during synchronous mod setup.
It does this once, before any world is open. The shipped client and dedicated servers keep the normal class loading
path. Render and generation settings, save formats and gameplay stay the same.

The follow-up playtest uses Distant Horizons 3.3.4 and SeedGen 0.9.1 in isolation. Successful world entry,
SeedGen section counts and terrain captures are the checks for this candidate. A CPU-only runner does not verify
graphics-driver behavior.
