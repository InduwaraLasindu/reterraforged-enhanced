package raccoonman.reterraforged.client.gui.screen.presetconfig;

import java.util.concurrent.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;
import raccoonman.reterraforged.world.worldgen.cell.Cell;

/** Compare rendered pixels to a stencil rebuilt from independent world columns. */
public class LayerSurvey {
    public static void main(String[] args) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        int seed=174381;
        var p=WildlandsPreset.trails();
        WildlandsPreset.applyScale(p,3);
        var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(p,c))
                .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        var noise=provider.lookupOrThrow(RTFRegistries.NOISE);
        var live=GeneratorContext.makeCached(p,noise,seed,3,4,false).generator.getHeightmap();
        int snow=p.miscellaneous().snowLine.height,top=p.world().properties.worldHeight-1;
        for(int factor=2;factor<=4;factor++) {
            var generator=GeneratorContext.makeUncached(p,noise,seed,factor,0,2).generator;
            int zoom=2<<(4-factor),cx=-7693-5*zoom,cz=-12293-7*zoom;
            try {
                generator.generatePreview(cx,cz,zoom,()->true,n->{throw new AssertionError("cancelled progress");}).join();
                throw new AssertionError("missed cancellation");
            } catch(CompletionException ex) {
                if(!(ex.getCause() instanceof CancellationException))throw ex;
            }
            if(factor==2) {
                var started=new java.util.concurrent.atomic.AtomicBoolean();
                try {
                    generator.generatePreview(cx,cz,zoom,started::get,n->started.set(true)).join();
                    throw new AssertionError("published a cancelled map");
                } catch(CompletionException ex) {
                    if(!started.get() || !(ex.getCause() instanceof CancellationException))throw ex;
                }
            }
            var tile=generator.generatePreview(cx,cz,zoom,()->false,n->{}).join();
            int width=tile.getBlockSize().size(), checks=0;
            if(width!=(16<<factor))throw new AssertionError(width);
            for(int i=2;i<width-2;i+=width/8)for(int j=2;j<width-2;j+=width/8) {
                int x=cx+(i-width/2)*zoom,z=cz+(j-width/2)*zoom;
                var cell=tile.lookup(i,j);
                int[] colors=new int[RenderMode.values().length];
                for(var mode:RenderMode.values())if(mode.planned())
                    colors[mode.ordinal()]=WatershedColors.color(tile,generator.getHeightmap(),cell,i,j,x,z,zoom,seed,snow,top,mode);
                // Stencils do not overlap. Replace each one only after recording all three layers.
                for(int u=-1;u<=1;u++)for(int v=-1;v<=1;v++) {
                    if(u*v!=0)continue;
                    var raw=new Cell();
                    live.applyColumn(raw,x+u*zoom,z+v*zoom,true);
                    var drawn=tile.lookup(i+u,j+v);
                    if(raw.height!=drawn.height || raw.regionTemperature!=drawn.regionTemperature
                            || raw.regionMoisture!=drawn.regionMoisture || raw.riverMask!=drawn.riverMask)
                        throw new AssertionError("column "+width+" "+x+" "+z+" "+raw.height+" "+drawn.height);
                    drawn.copyFrom(raw);
                }
                for(var mode:RenderMode.values())if(mode.planned()) {
                    int expected=WatershedColors.color(tile,live,cell,i,j,x,z,zoom,seed,snow,top,mode);
                    if(expected!=colors[mode.ordinal()])throw new AssertionError(mode+" "+x+" "+z);
                    checks++;
                }
            }
            System.out.println(width+" pixels per side, checked "+checks);
        }
    }
}
