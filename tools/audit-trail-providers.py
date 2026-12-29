"""Inspect provider resources offline. Blockstate files do not establish runtime tags."""
from pathlib import Path
import json
import sys
import zipfile

root = Path(__file__).resolve().parents[1] / "common/src/main"
catalog = (root / "resources/reterraforged/enhanced_trees/palettes.tsv").read_text().splitlines()
mapping = (root / "java/raccoonman/reterraforged/world/worldgen/feature/template/ForestBiomes.java").read_text()
if len(sys.argv) < 2:
    raise SystemExit("Supply provider jars to inspect")
for path in sys.argv[1:]:
    with zipfile.ZipFile(path) as jar:
        files = set(jar.namelist())
        if "fabric.mod.json" in files:
            meta = json.loads(jar.read("fabric.mod.json"))
            print(meta["id"], meta["version"], "minecraft", meta.get("depends", {}).get("minecraft"))
        blocks = {f.split("/")[1] + ":" + Path(f).stem for f in files
                  if f.startswith("assets/") and "/blockstates/" in f and f.endswith(".json")}
        namespaces = {b.split(":")[0] for b in blocks} - {"minecraft"}
        for ns in sorted(namespaces):
            pairs = [row.split("\t")[:2] for row in catalog if row.startswith(ns + ":")]
            if not pairs:
                continue
            known = {log for log, leaf in pairs}
            extras = sorted(log for log in blocks if log.startswith(ns + ":") and log.endswith("_log")
                            and log[:-4] + "_leaves" in blocks and log not in known)
            features = sum(f.startswith(f"data/{ns}/worldgen/configured_feature/") and f.endswith(".json")
                           for f in files)
            print(ns, "catalog pairs", len(pairs), "configured feature files", features)
            missing = 0
            for log, leaf in pairs:
                if log in blocks and leaf in blocks:
                    continue
                alternate = next((line.split('"')[3] for line in mapping.splitlines()
                                  if f'case "{leaf}" -> "' in line), None)
                if log in blocks and alternate in blocks:
                    print("alternate", leaf, "=>", alternate)
                else:
                    missing += 1
                    print("unresolved", log, leaf)
            print("unresolved pairs", missing, "additional matching names", extras)
