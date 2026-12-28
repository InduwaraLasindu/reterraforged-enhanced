"""Render the 8 actual server survey grids, preserving every site including outliers."""
import csv
import hashlib
import json
import math
import sys
import zipfile
from pathlib import Path
from statistics import median


def derivatives(h,x,z,d):
    c = h[x,z]
    e,w,n,s = h[x+d,z],h[x-d,z],h[x,z-d],h[x,z+d]
    gx,gz = (e-w)/(2*d),(s-n)/(2*d)
    return math.atan(math.hypot(gx,gz)), (e+w+s+n-4*c)/(d*d)


def describe(rows):
    grid = {(int(r["x"]),int(r["z"])):r for r in rows}
    xs = sorted({x for x,z in grid})
    zs = sorted({z for x,z in grid})
    if len(rows)!=len(grid) or len(grid)!=48*48 or xs!=list(range(xs[0],xs[0]+48)) or zs!=list(range(zs[0],zs[0]+48)):
        raise ValueError("Expected exactly one 48 by 48 neighbourhood")
    heights = {p:int(r["groundY"]) for p,r in grid.items()}
    wet = sum(int(r["waterDepth"])>0 for r in rows)
    potential = [float(r["canopyPotential"]) for r in rows]
    for r in rows:
        for key in ("flow","cut","deposit","hardness","lee","plantMoisture","temperature","moisture","canopyPotential"):
            if not math.isfinite(float(r[key])):
                raise ValueError("Invalid "+key)
    metrics = dict(bounds=[xs[0],zs[0],xs[-1],zs[-1]],low=min(heights.values()),
                   high=max(heights.values()),waterFraction=wet/len(rows),meanCanopyPotential=sum(potential)/len(rows))
    for d in (1,4):
        values = []
        for x in xs[d:-d]:
            for z in zs[d:-d]:
                angle,curvature = derivatives(heights,x,z,d)
                values.append((angle,x,z,curvature))
                grid[x,z]["slope"+str(d)] = angle
                grid[x,z]["laplacian"+str(d)] = curvature
        values.sort()
        angle,x,z,_ = values[-1]
        metrics[str(d)] = dict(medianRadians=median(v[0] for v in values),p95Radians=values[int(0.95*len(values))][0],
            worstRadians=angle,worstXZ=[x,z],deepestHollowXZ=list(max(values,key=lambda v:v[3])[1:3]))
    return metrics,grid


def render(folder):
    source = folder/"rtf-mosaic.csv"
    with source.open() as stream:
        rows = list(csv.DictReader(stream))
    configs = {(int(r["seed"]),int(r["revision"]),int(r["scale"])) for r in rows}
    if len(configs)!=1 or len(rows)!=18432:
        raise ValueError("Mixed or incomplete survey")
    seed,revision,scale = configs.pop()
    with zipfile.ZipFile(folder/"reterraforged-preset.zip") as archive:
        name, = [n for n in archive.namelist() if n.endswith("preset.json")]
        data = archive.read(name)
        settings = json.loads(data)["miscellaneous"]
        if settings["headwaters"]["revision"]!=revision or settings["epicScale"]!=scale:
            raise ValueError("Preset revision mismatch")
    report = dict(seed=seed,revision=revision,scale=scale,presetSHA256=hashlib.sha256(data).hexdigest(),sites=[])
    layers = ("groundY","waterDepth","flow","cut","deposit","hardness","plantMoisture","canopyPotential","slope1","laplacian4")
    grids = []
    for site in range(8):
        info,grid = describe([r for r in rows if int(r["site"])==site])
        report["sites"].append(info)
        grids.append(grid)
    ranked = sorted(range(8),key=lambda i:report["sites"][i]["4"]["p95Radians"])
    report["gentlest"],report["typical"],report["steepest"] = ranked[0],ranked[4],ranked[-1]
    (folder/"mosaic-summary.json").write_text(json.dumps(report,indent=2,allow_nan=False)+"\n")
    with (folder/"mosaic-fields.csv").open("w",newline="") as out:
        writer = csv.DictWriter(out,fieldnames=list(rows[0])[:20]+["slope1","laplacian1","slope4","laplacian4"])
        writer.writeheader()
        writer.writerows(rows)
    # Each row shares a single numeric range across all eight sites. Gray = outside stencil.
    import struct,zlib
    def chunk(tag,payload):
        return struct.pack(">I",len(payload))+tag+payload+struct.pack(">I",zlib.crc32(tag+payload))
    panels = []
    for layer in layers:
        values = [float(r[layer]) for r in rows if layer in r]
        lo,hi = min(values),max(values)
        buf = bytearray()
        for v in range(48):
            buf.append(0)
            for i,grid in enumerate(grids):
                x,z,_,_ = report["sites"][i]["bounds"]
                for u in range(48):
                    value = grid[x+u,z+v].get(layer)
                    if value is None:
                        buf.extend((104,104,104))
                    else:
                        t = (float(value)-lo)/(hi-lo) if hi>lo else 0
                        buf.extend((int(18+230*t*t),int(37+192*t),int(80+105*math.sin(t*math.pi))))
        png = b"\x89PNG\r\n\x1a\n"+chunk(b"IHDR",struct.pack(">IIBBBBB",384,48,8,2,0,0,0))
        (folder/(layer+".png")).write_bytes(png+chunk(b"IDAT",zlib.compress(buf))+chunk(b"IEND",b""))
        panels.append(f'<p>{layer} · {lo:.4g} to {hi:.4g}</p><img width="1152" src="{layer}.png" alt="{layer}">')
    (folder/"mosaic.html").write_text('<!doctype html><meta charset="utf-8"><title>Mosaic</title>'
        '<style>body{background:#101c28;color:#eee;font:16px system-ui;margin:3%}img{max-width:100%;image-rendering:pixelated}</style>'
        f'<h1>Seed {seed} · Scale {scale}</h1><p>Sites 0–7 from left to right. Dark blue is low, yellow is high. Gray marks unsampled margins. North is up.</p>'
        +''.join(panels))


    return report


def rank(reports):
    if len({r["presetSHA256"] for r in reports}) != 1:
        raise ValueError("Compare only matching preset exports")
    if len({r["seed"] for r in reports}) != len(reports):
        raise ValueError("Duplicate seed")
    results = []
    for report in reports:
        for site,info in enumerate(report["sites"]):
            results.append(dict(seed=report["seed"],site=site,relief=info["high"]-info["low"],
                waterFraction=info["waterFraction"],canopyPotential=info["meanCanopyPotential"],
                p95Slope=info["4"]["p95Radians"],worstXZ=info["4"]["worstXZ"]))
    results.sort(key=lambda r:(r["p95Slope"],r["seed"],r["site"]))
    return dict(typical=results[len(results)//2],steepest=results[-1],gentlest=results[0],
                mostWater=max(results,key=lambda r:r["waterFraction"]),
                highestCanopyPotential=max(results,key=lambda r:r["canopyPotential"]),allSites=results)


if __name__ == "__main__":
    if len(sys.argv)<2:
        raise SystemExit("Supply one or more server survey folders")
    reports = [render(Path(folder)) for folder in sys.argv[1:]]
    if len(reports)>1:
        ranking = rank(reports)
        print(json.dumps(ranking,indent=2,allow_nan=False))
