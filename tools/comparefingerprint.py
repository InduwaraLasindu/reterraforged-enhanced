"""Compare complete 'rtf fingerprint' grids. Exit 0 for a match, 1 for differences, 2 for invalid evidence."""

import argparse

from terrain_evidence import FINGERPRINT, read_pair


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference")
    parser.add_argument("candidate")
    args = parser.parse_args()
    kinds = ("base", "surface", "full")
    try:
        a, b = read_pair(args.reference, args.candidate, FINGERPRINT, set(kinds))
    except (OSError, ValueError) as error:
        print(f"FAIL invalid fingerprint evidence: {error}")
        return 2

    differences = {
        kind: sorted(point for point in FINGERPRINT[kind] if a[kind][point] != b[kind][point])
        for kind in kinds
    }
    if not any(differences.values()):
        print(f"PASS {sum(len(a[kind]) for kind in kinds)} fingerprint samples identical")
        return 0

    counts = ", ".join(f"{kind} {len(points)} of {len(FINGERPRINT[kind])}"
                       for kind, points in differences.items() if points)
    examples = "; ".join(f"{kind} {point}: {a[kind][point]} -> {b[kind][point]}"
                         for kind, points in differences.items() for point in points[:3])
    print(f"FAIL differ: {counts} ({examples})")
    for point in differences["full"][:5]:
        if point not in a["fullblocks"] or point not in b["fullblocks"]:
            continue
        before, after = a["fullblocks"][point], b["fullblocks"][point]
        deltas = {key: after.get(key, 0) - before.get(key, 0)
                  for key in before.keys() | after.keys() if before.get(key) != after.get(key)}
        print(f"  full {point}: " + " ".join(f"{block}@{section}{delta:+d}"
                                             for (block, section), delta in sorted(deltas.items())))
    return 1


if __name__ == "__main__":
    raise SystemExit(main())
