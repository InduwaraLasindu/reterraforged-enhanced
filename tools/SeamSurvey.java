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
        String mode=args.length==0?"original":args[0];
        int seed=switch(mode) {
            case "residual" -> 1729903059;
            case "ocean" -> 387367203;
            case "corner","original" -> 20261013;
            default -> throw new IllegalArgumentException(mode);
        };
        var ctx=GeneratorContext.makeCached(p,provider.lookupOrThrow(RTFRegistries.NOISE),seed,3,4,false);
        var map=ctx.generator.getHeightmap();
        if(mode.equals("residual")) {
            int x=-23815,z=165559;
            var here=ClimateWindows.sample(map,x,z);
            double worst=0;
            for(int axis=0;axis<2;axis++) {
                var prev=ClimateWindows.sample(map,x-axis,z-1+axis);
                double step=Math.abs(here.wet()-prev.wet());
                System.out.println("axis="+axis+" delta="+step+" from "+prev+" to "+here);
                worst=Math.max(step,worst);
            }
            if(worst>.006314)throw new AssertionError("Residual increased "+worst);
            return;
        }
        if(mode.equals("corner")) {
            var tiles=new raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile[4];
            for(int k=0;k<4;k++)tiles[k]=ctx.generator.generate(-2+k%2,-2+k/2).join();
            double height=0;
            for(int x=-132;x<-124;x++)for(int z=-132;z<-124;z++) {
                var owner=tiles[(x>=-128?1:0)+(z>=-128?2:0)];
                var c=owner.lookup(x,z);
                if(owner.getChunkReader(x>>4,z>>4).getCell(x,z)!=c)throw new AssertionError("chunk lookup");
                for(var t:tiles) {
                    int pad=t.getBlockSize().border();
                    var v=t.getCellRaw(x-t.getBlockX()+pad,z-t.getBlockZ()+pad);
                    if(v.regionTemperature!=c.regionTemperature || v.regionMoisture!=c.regionMoisture
                        || v.riverMask!=c.riverMask || v.biomeRegionEdge!=c.biomeRegionEdge)
                        throw new AssertionError("tile overlap "+x+" "+z+" "+c.regionMoisture+" "+v.regionMoisture);
                    height=Math.max(height,Math.abs(c.height-v.height));
                }
            }
            System.out.println("corner max normalized height delta="+height);
            if(height!=0)throw new AssertionError("height mismatch");
            return;
        }
        if(mode.equals("ocean")) {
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
