import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailNetwork;
import java.io.*;

/** Samples the pre-decoration height field. Does not claim a client or server run. */
public class TrailSurvey {
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var p=WildlandsPreset.trails();
        var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(p,c))
                .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        int seed=Integer.parseInt(args[0]),startX=Integer.parseInt(args[1]),startZ=Integer.parseInt(args[2]);
        var ctx=GeneratorContext.makeCached(p,provider.lookupOrThrow(RTFRegistries.NOISE),seed,3,4,false);
        var map=ctx.generator.getHeightmap();
        int n=6,side=TrailNetwork.SIDE;
        if(args.length>4) {
            var probe=new Cell();
            double best=-1;
            for(int i=-12;i<=12;i+=3)for(int j=-12;j<=12;j+=3){
                int land=0,high=0,shore=0;
                for(int u=0;u<n;u++)for(int v=0;v<n;v++){
                    map.applyGroundColumn(probe.reset(),(i+u)*side+96,(j+v)*side+96);
                    int h=ctx.levels.scale(probe.height)-ctx.levels.waterY;
                    if(h>4 && h<94)land++;
                    if(h>64)high++;
                    if(h<=2)shore++;
                }
                double score=land+Math.min(6,high)*1.3+Math.min(4,shore)*.9;
                if(score>best){best=score;startX=i;startZ=j;}
            }
        }
        System.out.println("origin "+startX*side+" "+startZ*side);
        var plans=new TrailNetwork.Plan[n][n];
        long start=System.nanoTime();
        int[] histogram=new int[5];
        int both=0,one=0;
        for(int j=0;j<n;j++)for(int i=0;i<n;i++) {
            var plan=map.landforms().route(map,(startX+i)*side,(startZ+j)*side);
            plans[i][j]=plan;
            histogram[plan.links()]++;
            for(int k=0;k<2;k++){
                if(k==0?i==0:j==0)continue;
                var other=k==0?plans[i-1][j]:plans[i][j-1];
                int pass=plan.pass(k==0?3:0);
                if(pass!=other.pass(k==0?1:2))throw new AssertionError("mismatched border "+i+","+j+" axis "+k+" "+pass+" vs "+other.pass(k==0?1:2));
                if(pass<0)continue;
                int x=plan.x+(k==0?0:pass),z=plan.z+(k==0?pass:0);
                boolean a=plan.path(x,z),b=other.path(x-1+k,z-k);
                if(a&&b)both++;
                if(a!=b)one++;
            }
        }
        if(one!=0)throw new AssertionError("one-sided connections: "+one);
        System.out.printf("regions by links %s, joined=%d one-sided=%d seconds=%.3f%n",
            java.util.Arrays.toString(histogram),both,one,(System.nanoTime()-start)*1e-9);
        var cell=new Cell();
        try(var out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(args[3])))){
            out.writeInt(ctx.levels.waterY);
            for(int z=0;z<n*side;z+=2)for(int x=0;x<n*side;x+=2){
                int px=startX*side+x,pz=startZ*side+z;
                map.applyGroundColumn(cell.reset(),px,pz);
                var plan=plans[x/side][z/side];
                boolean path=plan.path(px,pz)||plan.path(px+1,pz)||plan.path(px,pz+1)||plan.path(px+1,pz+1);
                out.writeShort(ctx.levels.scale(cell.height));
                out.writeByte(path?1:cell.terrain.isVolcano()?2:cell.terrain.isLake()?3:0);
            }
        }
    }
}
