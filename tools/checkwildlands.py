"""Check the preset actually exported by Minecraft and its real river flow sample."""
from pathlib import Path
from zipfile import ZipFile
import sys, json, re

loader = sys.argv[1]
log = Path(f"run/server-{loader}/console.log").read_text(errors="replace")
assert "[RTF WildSurface] painted a terrain column at scale 3" in log, "Wildlands material pass was skipped"
print("Wildlands material pass ran in the generated world")
with ZipFile(f"run/server-{loader}/reterraforged-preset.zip") as pack:
    configs = [json.loads(pack.read(n)) for n in pack.namelist() if n.endswith(".json") and b'"wildlands"' in pack.read(n)]
    assert any(isinstance(v, dict) and v.get("miscellaneous", {}).get("wildlands") and
               v["miscellaneous"].get("enhancedTreeLibrary") for v in configs), "Wrong terrain or tree profile"
heights = Path(f"run/heights-{loader}.txt").read_text().splitlines()
original = [int(row.split()[3]) for row in heights if row.startswith("base ")]
wide = [int(row.split()[3]) for row in heights if row.startswith("survey ")]
assert len(original) == 1089 and len(wide) >= 1681
print(f"Origin grid from {min(original)} to {max(original)}")
land = original + wide
assert min(land) < 63 and max(land) > 125, (min(land), max(land))
print(f"Wildlands {loader} sampled {len(land)} columns from {min(land)} to {max(land)}")
coords = next(row.split()[1:] for row in heights if row.startswith("summit "))
x, z, y = map(int, coords)
print(f"Generated peak sample at X {x}, Y {y}, Z {z}")
assert y > 125, "No elevated peak in the generated chunks"
report = Path(f"run/streamsflow-{loader}.txt").read_text().splitlines()[0]
print(report)
for test in ("flow", "push on an item after 20 ticks"):
    m = re.search(re.escape(test) + r": downstream (\d+), upstream (\d+), sideways (\d+), none (\d+)", report)
    assert m, test
    along, against, side, still = map(int, m.groups())
    if "--streams" in sys.argv:
        assert along > 0 and along >= 4 * (against + side + still), (test, m.groups())
    else:
        assert still > 0 and still >= 9 * (along + against + side), (test, m.groups())
        log = Path(f"run/server-{loader}/console.log").read_text()
        assert "Streams installed false, RTF current false" in log
