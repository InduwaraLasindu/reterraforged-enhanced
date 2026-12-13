"""Pack the tree library's validated live geometry into version-neutral runtime resources."""

import argparse
import gzip
import json
from pathlib import Path
import struct
import sys


def write_shape(path, variants, log, leaf):
    packed = bytearray(b"RTFT\x01")
    variants = [blocks for _, tier, blocks, *_ in variants if tier not in {"deadfall", "rare"}]
    packed.extend(struct.pack(">H", len(variants)))
    for blocks in variants:
        assert blocks[(0, 0, 0)][0] == log
        assert any(block == leaf for block, _ in blocks.values())
        packed.extend(struct.pack(">H", len(blocks)))
        for (x, y, z), (block, properties) in sorted(blocks.items()):
            assert -15 <= x <= 15 and -15 <= z <= 15 and 0 <= y <= 40
            props = dict(properties)
            if block == log:
                state = "xyz".index(props["axis"])
            elif block == leaf:
                distance = int(props["distance"])
                assert 1 <= distance <= 6
                state = distance + 2
            else:
                raise ValueError(f"Unexpected material: {block}")
            voxel = (x + 15) | ((z + 15) << 5) | (y << 10) | (state << 16)
            packed.extend(voxel.to_bytes(3, "big"))
    path.write_bytes(gzip.compress(packed, mtime=0))
    print(f"{path.name}: {len(variants)} variants, {path.stat().st_size} bytes", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tree_pack", type=Path, help="checkout of RTF-Tree-Generation-Enhanced")
    parser.add_argument("output", type=Path, nargs="?", default=Path(
        "common/src/main/resources/reterraforged/enhanced_trees"
    ))
    args = parser.parse_args()
    sys.path.insert(0, str(args.tree_pack.resolve()))
    from advanced import LEAF, LOG, SHAPES, build_shape
    from build_library import profiles

    args.output.mkdir(parents=True, exist_ok=True)
    shapes = sorted(set(SHAPES) - {"dead", "mangrove"})
    for shape in shapes:
        write_shape(args.output / f"{shape}.bin.gz", build_shape(shape), LOG, LEAF)

    inventory = json.loads((args.tree_pack / "catalog/inventory.json").read_text())
    entries, _ = profiles(inventory)
    pairs = {(p["log"], p["leaf"], p["shape"]) for p in entries
             if p["leaf"] and p["shape"] in shapes}
    pairs.add(("minecraft:pale_oak_log", "minecraft:pale_oak_leaves", "wide"))
    (args.output / "palettes.tsv").write_text(
        "".join("\t".join(row) + "\n" for row in sorted(pairs)), encoding="utf-8"
    )


if __name__ == "__main__":
    main()
