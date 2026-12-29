package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.biome.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Parent controls feature order and climate. Habitat controls understory, local colour and water. */
public final class TrailBiomes {
    public enum Habitat { HEATH, FERN, FLOWERS, SCREE, THICKET, SPRINGS }
    public record Range(String parent, Province province, int grass, int leaf, int water, String names) {
        public ResourceKey<Biome> source() { return ResourceKey.create(Registries.BIOME,Identifier.parse(parent)); }
    }
    public record Site(Range range, Habitat cover, ResourceKey<Biome> id) {}
    public static final List<Range> RANGES=List.of(
        new Range("plains",Province.OPEN,0x98bc60,0x669940,0x397fbb,"rye_downs bracken_fields buttercup_vale flint_pastures thorn_commons dew_meadows"),
        new Range("sunflower_plains",Province.OPEN,0xb0bf57,0x85a53c,0x3888ad,"sunburnt_heath golden_hollow sunburst_prairie amber_bluffs honey_hedges millpond_fields"),
        new Range("meadow",Province.MEADOW,0x84be78,0x529453,0x3387ac,"windgrass_fell fern_saddles wildflower_cirque shale_meadow high_orchard springhead"),
        new Range("cherry_grove",Province.MEADOW,0x93cc83,0x69a355,0x4aa8ae,"petal_downs shaded_sakura rose_terraces blossom_crags pink_canopy cherry_pools"),
        new Range("forest",Province.WOOD,0x7caa4f,0x508336,0x337fad,"oak_openings hartwood foxglove_woods boulder_oaks tangled_wood springwood"),
        new Range("birch_forest",Province.WOOD,0x99bf62,0x7eac49,0x428cbd,"silver_heath paper_glen birch_blossom chalk_birches silver_copse mirror_woods"),
        new Range("old_growth_birch_forest",Province.WOOD,0x89b961,0x6fa34d,0x34899f,"high_birches ancient_dells lantern_glades white_ramparts ivory_thicket birch_fens"),
        new Range("dark_forest",Province.WOOD,0x567a37,0x375b2c,0x315f78,"dusky_glade mosswood violet_shade basalt_oaks deep_canopy blackwater_wood"),
        new Range("flower_forest",Province.MEADOW,0x80bc5a,0x539e38,0x389dc1,"clover_glades fern_orchard painter_woods limestone_gardens bee_woods lily_dell"),
        new Range("taiga",Province.PINE,0x75a481,0x49816a,0x3a6b9f,"pine_heath misty_taiga fireweed_pines granite_taiga needle_maze spruce_tarns"),
        new Range("old_growth_pine_taiga",Province.PINE,0x769468,0x55774d,0x32758c,"high_pine_park fern_cathedral golden_needles boulder_pines old_pine_grove spring_pines"),
        new Range("old_growth_spruce_taiga",Province.PINE,0x689674,0x3a7653,0x326e89,"spruce_barrens velvet_forest spruce_glades stone_spires deep_spruces greenwater"),
        new Range("savanna",Province.SAVANNA,0xc4b554,0x9a9f39,0x458a91,"straw_steppe shade_savanna acacia_bloom ochre_kopjes thornveld waterhole_savanna"),
        new Range("savanna_plateau",Province.SAVANNA,0xc6af59,0x929837,0x4084a5,"golden_tableland plateau_gully saffron_fields broken_mesas thorn_plateau hanging_oasis"),
        new Range("jungle",Province.JUNGLE,0x52bc31,0x369b27,0x258e8e,"jungle_clearings fern_jungle orchid_canopy jungle_karst vine_labyrinth emerald_pools"),
        new Range("sparse_jungle",Province.JUNGLE,0x75c443,0x49a237,0x26979c,"monsoon_grassland mist_gardens parrot_glade vine_cliffs bamboo_fringe rain_basins"),
        new Range("windswept_hills",Province.OPEN,0x85ac87,0x5e9068,0x4475b8,"billowing_moor hanging_ferns bellflower_hills broken_fells twisted_copse high_seep"),
        new Range("windswept_forest",Province.WOOD,0x76ab79,0x508964,0x447fa9,"wind_pruned_wood cloudwood woodland_terraces scree_forest stormwood cascade_woods")
    );
    public static final Map<ResourceKey<Biome>,Site> SITES;
    static {
        Map<ResourceKey<Biome>,Site> sites=new LinkedHashMap<>();
        for (Range range:RANGES) {
            String[] names=range.names.split(" ");
            if(names.length!=6)throw new IllegalStateException(range.parent);
            for(Habitat h:Habitat.values()) {
                var key=ResourceKey.create(Registries.BIOME,Identifier.parse("reterraforged:"+names[h.ordinal()]));
                if(sites.put(key,new Site(range,h,key))!=null)throw new IllegalStateException(names[h.ordinal()]);
            }
        }
        SITES=Collections.unmodifiableMap(sites);
    }
    public static Site site(Holder<Biome> b) {
        var key=b.unwrapKey().orElse(null);
        return key==null ? null : SITES.get(key);
    }
    public static boolean owned(Holder<Biome> b) {
        var k=b.unwrapKey().orElse(null);
        return k!=null && (k.identifier().getNamespace().equals("minecraft") || SITES.containsKey(k));
    }

    private final Map<ResourceKey<Biome>,List<Holder<Biome>>> bands=new HashMap<>();
    private final Registry<Biome> registry;
    private volatile Set<Holder<Biome>> possible;
    public TrailBiomes(Registry<Biome> registry) {
        this.registry=registry;
        for (var s:SITES.values()) bands.computeIfAbsent(s.range.source(),k->new ArrayList<>()).add(registry.getOrThrow(s.id));
    }
    public Set<Holder<Biome>> expand(Set<Holder<Biome>> source) {
        var result=possible;
        if(result!=null)return result;
        var all=new LinkedHashSet<>(source);
        for(var entry:bands.entrySet())if(source.contains(registry.getOrThrow(entry.getKey())))all.addAll(entry.getValue());
        possible=Collections.unmodifiableSet(all);
        return possible;
    }
    // Domain warp a jittered Voronoi grid. A quarter of cells keep their native biome.
    public static int region(long seed,int x,int z) {
        long key=regionKey(seed,x,z);
        return (int)hash(seed+173,(int)(key>>32),(int)key)&7;
    }
    static long regionKey(long seed,int x,int z) {
        double u=(x+68*noise(seed+49,x,z,163)+13*noise(seed+59,x,z,37))/364;
        double v=(z+68*noise(seed+61,x,z,163)+13*noise(seed+82,x,z,37))/364;
        int a=(int)Math.floor(u),b=(int)Math.floor(v);
        double best=Double.POSITIVE_INFINITY;
        long index=0;
        for(int i=a-1;i<=a+1;i++)for(int j=b-1;j<=b+1;j++){
            double dx=i+.19+.62*unit(seed+121,i,j)-u,dz=j+.19+.62*unit(seed+128,i,j)-v;
            double score=dx*dx+dz*dz;
            if(score<best){best=score;index=((long)i<<32)|(j&0xffffffffL);}
        }
        return index;
    }
    public boolean eligible(Holder<Biome> base) {return bands.containsKey(base.unwrapKey().orElse(null));}
    public Holder<Biome> pick(Holder<Biome> base,int index) {
        if(index>=6)return base;
        var row=bands.get(base.unwrapKey().orElse(null));
        return row==null?base:row.get(index);
    }
}
