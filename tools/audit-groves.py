"""Validate the existing RTFT v1 files. No writes to assets or automatic repairs."""
import csv
import gzip
import hashlib
import io
import sys
from collections import deque
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / "common/src/main/resources/reterraforged/enhanced_trees"
TARGET = (3, 6, 10, 15, 21, 31)
LIMIT = (4, 8, 13, 18, 26, 41)
RADIUS = (3, 5, 6, 8, 13, 15)
AXES = (1, 4096, 64)
FACES = (-1, 1, -64, 64, -4096, 4096)
ADJACENT = tuple(x+64*z+4096*y for x in (-1,0,1) for y in (-1,0,1)
                 for z in (-1,0,1) if x or y or z)


def require(condition, message):
    if not condition:
        raise ValueError(message)


def inspect(raw, label):
    wood, leaves, occupied = {}, {}, set()
    xmin = xmax = zmin = zmax = height = 0
    for i in range(0, len(raw), 3):
        code, a, b = raw[i:i+3]
        v = a*256+b
        x, y, z = (v & 31)-15, v >> 10, ((v >> 5) & 31)-15
        key = x+z*64+y*4096
        require(code < 26 and x <= 15 and z <= 15 and y <= 40, label+" invalid state or coordinate")
        require(key not in occupied, label+" duplicate voxel")
        occupied.add(key)
        xmin, xmax = min(xmin,x), max(xmax,x)
        zmin, zmax = min(zmin,z), max(zmax,z)
        height = max(height,y)
        if code < 3 or 9 <= code < 15:
            wood[key] = code
        elif 3 <= code <= 8 or 20 <= code <= 25:
            leaves[key] = code-2 if code <= 8 else code-19
    require(wood.get(0,26) < 3 and leaves, label+" missing anchor or leaves")
    roots = {p for p in wood if abs(p)<2048}
    connected = roots.copy()
    stack = list(roots)
    while stack:
        p = stack.pop()
        for d in ADJACENT:
            if p+d in wood and p+d not in connected:
                connected.add(p+d)
                stack.append(p+d)
    exposed = sum(1 for p,c in wood.items() if not 9 <= c < 12
                  and (p-AXES[c%3] not in wood or p+AXES[c%3] not in wood))
    distance = dict.fromkeys(wood,0)
    queue = deque(wood)
    while queue:
        p = queue.popleft()
        if distance[p] == 6:
            continue
        for d in FACES:
            if p+d in leaves and p+d not in distance:
                distance[p+d] = distance[p]+1
                queue.append(p+d)
    unsupported = sum(k not in distance for k in leaves)
    mismatch = sum(k in distance and distance[k] != v for k,v in leaves.items())
    radius = max(-xmin,xmax,-zmin,zmax)
    bands = [int(abs(height-h) <= (2 if h <= 10 else 3 if h <= 18 else 5)
                 and height+1 <= limit and radius <= r)
             for h,limit,r in zip(TARGET,LIMIT,RADIUS)]
    rescued = int(not any(bands))
    if rescued:
        first = next(i for i,(limit,r) in enumerate(zip(LIMIT,RADIUS)) if height+1 <= limit and radius <= r)
        bands[first] = 1
    return [len(occupied),xmin,xmax,zmin,zmax,height,len(roots),exposed,
            len(wood)-len(connected),unsupported,mismatch,rescued,*bands]


def audit():
    output = io.StringIO()
    writer = csv.writer(output,lineterminator="\n")
    writer.writerow("pack,index,sha256,voxels,minX,maxX,minZ,maxZ,maxY,roots,exposed,disconnected,unsupported,distanceChanges,reassigned,bush,young,small,medium,mature,giant".split(","))
    hashes, counts = [], {}
    for file in sorted(PACK.glob("*.bin.gz")):
        hashes.append(hashlib.sha256(file.read_bytes()).hexdigest()+"  "+file.name)
        stream = io.BytesIO(gzip.decompress(file.read_bytes()))
        require(stream.read(5) == b"RTFT\x01",file.name)
        count = int.from_bytes(stream.read(2),"big")
        require(1 <= count <= 200,file.name)
        bands = [0]*6
        for index in range(count):
            label = f"{file.name}/{index}"
            n = int.from_bytes(stream.read(2),"big")
            raw = stream.read(n*3)
            require(2 <= n <= 16000 and len(raw)==n*3,label)
            row = inspect(raw,label)
            writer.writerow([file.name,index,hashlib.sha256(raw).hexdigest(),*row])
            bands = [a+b for a,b in zip(bands,row[-6:])]
        require(not stream.read(1),file.name+" trailing data")
        counts[file.name] = bands
    profiles = ["log,leaf,pack,bush,young,small,medium,mature,giant"]
    pairs = set()
    for line in (PACK/"palettes.tsv").read_text().splitlines():
        log,leaf,family,_,_,_ = line.split("\t")
        require((log,leaf) not in pairs,log+" duplicate palette")
        pairs.add((log,leaf))
        name = "round.bin.gz" if log in ("biomesoplenty:maple_log","natures_spirit:maple_log") else family+"-natural.bin.gz"
        profiles.append(",".join([log,leaf,name,*map(str,counts[name])]))
    require(pairs and counts,"missing catalogue")
    return {"templates.csv":output.getvalue(),"palettes.csv":"\n".join(profiles)+"\n",
            "SHA256SUMS":"\n".join(hashes)+"\n"}


if __name__ == "__main__":
    folder = ROOT/"docs/changes/mosaic"
    for filename,text in audit().items():
        path = folder/filename
        if sys.argv[1:] == ["--record"]:
            path.write_text(text)
        else:
            require(path.read_text()==text,filename+" differs from reviewed evidence")
        print(filename,len(text.splitlines()),"lines")
