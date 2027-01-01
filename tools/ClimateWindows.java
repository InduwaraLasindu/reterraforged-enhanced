import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import java.io.PrintWriter;
import java.util.*;
import java.util.concurrent.*;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;

/** Small pre-filter column windows. Run once per revision with the same seed sequence. */
public class ClimateWindows {
    record Column(float height,float land,float heat,float wet,float river,float edge) {}
    static Column sample(Heightmap map,int x,int z) {
        Cell c=new Cell();
        map.applyColumn(c,x,z,true);
        return new Column(c.height,c.continentEdge,c.regionTemperature,c.regionMoisture,c.riverMask,c.biomeRegionEdge);
    }
    static final int[][] CENTERS={{-7048,12548},{-7684,12340},{-1328,-17952},{0,0},
        {-192,192},{128,-128},{224,224},{-7693,12292}};
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var random=new SplittableRandom(20261013);
        try(var workers=Executors.newFixedThreadPool(3);
            var out=new PrintWriter(args[0])) {
            out.println("seed,scale,x,z,height,y,land,heat,wet,river,edge,ns");
            for(int i=0;i<32;i++) {
                int seed=i==0?20261013:i==1?174381:random.nextInt();
                if(args.length==3 && i%Integer.parseInt(args[2])!=Integer.parseInt(args[1])) {
                    // Advance the same stream so split and sequential runs visit identical sites.
                    if(i!=0)for(int draw=0;draw<48;draw++)random.nextInt(-60,61);
                    continue;
                }
                for(int scale:new int[]{1,5,10}) {
                    var p=WildlandsPreset.trails();
                    WildlandsPreset.applyScale(p,scale);
                    var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(p,c))
                        .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
                    var ctx=GeneratorContext.makeCached(p,provider.lookupOrThrow(RTFRegistries.NOISE),seed,3,4,false);
                    var map=ctx.generator.getHeightmap();
                    var checks=new ArrayList<Callable<Boolean>>();
                    for(int[] center:CENTERS) {
                        int ox=center[0]+(i==0?0:random.nextInt(-60,61)*2688);
                        int oz=center[1]+(i==0?0:random.nextInt(-60,61)*2688);
                        for(int a=-4;a<4;a++)for(int b=-4;b<4;b++) {
                            int x=ox+a,z=oz+b;
                            long start=System.nanoTime();
                            Column v=sample(map,x,z);
                            long ns=System.nanoTime()-start;
                            int y=ctx.levels.scale(v.height);
                            var bounds=p.world().properties;
                            if(y < -bounds.worldDepth || y >= bounds.worldHeight)
                                throw new AssertionError("Outside world at "+seed+" "+scale+" "+x+" "+z+" y="+y);
                            if(!Float.isFinite(v.height) || !(v.wet>=0 && v.wet<=1 && v.heat>=0 && v.heat<=1))
                                throw new AssertionError(seed+" "+scale+" "+x+" "+z+" "+v);
                            out.println(seed+","+scale+","+x+","+z+","+v.height+","+y+","+v.land+","+v.heat+","+v.wet+","+v.river+","+v.edge+","+ns);
                            checks.add(()->{
                                Column replay=sample(map,x,z);
                                if(!v.equals(replay))throw new AssertionError(seed+" "+scale+" "+x+" "+z+" "+v+" "+replay);
                                return true;
                            });
                        }
                    }
                    out.flush();
                    Collections.reverse(checks);
                    for(var f:workers.invokeAll(checks)) f.get();
                }
            }
        }
    }
}
