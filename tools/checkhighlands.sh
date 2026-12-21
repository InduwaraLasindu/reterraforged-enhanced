#!/usr/bin/env bash
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
w=common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands
javac -d "$out" "$w"/{Field,Relief,EpicScale,Badlands,Caverns,Sinkhole,Scatter}.java tools/{EpicTerrainCheck,HighlandsCheck}.java
java -cp "$out" EpicTerrainCheck
java -cp "$out" raccoonman.reterraforged.world.worldgen.wildlands.HighlandsCheck
