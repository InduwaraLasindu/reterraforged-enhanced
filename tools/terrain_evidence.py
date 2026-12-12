"""Validate samples emitted by RTFWorldChecks and RTFFingerprint."""

import re


def grid(points):
    return {(x, z) for x in points for z in points}


def chunks(origins, size):
    return {(x + dx, z + dz) for x, z in origins
            for dx in range(size) for dz in range(size)}


FULL_CHUNKS = chunks(((150, -150), (-300, -500), (800, 300), (-900, 900), (267, -60), (267, -36)), 4)
HEIGHTS = {
    "base": grid(range(-2048, 2049, 128)),
    "ground": grid([16 * chunk + offset for chunk in range(20, 29) for offset in (2, 13)]),
}
FINGERPRINT = {
    "base": grid(range(-16384, 16385, 512)),
    "surface": chunks(((100, 100), (-400, 250), (600, -700), (-1200, -1200), (1500, 900)), 6),
    "full": FULL_CHUNKS,
    "fullblocks": FULL_CHUNKS,
}
RESOURCE = r"(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+"
BLOCK_COUNT = re.compile(rf"({RESOURCE})@([0-9]{{1,3}})=([0-9]{{1,4}})")


def number(value, minimum, maximum):
    if not re.fullmatch(r"-?[0-9]+", value):
        raise ValueError(f"invalid integer {value!r}")
    result = int(value)
    if not minimum <= result <= maximum:
        raise ValueError(f"integer out of range: {value}")
    return result


def parse_value(kind, values):
    if kind == "base" and len(values) == 2 and re.fullmatch(RESOURCE, values[1]):
        return number(values[0], -2048, 2048), values[1]
    if kind == "ground" and len(values) == 1:
        return number(values[0], -2048, 2048)
    if kind in {"surface", "full"} and len(values) == 1 and re.fullmatch(r"[0-9a-fA-F]{1,16}", values[0]):
        return int(values[0], 16)
    if kind == "fullblocks" and values:
        counts = {}
        for value in values:
            match = BLOCK_COUNT.fullmatch(value)
            if not match:
                raise ValueError(f"invalid block count {value!r}")
            block, section, count = match.groups()
            key = (block, int(section))
            if key in counts:
                raise ValueError(f"duplicate block count {value!r}")
            counts[key] = number(count, 1, 4096)
        return counts
    raise ValueError(f"invalid {kind} row")


def read_samples(path, manifest, required):
    rows = {kind: {} for kind in manifest}
    seed = None
    with open(path, encoding="utf-8") as file:
        for line_no, line in enumerate(file, 1):
            fields = line.split()
            if not fields:
                continue
            try:
                if fields[0] == "#":
                    if len(fields) != 3 or fields[1] != "seed" or seed is not None or any(rows.values()):
                        raise ValueError("expected one '# seed <signed long>' header")
                    seed = number(fields[2], -(1 << 63), (1 << 63) - 1)
                    continue
                if len(fields) < 4 or fields[0] not in manifest:
                    raise ValueError("unknown or incomplete sample row")
                kind, x, z, *values = fields
                point = (number(x, -30_000_000, 30_000_000), number(z, -30_000_000, 30_000_000))
                if point not in manifest[kind]:
                    raise ValueError(f"unexpected {kind} coordinates {point}")
                if point in rows[kind]:
                    raise ValueError(f"duplicate {kind} coordinates {point}")
                rows[kind][point] = parse_value(kind, values)
            except ValueError as error:
                raise ValueError(f"{path}:{line_no}: {error}") from error

    if seed is None:
        raise ValueError(f"{path}: missing seed header")
    for kind, expected in manifest.items():
        if kind in required or rows[kind]:
            missing = expected - rows[kind].keys()
            if missing:
                raise ValueError(f"{path}: missing {len(missing)} {kind} samples, first at {min(missing)}")
    return seed, rows


def read_pair(a, b, manifest, required):
    seed_a, rows_a = read_samples(a, manifest, required)
    seed_b, rows_b = read_samples(b, manifest, required)
    if seed_a != seed_b:
        raise ValueError(f"seed mismatch: {a} has {seed_a}, {b} has {seed_b}")
    return rows_a, rows_b
