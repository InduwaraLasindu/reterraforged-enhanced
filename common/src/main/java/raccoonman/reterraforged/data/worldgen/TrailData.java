package raccoonman.reterraforged.data.worldgen;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.biome.Biome;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;

/** Export into the selected world only. Copy the loaded parent with registry IDs intact. */
public record TrailData(PackOutput output, HolderLookup.Provider access) implements DataProvider {
    public String getName(){return "Trails biomes and inherited tags";}
    private static final int[] TINT={0xceb665,0x44855b,0xa3cd60,0x949887,0x366c37,0x539c8c};
    private static String tint(int base,int shade){
        int result=0;
        for(int i=0;i<24;i+=8)result|=(4*((base>>i)&255)+((shade>>i)&255))/5<<i;
        return String.format(Locale.ROOT,"#%06x",result);
    }
    public CompletableFuture<?> run(CachedOutput cache) {
        var registry=access.lookupOrThrow(Registries.BIOME);
        var ops=access.createSerializationContext(JsonOps.INSTANCE);
        var path=output.createRegistryElementsPathProvider(Registries.BIOME);
        var tags=output.createRegistryTagsPathProvider(Registries.BIOME);
        var additions=new TreeMap<Identifier,JsonArray>();
        var jobs=new ArrayList<CompletableFuture<?>>();
        var parents=new HashMap<TrailBiomes.Range,JsonObject>();
        for(var site:TrailBiomes.SITES.values()) {
            var range=site.range();
            var parent=registry.getOrThrow(range.source());
            var data=parents.computeIfAbsent(range,r->Biome.DIRECT_CODEC.encodeStart(ops,parent.value()).getOrThrow().getAsJsonObject()).deepCopy();
            int shade=TINT[site.cover().ordinal()];
            var fx=data.getAsJsonObject("effects");
            fx.addProperty("grass_color",tint(range.grass(),shade));
            fx.addProperty("foliage_color",tint(range.leaf(),shade));
            fx.addProperty("water_color",tint(range.water(),shade));
            jobs.add(DataProvider.saveStable(cache,data,path.json(site.id().identifier())));
            for (String tag:TrailTags.names(range.parent()).split(" ")) {
                additions.computeIfAbsent(Identifier.parse(tag),k->new JsonArray()).add(site.id().identifier().toString());
            }
        }
        additions.forEach((id,values)->{
            var tag=new JsonObject();
            tag.addProperty("replace",false);
            tag.add("values",values);
            jobs.add(DataProvider.saveStable(cache,tag,tags.json(id)));
        });
        return CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new));
    }
}
