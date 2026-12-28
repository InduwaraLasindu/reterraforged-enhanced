"""Rebuild the 26.4 tag membership table from the target server data."""
import json, re, sys, zipfile
from pathlib import Path
base = Path("common/src/main/java/raccoonman/reterraforged")
parents = re.findall(r'new Range\("([^"]+)"', (base/"world/worldgen/wildlands/TrailBiomes.java").read_text())
prefix = "data/minecraft/tags/worldgen/biome/"
with zipfile.ZipFile(sys.argv[1]) as jar:
    tags = {k[len(prefix):-5]:json.loads(jar.read(k))["values"] for k in jar.namelist()
            if k.startswith(prefix) and k.endswith(".json")}

def members(tag):
    for item in tags[tag]:
        if isinstance(item,dict):
            item=item["id"]
        if item.startswith("#"):
            yield from members(item[1:].removeprefix("minecraft:"))
        else:
            yield item.removeprefix("minecraft:")

rows=[]
for parent in parents:
    group = sorted(t for t in tags if parent in set(members(t)))
    assert "is_overworld" in group
    rows.append(f'            case "{parent}" -> "{" ".join(group)}";')
(base/"data/worldgen/TrailTags.java").write_text("""package raccoonman.reterraforged.data.worldgen;

// Generated from 26.4 by tools/trail-tags.py. Datagen holders have no bound tags.
final class TrailTags {
    static String names(String parent) {
        return switch (parent) {
"""+"\n".join(rows)+"""
            default -> throw new IllegalArgumentException(parent);
        };
    }
}
""")
