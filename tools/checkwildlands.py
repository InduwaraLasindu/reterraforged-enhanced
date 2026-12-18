"""Check the preset actually exported by Minecraft and its real river flow sample."""
from pathlib import Path
from zipfile import ZipFile
import sys, json, re

loader = sys.argv[1]
with ZipFile(f"run/server-{loader}/reterraforged-preset.zip") as pack:
    configs = [json.loads(pack.read(n)) for n in pack.namelist() if n.endswith(".json") and b'"wildlands"' in pack.read(n)]
    assert any(isinstance(v, dict) and v.get("miscellaneous", {}).get("wildlands") and
               v["miscellaneous"].get("enhancedTreeLibrary") for v in configs), "Wrong terrain or tree profile"
heights = Path(f"run/heights-{loader}.txt").read_text().splitlines()
land = [int(row.split()[3]) for row in heights if row.startswith("base ")]
assert min(land) < 63 and max(land) > 125, (min(land), max(land))
print(f"Wildlands {loader} sampled {len(land)} base columns from {min(land)} to {max(land)}")
report = Path(f"run/streamsflow-{loader}.txt").read_text().splitlines()[0]
print(report)
for test in ("flow", "push on an item after 20 ticks"):
    m = re.search(re.escape(test) + r": downstream (\d+), upstream (\d+), sideways (\d+), none (\d+)", report)
    assert m, test
    along, against, side, still = map(int, m.groups())
    assert along > 0 and along >= 4 * (against + side + still), (test, m.groups())
