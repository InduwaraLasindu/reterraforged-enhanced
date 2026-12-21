#!/usr/bin/env bash
set -eu
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
base=common/src/main/java/raccoonman/reterraforged/world/worldgen
java -m jdk.compiler/com.sun.tools.javac.Main -d "$out" "$base"/wildlands/{Field,Hillslope,Weathering,Succession}.java "$base"/feature/template/TreePlacementEngine.java tools/CheckLiving.java
java -XX:ActiveProcessorCount=4 -cp "$out" raccoonman.reterraforged.world.worldgen.wildlands.CheckLiving
