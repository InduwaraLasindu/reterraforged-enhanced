package raccoonman.reterraforged.world.worldgen.wildlands;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** Persisted in the world preset. Absence decodes to legacy behavior on every loader. */
public record Headwaters(int revision, int quality, int erosion, int patchSize, int rainShadow,
                         boolean channels, boolean braids, boolean outposts) {
    public static final Headwaters OFF = new Headwaters(0, 2, 65, 100, 65, true, false, false);
    public static final Headwaters DEFAULT = new Headwaters(1, 2, 65, 100, 65, true, true, false);
    public boolean enabled() { return revision >= 1 && revision <= 9; }
    public boolean living() { return revision == 3 || mosaic(); }
    public boolean mosaic() { return revision == 4 || alpine(); }
    public boolean alpine() { return revision == 5 || trails(); }
    public boolean trails() { return revision == 6 || hiking(); }
    public boolean hiking() { return revision == 7 || grove(); }
    public boolean grove() { return revision == 8 || continuousClimate(); }
    public boolean continuousClimate() { return revision == 9; }
    public static final Codec<Headwaters> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(1,9).fieldOf("revision").forGetter(Headwaters::revision),
        Codec.intRange(1,3).optionalFieldOf("quality",2).forGetter(Headwaters::quality),
        Codec.intRange(0,100).optionalFieldOf("erosion",65).forGetter(Headwaters::erosion),
        Codec.intRange(50,200).optionalFieldOf("patchSize",100).forGetter(Headwaters::patchSize),
        Codec.intRange(0,100).optionalFieldOf("rainShadow",65).forGetter(Headwaters::rainShadow),
        Codec.BOOL.optionalFieldOf("channels",true).forGetter(Headwaters::channels),
        Codec.BOOL.optionalFieldOf("braids",true).forGetter(Headwaters::braids),
        Codec.BOOL.optionalFieldOf("outposts",false).forGetter(Headwaters::outposts)
    ).apply(i,Headwaters::new));
}
