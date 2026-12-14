"""Package the add-on's original live trees and its exact Natural exports."""

import argparse
import gzip
import json
from pathlib import Path
import struct
import sys

VINES = ("east", "west", "south", "north")


def block_code(block, properties, palette):
    props = dict(properties)
    if block in {palette["leaf"], palette["alternate_leaves"][0]}:
        assert props == dict(distance=props["distance"], persistent="false", waterlogged="false")
        distance = int(props["distance"])
        assert 1 <= distance <= 6
        return (19 if block == palette["alternate_leaves"][0] else 2) + distance
    for key, first in (("log", 0), ("wood", 9), ("stripped", 12)):
        if block == palette[key]:
            assert set(props) == {"axis"}
            return first + "xyz".index(props["axis"])
    if block == "minecraft:vine":
        side, = [side for side in VINES if props[side] == "true"]
        assert props == {direction: "true" if direction == side else "false" for direction in (*VINES, "up")}
        return 15 + VINES.index(side)
    if block == "minecraft:moss_carpet" and not props:
        return 19
    raise ValueError(f"Unsupported Natural export state {block} {properties}")


def write_shape(path, variants, palette):
    packed = bytearray(b"RTFT\x01")
    packed.extend(struct.pack(">H", len(variants)))
    for blocks in variants:
        assert blocks[(0, 0, 0)][0] == palette["log"]
        assert any(block == palette["leaf"] for block, _ in blocks.values())
        packed.extend(struct.pack(">H", len(blocks)))
        for (x, y, z), (block, properties) in sorted(blocks.items()):
            assert -15 <= x <= 15 and -15 <= z <= 15 and 0 <= y <= 40
            state = block_code(block, properties, palette)
            voxel = (x + 15) | ((z + 15) << 5) | (y << 10) | (state << 16)
            packed.extend(voxel.to_bytes(3, "big"))
    with path.open("wb") as out:
        with gzip.GzipFile(filename="", fileobj=out, mode="wb", mtime=0) as archive:
            archive.write(packed)
    print(f"{path.name}: {len(variants)} variants, {path.stat().st_size} bytes", flush=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("tree_pack", type=Path, help="checkout of RTF-Tree-Generation-Enhanced")
    parser.add_argument("output", type=Path, nargs="?", default=Path(
        "common/src/main/resources/reterraforged/enhanced_trees"
    ))
    parser.add_argument("--catalog", type=Path, required=True, help="catalog.json from the add-on explorer export")
    args = parser.parse_args()
    sys.path.insert(0, str(args.tree_pack.resolve()))
    from advanced import LEAF, LOG, SHAPES, build_shape
    from build_library import profiles
    from decorations import decorate, enrich_profiles, resolve

    args.output.mkdir(parents=True, exist_ok=True)
    shapes = sorted(set(SHAPES) - {"dead", "mangrove"})
    # Resolve with a complete reference palette so the file can retain the exact
    # material roles even when an installed species intentionally has no wood or stripped log.
    palette = dict(log=LOG, leaf=LEAF, wood="minecraft:oak_wood", stripped="minecraft:stripped_oak_log",
                   alternate_leaves=["minecraft:birch_leaves"])
    for shape in shapes:
        live = [(index, tier, blocks) for index, tier, blocks, *_ in build_shape(shape)
                if tier not in {"deadfall", "rare"}]
        if shape == "round":
            # The established maple appearance uses the add-on's Clean style.
            write_shape(args.output / "round.bin.gz", [blocks for _, _, blocks in live], palette)
        natural = [resolve(blocks, decorate(blocks, shape, index, tier, "natural"), palette)
                   for index, tier, blocks in live]
        write_shape(args.output / f"{shape}-natural.bin.gz", natural, palette)

    inventory = json.loads((args.tree_pack / "catalog/inventory.json").read_text())
    entries, _ = profiles(inventory)
    published = json.loads(args.catalog.read_text())
    if published["geometry_version"] != "2.2-builder-details":
        raise ValueError("Unexpected add-on catalogue version")
    published_by_id = {entry["id"]: entry for entry in published["profiles"]}
    pairs = set()
    for entry in enrich_profiles(entries, inventory):
        if not entry["leaf"] or entry["shape"] not in shapes:
            continue
        original = published_by_id[entry["id"]]
        assert all(original[key] == entry[key] for key in ("log", "leaf", "shape", "wood", "stripped"))
        alternate = original.get("alternate_leaves", [])
        pairs.add((entry["log"], entry["leaf"], entry["shape"], entry.get("wood") or "-",
                   entry.get("stripped") or "-", alternate[0] if alternate else "-"))
    (args.output / "palettes.tsv").write_text(
        "".join("\t".join(row) + "\n" for row in sorted(pairs)), encoding="utf-8"
    )


if __name__ == "__main__":
    main()
