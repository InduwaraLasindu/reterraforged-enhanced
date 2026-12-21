"""Audit the bundled RTFT v1 catalogue. Heights include the first layer.
Report size bands, height/radius/root ranges, disconnected trees (26-neighbour),
raw upward log faces before bark substitution, and compressed SHA-256. Run without -O.
"""
import gzip, hashlib, pathlib, csv, sys, collections
root=pathlib.Path('common/src/main/resources/reterraforged/enhanced_trees')
rows=list(csv.reader((root/'palettes.tsv').read_text().splitlines(),delimiter='\t'))
print('Palette pairs',len(rows),'unique log IDs',len(set(r[0] for r in rows)))
for f in sorted(root.glob('*.bin.gz')):
    raw=f.read_bytes()
    a=memoryview(gzip.decompress(raw))
    assert a[:5]==b'RTFT\1'
    count=int.from_bytes(a[5:7],'big')
    offset=7
    sizes=[]; counts=[0]*6
    loose=exposed=0
    for i in range(count):
        n=int.from_bytes(a[offset:offset+2],'big')
        offset+=2
        tree={}
        for q in range(offset,offset+3*n,3):
            voxel=int.from_bytes(a[q:q+3],'big')
            x,y,z,k=(voxel&31)-15,(voxel>>10)&63,((voxel>>5)&31)-15,voxel>>16
            assert abs(x)<=15 and abs(z)<=15 and y<=40 and k<26 and (x,y,z) not in tree
            tree[x,y,z]=k
        offset+=3*n
        wood={p for p,k in tree.items() if k<3 or 9<=k<=14}
        assert tree[0,0,0]<3 and any(3<=k<9 or k>=20 for k in tree.values())
        roots={p for p in wood if p[1]==0}
        todo=list(roots);seen=set(roots)
        while todo:
            x,y,z=todo.pop()
            for dx in range(-1,2):
                for dy in range(-1,2):
                    for dz in range(-1,2):
                        t=x+dx,y+dy,z+dz
                        if t in wood and t not in seen:seen.add(t);todo.append(t)
        loose+=int(wood!=seen)
        exposed+=sum(k in (1,13) and (x,y+1,z) not in tree for (x,y,z),k in tree.items())
        height=1+max(y for x,y,z in tree)
        radius=max(max(abs(x),abs(z)) for x,y,z in tree)
        sizes.append((height,radius,len(roots)))
        counts[sum(height>t for t in (4,8,13,18,26))]+=1
    assert len(a)==offset and 0<count<=200
    print(f.name,count,'/'.join(map(str,counts)),*[f'{min(x)}-{max(x)}' for x in zip(*sizes)],loose,exposed,hashlib.sha256(raw).hexdigest())
