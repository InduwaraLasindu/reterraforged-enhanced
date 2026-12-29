package raccoonman.reterraforged.world.worldgen.feature.template;

import java.io.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailTreeTest {
    @Test void mapleFallback() {
        Set<String> leaves=new HashSet<>();
        for(int x=-400;x<=400;x+=4) {
            var pair=ForestBiomes.resolve("biomesoplenty:maple_woods",42,x,21,true,false);
            leaves.add(pair.alternativeLeaves());
        }
        assertEquals(Set.of("biomesoplenty:pink_maple_leaves","biomesoplenty:magenta_maple_leaves",
            "biomesoplenty:purple_maple_leaves"),leaves);
        assertNull(ForestBiomes.resolve("biomesoplenty:bayou",42,0,0,true,false).alternativeLeaves());
    }

    @Test void catalog() throws Exception {
        Set<String> woods = new HashSet<>();
        int min = Integer.MAX_VALUE;
        try (var in = new BufferedReader(new InputStreamReader(getClass().getResourceAsStream("/reterraforged/enhanced_trees/palettes.tsv")))) {
            var rows = new ArrayList<>(in.lines().toList());
            rows.add("minecraft:pale_oak_log\tminecraft:pale_oak_leaves\tround");
            rows.add("minecraft:mangrove_log\tminecraft:mangrove_leaves\tround");
            for (String row : rows) {
                String[] fields=row.split("\t");
                if (!woods.add(fields[0])) continue;
                var style=SculptedCrown.style(fields[0],fields[2].toUpperCase(Locale.ROOT));
                Set<Integer> shapes=new HashSet<>();
                byte[] grid=new byte[42*1024];
                for (int b=0;b<6;b++) for (int v=0;v<SculptedCrown.VARIANTS;v++) {
                    int[] voxels=SculptedCrown.grove(style,b,v,fields[0]);
                    if(v==0) assertArrayEquals(voxels,SculptedCrown.grove(style,b,v,fields[0]));
                    Arrays.fill(grid,(byte)0);
                    for(int cell:voxels) {
                        int pos=cell&65535;
                        if ((cell>>>16)>=26) fail("unknown state");
                        grid[pos]=(byte)(cell>>>16);
                        if(Math.max(Math.abs((pos&31)-15),Math.abs(((pos>>5)&31)-15))>TreePlacementEngine.crownLimit(b)) fail("extent");
                    }
                    assertTrue(grid[495]>=9);
                    for(int cell:voxels) {
                        int pos=cell&65535,code=grid[pos];
                        if(code<3||code>8)continue;
                        boolean found=false;
                        for(int off:STEPS) {
                            int other=grid[pos+off];
                            if(code==3 ? other>=9 && other<=14 : other==code-1)found=true;
                        }
                        if (!found)fail(fields[0]+" disconnected leaf");
                    }
                    int[] queue=new int[voxels.length];
                    int count=0,wood=0;
                    for (int cell:voxels) {
                        int pos=cell&65535;
                        if (grid[pos]<9 || grid[pos]>14) continue;
                        wood++;
                        if(pos<1024){queue[count++]=pos;grid[pos]=0;}
                    }
                    for (int k=0;k<count;k++) for(int step:STEPS) {
                        int n=queue[k]+step;
                        if(n>=0 && grid[n]>=9 && grid[n]<=14){grid[n]=0;queue[count++]=n;}
                    }
                    if(count!=wood)fail(fields[0]+" floating wood at "+b+"/"+v);
                    Arrays.sort(voxels);
                    shapes.add(Arrays.hashCode(voxels));
                }
                min=Math.min(min,shapes.size());
                assertTrue(shapes.size()>=80,fields[0]);
            }
        }
        assertTrue(woods.size()>=83);
        System.out.println("Trails wood IDs="+woods.size()+" minimum distinct shapes="+min);
    }
    static final int[] STEPS={1,-1,32,-32,1024,-1024};
}
