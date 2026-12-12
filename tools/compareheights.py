"""Compare complete 'rtf heights' grids. Exit 0 for a match, 1 for differences, 2 for invalid evidence."""

import argparse

from terrain_evidence import HEIGHTS, read_pair


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("reference")
    parser.add_argument("candidate")
    parser.add_argument("mode", nargs="?", default="all", choices=("heights", "ground", "all", "world"),
                        help="world allows the historical one-block generator estimate difference")
    args = parser.parse_args()
    mode = args.mode
    required = {
        "heights": {"base"}, "ground": {"ground"}, "all": {"base", "ground"}, "world": {"base", "ground"},
    }[mode]
    try:
        a, b = read_pair(args.reference, args.candidate, HEIGHTS, required)
    except (OSError, ValueError) as error:
        print(f"FAIL invalid terrain evidence: {error}")
        return 2

    differences = []
    near = 0
    checks = 0
    if "base" in required:
        for x, z in sorted(HEIGHTS["base"]):
            height_a, biome_a = a["base"][x, z]
            height_b, biome_b = b["base"][x, z]
            checks += 1
            if mode == "world" and abs(height_a - height_b) == 1:
                near += 1
            elif height_a != height_b:
                differences.append(f"height at {x},{z}: {height_a} / {height_b}")
            if mode in {"all", "world"}:
                checks += 1
                if biome_a != biome_b:
                    differences.append(f"biome at {x},{z}: {biome_a} / {biome_b}")
    if "ground" in required:
        for x, z in sorted(HEIGHTS["ground"]):
            ground_a, ground_b = a["ground"][x, z], b["ground"][x, z]
            checks += 1
            if ground_a != ground_b:
                differences.append(f"ground at {x},{z}: {ground_a} / {ground_b}")
    if differences:
        print(f"FAIL {len(differences)} of {checks} checks differ: " + "; ".join(differences[:6]))
        return 1

    status = "matched" if near else "identical"
    deviation = f", including {near} one-block legacy height deviations" if near else ""
    print(f"PASS {checks} checks {status} ({mode}){deviation}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
