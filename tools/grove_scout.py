"""Rank sampled locations from RTF heights reports and export an HTML elevation atlas.
Usage: python3 tools/grove_scout.py output_dir run/heights-*.txt
Multiple seeds are supported. Each map is analytical except the generated summit.
"""
import collections
import hashlib
import html
import json
from pathlib import Path
import sys


def survey(report):
    points = {}
    summit = None
    seed = None
    for line in report.splitlines():
        fields = line.split()
        if fields[:2] == ["#", "seed"]:
            seed = int(fields[2])
        if fields[:1] == ["base"]:
            x,z,y = map(int,fields[1:4])
            points[x,z] = (y,fields[4])
        if fields[:1] == ["summit"]:
            summit = list(map(int,fields[1:4]))
    grid = range(-2048,2049,128)
    if seed is None or set(points) != {(x,z) for x in grid for z in grid}:
        raise ValueError("Expected one complete RTF seed and 33 by 33 base grid")
    ranks = collections.defaultdict(list)
    tiles = []
    counts = collections.Counter()
    heights = [h for h,b in points.values()]
    low,high = min(heights),max(heights)
    for (x,z),(y,biome) in sorted(points.items()):
        counts[biome] += 1
        neighbours = [points[x+i,z+j] for i in (-128,0,128) for j in (-128,0,128) if (x+i,z+j) in points]
        if len(neighbours)==9:
            near = [h for h,b in neighbours]
            relief = max(near)-min(near)
            diversity = len(set(b for h,b in neighbours))
            ranks["Transitions"].append((diversity,relief,x,z))
            ranks["Steepest surroundings"].append((relief,diversity,x,z))
            if y>64:
                ranks["Quiet land"].append((-relief,-diversity,x,z))
            if any(s in biome for s in ("forest","taiga","grove","jungle")):
                ranks["Woodland"].append((sum(b==biome for h,b in neighbours),-relief,x,z))
            if "river" in biome or "beach" in biome:
                ranks["Water edge"].append((relief,diversity,x,z))
        t = (y-low)/max(1,high-low)
        color = ("#215476" if y<63 else "#d9bc86" if y<=66 else
                 "#407853" if t<0.38 else "#88a267" if t<0.60 else "#997b59" if t<0.82 else "#e7edea")
        tiles.append(f'<rect x="{(x+2048)//128}" y="{(z+2048)//128}" width="1" height="1" fill="{color}"><title>{html.escape(biome)} | X {x} Z {z} | first free Y {y}</title></rect>')
    stops = []
    for category,pool in ranks.items():
        # Select separated sites. Nearby extremes often describe a single slope.
        chosen=[]
        for score,_,x,z in sorted(pool,reverse=True):
            if any((x-u)**2+(z-v)**2<512**2 for u,v in chosen):
                continue
            chosen.append((x,z))
            h,b=points[x,z]
            stops.append(dict(group=category,x=x,z=z,first_free_y=h,biome=b,score=score))
            if len(chosen)==3: break
    return dict(seed=seed,min_y=low,max_y=high,biomes=dict(counts),summit_xzy=summit,
                sha256=hashlib.sha256(report.encode()).hexdigest(),candidates=stops),''.join(tiles)


def main(out, *files):
    if not files: raise ValueError("Supply at least one measured heights file")
    out=Path(out)
    out.mkdir(exist_ok=True,parents=True)
    results=[]
    page=['''<!doctype html><meta charset="utf-8"><title>Living Groves | Seed survey</title>
<style>body{font:16px/1.5 system-ui;margin:4vw auto;max-width:1060px;color:#1f362b;background:#f6f4ed}section{display:flex;gap:3vw;flex-wrap:wrap}svg{width:min(480px,95vw)}td,th{padding:4px;text-align:left;border-bottom:1px solid #c3cfc6}rect:hover{fill:#ed7249}small{overflow-wrap:anywhere}</style>
<h1>Living Groves · Field survey</h1>
<p>Predicted first free Y above the ocean floor at 128-block intervals. North is up. Both axes span −2048 to 2048. Hover for biome and coordinates. These are sampling locations, not safe teleport heights.</p>
<p>Blue below Y 63 · sand Y 63–66 · green through brown to white in order of relative elevation above that band.</p>''']
    for file in files:
        result,tiles=survey(Path(file).read_text())
        results.append(result)
        page.append(f'<h2>Seed {result["seed"]} · {html.escape(Path(file).name)}</h2><p>Y {result["min_y"]}–{result["max_y"]} · {len(result["biomes"])} sampled biomes · generated summit X, Z, Y {result["summit_xzy"]}</p>')
        page.append(f'<section><svg viewBox="0 0 33 33" shape-rendering="crispEdges">{tiles}</svg><table><tr><th>Look for</th><th>X</th><th>Z</th><th>Biome</th></tr>')
        for item in result["candidates"]:
            page.append('<tr>'+''.join(f'<td>{html.escape(str(item[k]))}</td>' for k in ('group','x','z','biome'))+'</tr>')
        page.append(f'</table></section><small>Normalized source SHA-256 {result["sha256"]}</small>')
    (out/'index.html').write_text('\n'.join(page),encoding='utf-8')
    (out/'sites.json').write_text(json.dumps(results,indent=2)+'\n')


if __name__ == '__main__':
    main(*sys.argv[1:])
