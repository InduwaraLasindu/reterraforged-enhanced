"""Run on all ClimateWindows CSV shards. Each 64-row group is one 8x8 window."""
import csv
from collections import Counter, defaultdict
from statistics import mean
import sys

windows = set()
counts = Counter()
matches = defaultdict(list)
worst = (0, ())
timings = []
runs = Counter()
for name in sys.argv[1:]:
    with open(name) as stream:
        rows = list(csv.DictReader(stream))
    assert len(rows) % 64 == 0
    for offset in range(0, len(rows), 64):
        group = rows[offset:offset+64]
        seed, scale, ox, oz = (int(group[0][k]) for k in ('seed', 'scale', 'x', 'z'))
        key = seed, scale, ox, oz
        assert key not in windows
        windows.add(key)
        counts[seed, scale] += 1
        cells = {}
        for r in group:
            assert (int(r['seed']), int(r['scale'])) == (seed, scale)
            cells[int(r['x']), int(r['z'])] = int(r['y']), float(r['wet']), float(r['heat'])
            timings.append(int(r['ns']))
        for dx, dz in ((1, 0), (0, 1)):
            # Runs of adjacent .68 crossings along a fixed grid line, capped by window size.
            for i in range(1, 8):
                run = 0
                for line in range(8):
                    x, z = ox+dx*i+dz*line, oz+dz*i+dx*line
                    crossed = (cells[x, z][2] >= .68) != (cells[x-dx, z-dz][2] >= .68)
                    run = run+1 if crossed else 0
                    coord = x if dx else z
                    width = 128 if coord%128 == 0 else 16 if coord%16 == 0 else 1
                    runs[width] = max(runs[width], run)
            for line in range(8):
                # Same axis, same transect and identical signed block rise.
                control = defaultdict(list)
                boundary = []
                for i in range(1, 8):
                    x, z = ox+dx*i+dz*line, oz+dz*i+dx*line
                    y, wet, heat = cells[x, z]
                    py, pw, ph = cells[x-dx, z-dz]
                    step = abs(wet-pw), abs(heat-ph)
                    worst = max(worst, (step[0], (seed, scale, x, z, dx, dz)))
                    coord = x if dx else z
                    if coord % 16:
                        control[y-py].append(step)
                    else:
                        boundary.append((128 if coord%128 == 0 else 16, y-py, step))
                for width, rise, step in boundary:
                    ref = control[rise]
                    matches[width, bool(ref)].append((step, ref))

assert len(counts) == 96 and set(counts.values()) == {8}
assert len({s for s, _ in counts}) == 32 and {k for _, k in counts} == {1, 5, 10}
print(len(windows), 'windows', len({w[2:] for w in windows}), 'footprints', worst, 'p95 ns', sorted(timings)[len(timings)*95//100])
print("max .68 run by alignment", dict(runs))
for width in (16, 128):
    pairs = matches[width, True]
    print(width, 'matched', len(pairs), 'unmatched', len(matches[width, False]))
    for i, field in enumerate(('wet', 'heat')):
        print(field, 'edge', mean(v[i] for v, _ in pairs),
              'control', mean(mean(t[i] for t in ref) for _, ref in pairs))
