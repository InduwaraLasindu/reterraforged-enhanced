package raccoonman.reterraforged.world.worldgen.feature.template;

import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes.Site;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Bedrock, tall accent, companion flowers, patch width and spacing of stands by parent. */
record TrailPalette(Block rock, Block bloom, Block companion, int span, double canopy) {
    private static final java.util.Map<String, TrailPalette> TYPES=java.util.Map.ofEntries(
        row("plains",ANDESITE,OXEYE_DAISY,CORNFLOWER,16,.72),
        row("sunflower_plains",SANDSTONE,DANDELION,ORANGE_TULIP,23,.55),
        row("meadow",TUFF,ALLIUM,CORNFLOWER,13,.63),
        row("cherry_grove",CALCITE,PINK_TULIP,WHITE_TULIP,10,.86),
        row("forest",COBBLESTONE,LILY_OF_THE_VALLEY,POPPY,12,.90),
        row("birch_forest",CALCITE,WHITE_TULIP,OXEYE_DAISY,17,.84),
        row("old_growth_birch_forest",DIORITE,AZURE_BLUET,LILY_OF_THE_VALLEY,21,.96),
        row("dark_forest",BASALT,ALLIUM,LILY_OF_THE_VALLEY,8,1.0),
        row("flower_forest",CALCITE,RED_TULIP,PINK_TULIP,7,.76),
        row("taiga",GRANITE,ALLIUM,AZURE_BLUET,19,.94),
        row("old_growth_pine_taiga",MOSSY_COBBLESTONE,DANDELION,FERN,25,.85),
        row("old_growth_spruce_taiga",TUFF,FERN,LILY_OF_THE_VALLEY,14,.98),
        row("savanna",GRANITE,ORANGE_TULIP,DANDELION,29,.68),
        row("savanna_plateau",RED_SANDSTONE,POPPY,ORANGE_TULIP,33,.52),
        row("jungle",MOSSY_COBBLESTONE,BLUE_ORCHID,FERN,9,1.0),
        row("sparse_jungle",ANDESITE,POPPY,FERN,18,.74),
        row("windswept_hills",TUFF,CORNFLOWER,AZURE_BLUET,27,.48),
        row("windswept_forest",STONE,OXEYE_DAISY,FERN,22,.70));
    private static java.util.Map.Entry<String,TrailPalette> row(String name, Block rock, Block bloom,
            Block companion, int span, double canopy) {
        return java.util.Map.entry(name,new TrailPalette(rock,bloom,companion,span,canopy));
    }
    static TrailPalette of(Site site) {return TYPES.get(site.range().parent());}

    double patch(Site site,long seed,int x,int z) {
        long salt=seed+site.id().identifier().getPath().hashCode();
        return noise(salt,x,z,span)+.31*noise(salt+53,x,z,4.5);
    }

    double density(Site site,long seed,int x,int z,double ordinary) {
        double patch=patch(site,seed,x,z);
        double cover=switch(site.cover()) {
            case HEATH -> .14+.44*ramp(.02,.74,patch);
            case SCREE -> .24+.34*ramp(.08,-.54,patch);
            case FLOWERS -> .45+.44*ramp(.32,-.27,patch);
            case SPRINGS -> .52+.43*ramp(-.61,.17,patch);
            case THICKET -> .70+.30*ramp(-.38,.19,patch);
            case FERN -> .68+.32*ramp(-.6,.48,patch);
        };
        return canopy*cover*switch(site.cover()) {
            case THICKET -> Math.max(.82,ordinary);
            case SPRINGS -> Math.max(.5,ordinary);
            default -> ordinary;
        };
    }
}
