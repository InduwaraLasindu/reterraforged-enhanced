package raccoonman.reterraforged.world.worldgen.feature.template;

import java.nio.file.*;
import java.util.*;
import java.nio.ShortBuffer;

/** Exact occupancy comparison. Disregard materials, insertion order and all eight planar symmetries. */
public final class CheckCrown {
    private static final int[] ADJ = {1,-1,32,-32,1024,-1024};
    private static boolean wood(int c) { return c>=9 && c<=11; }
    private static ShortBuffer canonical(int[] voxels) {
        short[] best = null;
        for(int transform=0;transform<8;transform++) {
            short[] key=new short[voxels.length];
            for(int i=0;i<voxels.length;i++) {
                int p=voxels[i], x=(p&31)-15, z=((p>>5)&31)-15;
                if((transform&1)!=0)x=-x;
                if((transform&2)!=0)z=-z;
                key[i]=(short)((p&64512)+495+((transform&4)==0?x+32*z:z+32*x));
            }
            Arrays.sort(key);
            if(best==null || Arrays.compare(key,best)<0)best=key;
        }
        return ShortBuffer.wrap(best);
    }
    private static void validate(int[] a, String log) {
        int[] roles=new int[43*1024], queue=new int[a.length];
        int tail=0, leaves=0;
        for(int v:a){
            int c=v>>>16,p=v&65535;
            if((p>>10)>40 || Math.abs((p&31)-15)>14 || Math.abs((p>>5&31)-15)>14 ||
                    roles[p]!=0 || !(c>=3 && c<=11 || c>=15 && c<=18 || c>=26 && c<=33))throw new AssertionError("bounds");
            roles[p]=c;
            if((p>>10)==0 && wood(c))queue[tail++]=p;
            if(c>=3 && c<=8)leaves++;
            if(log.endsWith(":bamboo_log") && wood(c) && c!=10)throw new AssertionError("branched cane");
        }
        if(!wood(roles[495]) || leaves==0)throw new AssertionError("root or foliage");
        for(int v:a) {
            int c=v>>>16,p=v&65535;
            if(c<3||c>8)continue;
            boolean ok=false;
            for(int d:ADJ)if(c==3?wood(roles[p+d]):roles[p+d]==c-1)ok=true;
            if(!ok)throw new AssertionError("leaf distance");
        }
        for(int i=0;i<tail;i++)roles[queue[i]]=0;
        for(int i=0;i<tail;i++)for(int d:ADJ) {
            int next=queue[i]+d;
            if(next>=0 && roles[next]!=0) {
                int role=roles[next];
                if(wood(role) && !wood(roleAt(a,queue[i])))continue;
                queue[tail++]=next;
                roles[next]=0;
            }
        }
        if(tail!=a.length)throw new AssertionError("unrooted "+(a.length-tail));
    }
    private static int roleAt(int[] a,int p) {
        for(int v:a)if((v&65535)==p)return v>>>16;
        throw new AssertionError();
    }
    public static void main(String[] args) throws Exception {
        var pairs=Files.readAllLines(Path.of(args.length==0?
            "common/src/main/resources/reterraforged/enhanced_trees/palettes.tsv":args[0]));
        Map<String,String> logs=new TreeMap<>();
        for(String pair:pairs) {
            String[] fields=pair.split("\t");
            String previous=logs.put(fields[0],fields[2]);
            if(previous!=null&&!previous.equals(fields[2]))throw new AssertionError(pair);
        }
        System.out.println("log,style,slots,distinct,maxBlocks,bush,young,small,medium,mature,giant");
        for(var entry:logs.entrySet()) {
            String log=entry.getKey();
            var style=SculptedCrown.style(log,entry.getValue().toUpperCase(Locale.ROOT));
            Set<ShortBuffer> all=new HashSet<>();
            int largest=0;
            String counts="";
            for(int b=0;b<6;b++){
                Set<ShortBuffer> band=new HashSet<>();
                for(int v=0;v<SculptedCrown.VARIANTS;v++){
                    int[] a=SculptedCrown.grow(style,b,v,log);
                    if(!Arrays.equals(a,SculptedCrown.grow(style,b,v,log))) throw new AssertionError("unstable");
                    try {validate(a,log);}catch(AssertionError error){throw new AssertionError(log+" "+b+" "+v,error);}
                    band.add(canonical(a));
                    largest=Math.max(largest,a.length);
                }
                all.addAll(band);
                counts+=","+band.size();
            }
            System.out.println(log+","+style+","+(6*SculptedCrown.VARIANTS)+","+all.size()+","+largest+counts);
            if(all.size()<=200)throw new AssertionError(log);
        }
    }
}
