import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;
import raccoonman.reterraforged.world.worldgen.cell.Cell;

/** Samples the pre-decoration height field. Does not claim a client or server run. */
public class SeamSurvey {
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var p=WildlandsPreset.trails();
        if(args.length>0) WildlandsPreset.applyScale(p,1);
        var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(p,c))
                .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        int seed=args.length>0?387367203:20261013;
        var ctx=GeneratorContext.makeCached(p,provider.lookupOrThrow(RTFRegistries.NOISE),seed,3,4,false);
        var map=ctx.generator.getHeightmap();
        if(args.length>0) {
            for(int x=-96772;x<=-96765;x++) {
                var left=new Cell(); var right=new Cell();
                map.applyColumn(left,x,-32260,true);
                map.applyColumn(right,x,-32259,true);
                double delta=Math.abs(left.regionMoisture-right.regionMoisture);
                System.out.println(x+" deep-ocean delta "+delta);
                if(delta>.002) throw new AssertionError("Ocean moisture "+delta);
            }
            return;
        }
        Cell cell=new Cell();
        int crossings=0;
        double jump=0;
        for(int[] site:new int[][]{{-7048,12548},{-1328,-17952},{-7684,12340}}) {
            float heat=0, wet=0, land=0;
            for(int x=site[0]-20; x<=site[0]+20; x++) {
                map.applyColumn(cell.reset(),x,site[1],true);
                if(x==site[0] || (x>site[0]-20 && (heat>=.68F)!=(cell.regionTemperature>=.68F))) {
                    System.out.printf("x=%d z=%d height=%f heat=%f wet=%f step=%f landStep=%f%n",
                        x,site[1],cell.height,cell.regionTemperature,cell.regionMoisture,
                        cell.regionMoisture-wet,cell.continentEdge-land);
                    if(site[1]==-17952 && (heat>=.68F)!=(cell.regionTemperature>=.68F)) crossings++;
                }
                if(x==-7684 && site[1]==12340) jump=Math.abs(cell.regionMoisture-wet);
                heat=cell.regionTemperature;
                wet=cell.regionMoisture;
                land=cell.continentEdge;
            }
        }
        if(jump>.01) throw new AssertionError("One-block moisture discontinuity "+jump);
        if(crossings==0) throw new AssertionError("Lost climate edge");
    }
}
