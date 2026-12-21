"""Verify that enabling enhanced trees affects tree blocks while preserving sampled terrain."""

from pathlib import Path
import sys


def read(path):
    terrain = {}
    trees = {}
    for row in Path(path).read_text(encoding="utf-8").splitlines():
        fields = row.split()
        if not fields:
            continue
        kind = fields[0]
        if kind in ("base", "surface"):
            terrain[tuple(fields[:3])] = fields[3:]
        elif kind == "fullblocks":
            # Full block counts are per section. Check tree blocks so another feature cannot
            # make an inactive toggle pass this comparison.
            trees[tuple(fields[1:3])] = {
                key: int(count)
                for key, count in (entry.split("=") for entry in fields[3:])
                if key.split("@")[0].endswith(("_log", "_wood", "_leaves"))
            }
    return terrain, trees


def main(off, on):
    terrain_off, trees_off = read(off)
    terrain_on, trees_on = read(on)
    if not terrain_off or terrain_off != terrain_on:
        raise SystemExit("FAIL: sampled base terrain, surface, or biomes changed")
    if not trees_off or trees_off.keys() != trees_on.keys():
        raise SystemExit("FAIL: expected matching full-chunk samples")
    changed = sum(trees_off[chunk] != trees_on[chunk] for chunk in trees_off)
    if not changed:
        raise SystemExit("FAIL: the tree library did not change sampled tree blocks")
    print(f"PASS: tree blocks changed in {changed}/{len(trees_off)} chunks; base and surface match")


if __name__ == "__main__":
    main(*sys.argv[1:])
