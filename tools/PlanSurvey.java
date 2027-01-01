import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.wildlands.DrainagePlan;

/** Headless integration fixture. Run from a temporary working directory. */
public class PlanSurvey {
    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        int seed=20261013,x=-7048,z=12548;
        double last=Double.NaN;
        for(int scale:new int[]{3,5}) {
            var p=WildlandsPreset.trails();
            WildlandsPreset.applyScale(p,scale);
            var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(p,c))
                    .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
            var noise=provider.lookupOrThrow(RTFRegistries.NOISE);
            var ctx=GeneratorContext.makeUncached(p,noise,seed,2,0,2);
            long start=System.nanoTime();
            int[] progress={0};
            DrainagePlan.attach(ctx,true,x,z,n->progress[0]=n);
            if(progress[0]!=64)throw new AssertionError("Plan not prepared");
            System.out.printf("scale %d plan %.3fs%n",scale,(System.nanoTime()-start)*1e-9);
            var a=ctx.generator.getHeightmap();
            var tile=ctx.generator.generatePreview(x,z,2,()->false,n->progress[0]=n).join();
            if(progress[0]!=100)throw new AssertionError("Incomplete preview");
            var b=GeneratorContext.makeCached(p,noise,seed,3,4,false).generator.getHeightmap();
            var c=GeneratorContext.makeUncached(p,noise,seed,2,0,2).generator.getHeightmap();
            var live=new Cell();
            var raw=new Cell();
            int width=tile.getBlockSize().size();
            double sum=0;
            for(int i=0;i<width;i++)for(int j=0;j<width;j++){
                int px=x+2*i-width,pz=z+2*j-width;
                b.applyColumn(live.reset(),px,pz,true);
                c.applyColumn(raw.reset(),px,pz,true);
                var preview=tile.lookup(i,j);
                if(raw.height!=live.height || raw.regionMoisture!=live.regionMoisture ||
                    preview.height!=live.height || preview.regionTemperature!=live.regionTemperature ||
                    !a.landforms().soil(a,px,pz).equals(b.landforms().soil(b,px,pz)))
                    throw new AssertionError(px+" "+pz+" raw="+raw.height+" live="+live.height+" preview="+preview.height);
                sum+=preview.height;
            }
            if(sum==last)throw new AssertionError("scale had no effect");
            last=sum;
            System.out.println("matched "+width*width+" height sum "+sum);
        }
    }
}
