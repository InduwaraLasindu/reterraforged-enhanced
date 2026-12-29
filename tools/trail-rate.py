"""Report FULL requests separately from isolated terrain and path planning."""
import math
import re
import sys
from pathlib import Path

log = Path(sys.argv[1]).read_text(errors="replace")
records = re.findall(r"\[Trails FULL requests\] chunks=(\d+) elapsedNs=(\d+) chunksPerSecond=([0-9.eE+-]+)", log)
if not records:
    raise SystemExit("No Trails FULL request measurement")
for chunks, elapsed, reported in records:
    if int(chunks) != 72 or int(elapsed) <= 0:
        raise SystemExit("Incomplete 8 x 3 x 3 survey")
    rate = int(chunks) * 1e9 / int(elapsed)
    if not math.isclose(rate, float(reported), rel_tol=1e-6):
        raise SystemExit("Inconsistent chunk rate")
    print(f"**{sys.argv[2]}** • {rate:.2f} chunks/s over {chunks} synchronous FULL requests "
          f"({int(elapsed)/1e9:.2f} s, may include loaded chunks)")

# Complement the cold summit check with the opposite failure mode.
# Provider runs do not export the standalone terrain CSV.
if sys.argv[2] in ("fabric", "neoforge"):
    import csv
    with Path(sys.argv[1]).with_name("rtf-mosaic.csv").open() as source:
        rows = list(csv.DictReader(source))
    warm = [r for r in rows if float(r["temperature"]) >= .68]
    if not warm or any("snow" in r["material"] for r in warm):
        raise SystemExit("Missing warm control or unexpected snow in warm terrain")
    print(f"Warm control • {len(warm)} columns without snow")
