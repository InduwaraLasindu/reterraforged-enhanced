#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
base=common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands
javac -d "$out" "$base"/{Mosaic,Channel,Field,Hillslope,Weathering,EpicScale}.java tools/CheckMosaic.java
java -XX:ActiveProcessorCount=4 -cp "$out" raccoonman.reterraforged.world.worldgen.wildlands.CheckMosaic
