import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import raccoonman.reterraforged.registries.RTFRegistries;
import raccoonman.reterraforged.data.worldgen.preset.PresetNoiseData;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.WildlandsPreset;

/** Terrain only, before conversion to Minecraft blocks, lighting, structures and decoration. */
public class TrailBenchmark {
    public static void main(String[] args) {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        for (boolean trails : new boolean[]{false,true,true,false}) {
            var preset=trails ? WildlandsPreset.trails() : WildlandsPreset.alpine();
            var provider=new RegistrySetBuilder().add(RTFRegistries.NOISE,c->PresetNoiseData.bootstrap(preset,c))
                .build(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
            var gen=GeneratorContext.makeCached(preset,provider.lookupOrThrow(RTFRegistries.NOISE),174381,3,4,false).generator;
            for(int i=0;i<4;i++) gen.generate(i,-i).join();
            if(trails) {
                var other=GeneratorContext.makeCached(preset,provider.lookupOrThrow(RTFRegistries.NOISE),174381,3,1,false).generator;
                long expected=hash(gen.generate(-1,2).join());
                long actual=hash(other.generate(-1,2).join());
                if(expected!=actual)throw new AssertionError("terrain differs "+expected+" "+actual);
                System.out.println("batch 1/4 terrain digest "+actual);
            }
            long start=System.nanoTime();
            int chunks=0;
            for(int i=0;i<16;i++) {
                var tile=gen.generate(2*i-11,i+8).join();
                int width=tile.getChunksSize().size();
                chunks+=width*width;
                if(trails && args.length>0 && args[0].equals("routes")) {
                    var map=gen.getHeightmap();
                    for(int z=0;z<width;z++)for(int x=0;x<width;x++)
                        map.landforms().route(map,tile.getBlockX()+16*x,tile.getBlockZ()+16*z);
                }
            }
            long elapsed=System.nanoTime()-start;
            System.out.printf("Terrain %s chunks=%d seconds=%.3f chunks/s=%.2f%n",trails?"Trails":"Alpine",chunks,elapsed/1e9,chunks*1e9/elapsed);
        }
    }

    static long hash(raccoonman.reterraforged.world.worldgen.densityfunction.tile.Tile tile) {
        long h=0;
        for(var c:tile.getBacking()) {
            if(c==null)continue;
            if(!Float.isFinite(c.height))throw new AssertionError("non-finite terrain");
            h=31*h+Float.floatToIntBits(c.height);
            h=31*h+Float.floatToIntBits(c.riverMask);
            h=31*h+Float.floatToIntBits(c.temperature);
        }
        return h;
    }
}
