#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
w=common/src/main/java/raccoonman/reterraforged/world/worldgen/wildlands
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" "$w"/{Field,Relief,EpicScale,Scatter,Hillslope,Channel,Weathering}.java tools/HeadwatersCheck.java
java -Xmx512m -XX:ActiveProcessorCount=4 -cp "$out" raccoonman.reterraforged.world.worldgen.wildlands.HeadwatersCheck
f=common/src/main/java/raccoonman/reterraforged/world/worldgen/feature/template
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" "$f"/Courtyard.java tools/CheckCourtyard.java
java -cp "$out" raccoonman.reterraforged.world.worldgen.feature.template.CheckCourtyard
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" "$f"/SculptedCrown.java tools/CheckCrown.java
java -Xmx512m -cp "$out" raccoonman.reterraforged.world.worldgen.feature.template.CheckCrown
