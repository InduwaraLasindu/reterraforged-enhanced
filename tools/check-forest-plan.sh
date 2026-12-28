#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
base=common/src/main/java/raccoonman/reterraforged/world/worldgen
javac -d "$out" "$base/wildlands/Field.java" "$base/feature/template/TreePlacementEngine.java" tools/CheckForestPlan.java
java -Xmx512m -XX:ActiveProcessorCount=4 -cp "$out" raccoonman.reterraforged.world.worldgen.feature.template.CheckForestPlan
