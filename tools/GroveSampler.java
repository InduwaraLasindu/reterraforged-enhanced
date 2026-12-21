import raccoonman.reterraforged.world.worldgen.feature.template.SculptedCrown;
import java.util.*;
import java.nio.file.*;

/** Build a Creative-only specimen pack. Never run functions automatically. */
public class GroveSampler {
    static String block(String species,int c){
        if(c>=3 && c<=8) return species+"_leaves[persistent=true,distance="+(c-2)+"]";
        if(c>=9 && c<=11) return species+"_wood[axis="+"xyz".charAt(c-9)+"]";
        return switch(c){
            case 15,16,17,18 -> "vine["+List.of("east","west","south","north").get(c-15)+"=true]";
            case 26 -> "purple_stained_glass";
            case 27 -> "purple_wool";
            case 28 -> "magenta_stained_glass";
            case 29 -> "pink_stained_glass";
            case 30 -> "purple_stained_glass_pane";
            case 31 -> "magenta_stained_glass_pane";
            case 32 -> species+"_fence[east=true,west=true]";
            case 33 -> species+"_fence[north=true,south=true]";
            default -> throw new IllegalArgumentException(""+c);
        };
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]), data=root.resolve("data/grove/function");
        Files.createDirectories(data);
        Files.writeString(root.resolve("pack.mcmeta"),"""
        {"pack":{"min_format":129,"max_format":129,"description":"Sculpted Groves | Creative specimen kit for 26.4"}}
        """);
        for (var s:SculptedCrown.Style.values()){
            int t=s.ordinal();
            var species=List.of("birch","oak","jungle","oak","cherry").get(t);
            var folder=data.resolve(List.of("birch","oak","tropical","willow","wisteria").get(t));
            Files.createDirectories(folder);
            for (int i=0;i<6;i++){
                int variant=new int[]{18,22,13,3,7,12}[i];
                var age=List.of("bush","young","small","medium","mature","giant").get(i);
                var lines=new ArrayList<String>();
                var vox=SculptedCrown.grow(s,i,variant);
                // Solid anchors, live crown, adornments, then vines from top to bottom.
                for(int pass=0;pass<4;pass++){
                    for(int v:vox){
                        int c=v>>>16,x=(v&31)-15,y=(v>>>10)&63,z=((v>>>5)&31)-15;
                        if((c>=9 && c<=11?0:c<=8?1:c>=26?2:3)!=pass)continue;
                        lines.add("setblock ~"+x+" ~"+y+" ~"+z+" minecraft:"+block(species,c)+" keep");
                    }
                }
                if(lines.size()!=vox.length)throw new IllegalStateException();
                Files.write(folder.resolve(age+".mcfunction"),lines);
                System.out.println(s+" "+age+" "+variant+" "+vox.length);
            }
        }
    }
}
