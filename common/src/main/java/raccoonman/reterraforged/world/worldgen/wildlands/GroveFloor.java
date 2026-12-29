package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.*;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A stand and its soil share one world-space patch. No chunk-local RNG or neighbour loads. */
public record GroveFloor(Block soil, int span, int ceiling, double density) {
    private static final Map<TrailBiomes.Site,GroveFloor> FLOORS=new HashMap<>();
    static {
        // In habitat order. Each entry sets substrate, patch width, mature stage and relative recruitment.
        row("plains", "c21/2/62 r12/3/88 r8/2/66 a11/2/55 r9/3/125 m15/3/93");
        row("sunflower_plains","c25/2/53 r16/3/80 c11/2/51 s17/2/52 r12/3/117 m19/3/87");
        row("meadow","c19/2/54 m13/3/82 r7/2/56 t16/2/46 r14/4/119 m9/3/90");
        row("cherry_grove","r14/3/74 m10/4/103 r8/3/81 k12/3/65 r17/5/114 m11/4/93");
        row("forest","c17/3/68 m12/5/103 r10/4/82 a9/3/67 r8/4/123 m15/4/97");
        row("birch_forest","c18/3/71 m15/4/94 r9/3/75 k18/3/62 r11/4/121 m16/4/91");
        row("old_growth_birch_forest","r26/4/70 m20/5/98 r15/4/74 d19/4/63 r12/5/120 m22/5/91");
        row("dark_forest","p14/4/78 m9/5/110 r7/4/84 b14/3/68 p11/5/125 m13/4/102");
        row("flower_forest","r12/3/72 m8/4/96 r6/3/70 k9/3/64 r8/4/115 m10/4/96");
        row("taiga","p22/3/73 m16/4/102 p11/3/79 g13/3/63 p12/4/124 m14/4/91");
        row("old_growth_pine_taiga","p28/4/69 m23/5/94 p18/4/77 a19/4/65 p21/5/113 m20/5/93");
        row("old_growth_spruce_taiga","p23/4/66 m17/5/108 p13/4/78 t16/4/64 p15/5/121 m18/5/96");
        row("savanna","c31/2/52 r21/4/97 c12/3/73 g22/2/43 c13/3/123 r16/4/105");
        row("savanna_plateau","c36/2/49 r18/3/89 c16/2/60 o27/2/41 c17/3/114 r12/4/102");
        row("jungle","r20/4/71 m12/5/106 m8/4/84 k11/3/70 r10/5/122 m17/5/104");
        row("sparse_jungle","c24/3/63 m16/4/97 r13/3/76 a18/3/58 r9/4/119 m20/4/99");
        row("windswept_hills","c26/1/45 m12/2/73 r14/2/55 t23/1/37 r11/2/109 m10/2/76");
        row("windswept_forest","c22/2/58 m18/4/95 r13/3/72 a20/2/48 r13/3/110 m14/3/89");
        if(FLOORS.size()!=TrailBiomes.SITES.size()) throw new IllegalStateException("Missing habitat");
    }
    private static void row(String parent,String line) {
        String[] specs=line.split(" ");
        for(var site:TrailBiomes.SITES.values()) if(site.range().parent().equals(parent)) {
            String spec=specs[site.cover().ordinal()];
            Block block=switch(spec.charAt(0)) {
                case 'c' -> COARSE_DIRT;
                case 'r' -> ROOTED_DIRT;
                case 'm' -> MOSS_BLOCK;
                case 'p' -> PODZOL;
                case 'a' -> ANDESITE;
                case 't' -> TUFF;
                case 'k' -> CALCITE;
                case 'b' -> BASALT;
                case 's' -> SANDSTONE;
                case 'o' -> RED_SANDSTONE;
                case 'd' -> DIORITE;
                case 'g' -> GRANITE;
                default -> throw new IllegalArgumentException(spec);
            };
            String[] n=spec.substring(1).split("/");
            FLOORS.put(site,new GroveFloor(block,Integer.parseInt(n[0]),Integer.parseInt(n[1]),Integer.parseInt(n[2])*.01));
        }
    }
    public static GroveFloor of(TrailBiomes.Site site) {return FLOORS.get(site);}
    public double patch(long seed,int x,int z) {
        return noise(seed+8051,x,z,span)+.22*noise(seed-147,x,z,5);
    }
    Block ground(TrailBiomes.Habitat cover,long seed,int x,int z,double slope,double moisture,Block original) {
        double threshold=switch(cover) {
            case SCREE -> .63-.47*ramp(.12,.61,slope);
            case SPRINGS -> .74-.56*ramp(.31,.77,moisture);
            case FERN -> .51-.30*moisture;
            case FLOWERS -> .59;
            case THICKET -> .30;
            case HEATH -> .36+.22*moisture;
        };
        return patch(seed,x,z)>threshold ? soil : original;
    }
}
