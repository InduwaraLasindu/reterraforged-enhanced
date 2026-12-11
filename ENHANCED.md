# ReTerraForged Enhanced for Minecraft 26.3

This branch builds Enhanced for Fabric and NeoForge on Minecraft 26.3. The pinned upgrade reference is
[From the Ashes 0.0.36](https://github.com/Vladeezyy/reterraforged/releases/tag/v0.0.36-26.3).
Use JDK 25 and run `./gradlew build` or `gradlew.bat build` on Windows.

The [Enhanced roadmap](https://github.com/InduwaraLasindu/reterraforged-enhanced/blob/main/docs/roadmap/README.md) tracks
work across Minecraft versions. The [Actions runs](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions)
show build and compatibility results. Report issues in [Enhanced](https://github.com/InduwaraLasindu/reterraforged-enhanced/issues).

## Rock layers during concurrent chunk generation

The [NeoForge SeedGen playtest](https://github.com/InduwaraLasindu/reterraforged-enhanced/actions/runs/48707983408/job/149723913440)
stopped during world entry. While the first chunk was creating its rock layers, the development class loader ran
a second chunk on the same thread. Both requested the same unfinished cache entry. Java rejected the nested update.

The cache now checks for existing layers, builds missing layers outside the map and keeps the first completed
result. Two simultaneous first requests may each do the initial calculation. Both use the same world and layer
seed. The normal cached path only reads the map. No preset or save format changes are required.
The server self-test now reproduces the nested request and checks that both callers see the same completed list.
