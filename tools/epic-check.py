"""Validate the exported Wildlands datapack and the engine's actual height samples."""
import json
from pathlib import Path
import sys
from zipfile import ZipFile

loader, requested = sys.argv[1], int(sys.argv[2])
root = Path("run")
path = root / ("server-" + loader)
log = (path / 'console.log').read_text(errors="replace")
assert f"[RTF WildSurface] painted a terrain column at scale {requested}" in log, "Wildlands material pass was skipped"
with ZipFile(path / 'reterraforged-preset.zip') as z:
    dim = json.loads(z.read('data/minecraft/dimension_type/overworld.json'))
    settings = json.loads(z.read('data/minecraft/worldgen/noise_settings/overworld.json'))
    preset = next(json.loads(z.read(n)) for n in z.namelist()
                  if n.endswith('.json') and b'"epicScale"' in z.read(n) and b'"miscellaneous"' in z.read(n))
    noise = settings['noise']
    misc = preset['miscellaneous']
    assert misc['epicScale'] == requested and misc['wildlands']
    for key in ('min_y', 'height'):
        assert dim[key] == noise[key], (key, dim[key], noise[key])
    assert dim['min_y'] >= -2032 and dim['min_y'] + dim['height'] <= 2032
    assert dim['height'] == dim['logical_height'] and dim['height'] % 16 == 0
    if requested == 10:
        assert (dim['min_y'], dim['height']) == (-2032, 4064)
    if requested == 1:
        assert (dim['min_y'], dim['height']) == (-64, 384)
    assert preset['caves']['ravineCarverProbability'] == 0
    assert preset['caves']['entranceCaveProbability'] == 0
data = (root / f"heights-{loader}.txt").read_text().splitlines()
heights = [int(line.split()[3]) for line in data if line.startswith(('base ', 'survey '))]
assert heights and min(heights) >= dim['min_y'] and max(heights) < dim['min_y'] + dim['height']
print(f"Level {requested}, {dim['height']} blocks, {len(heights)} height samples from {min(heights)} to {max(heights)}")
summit = next(line.split() for line in data if line.startswith("summit "))
x, z, ground = map(int, summit[1:])
print(f"Generated peak sample at X {x}, Y {ground}, Z {z}")
assert len(heights) >= 1089 + 1681
assert 125 < ground < dim['min_y'] + dim['height'] - 1
if requested == 10:
    assert ground > misc['snowLine']['height'], "Peak sample did not reach the snow line"
