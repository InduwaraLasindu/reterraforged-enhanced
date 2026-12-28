"""Analytical fixtures only. These are not generated world evidence."""
import csv
import math
import runpy
import tempfile
import zipfile
from pathlib import Path

api = runpy.run_path(str(Path(__file__).with_name("mosaic-atlas.py")))
for d in (1,4):
    for f,angle,lap in [(lambda x,z: 2,0,0),(lambda x,z: 3*x+4*z,math.atan(5),0),(lambda x,z:x*x+z*z,0,4)]:
        field = {(x,z):f(x,z) for x in (-d,0,d) for z in (-d,0,d)}
        assert api["derivatives"](field,0,0,d)==(angle,lap)
with tempfile.TemporaryDirectory() as tmp:
    folder = Path(tmp)
    with zipfile.ZipFile(folder/"reterraforged-preset.zip","w") as archive:
        archive.writestr("preset.json",'{"miscellaneous":{"epicScale":3,"headwaters":{"revision":4}}}')
    with (folder/"rtf-mosaic.csv").open("w") as out:
        w = csv.writer(out)
        w.writerow("seed revision scale site x z groundY waterDepth material biome terrain temperature moisture flow cut deposit hardness lee plantMoisture canopyPotential".split())
        for i in range(8):
            for x in range(-24,24):
                for z in range(-24,24):
                    w.writerow([17,4,3,i,x,z,i*x,0,"stone","plains",0]+[0.5]*9)
    report = api["render"](folder)
    ranking = api["rank"]([report,dict(report,seed=-2)])
    assert len(ranking["allSites"])==16 and ranking["steepest"]["site"]==7
    with zipfile.ZipFile(folder/"reterraforged-preset.zip","w") as archive:
        archive.writestr("preset.json",'{"miscellaneous":{"epicScale":4,"headwaters":{"revision":4}}}')
    try:
        api["render"](folder)
    except ValueError as error:
        assert "mismatch" in str(error)
    else:
        raise AssertionError("scale mismatch accepted")
    assert len(list(folder.glob("*.png")))==10
    assert '"steepest": 7' in (folder/"mosaic-summary.json").read_text()
    print("PASS flat, plane, bowl, 8-site atlas, 10 layers and ranking")
