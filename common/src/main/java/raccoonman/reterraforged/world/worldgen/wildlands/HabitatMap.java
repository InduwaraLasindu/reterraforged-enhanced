package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.concurrent.atomic.AtomicReferenceArray;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A site owns the same habitat on both sides of a quart or chunk boundary.
 * Score a Voronoi centre against its surroundings once, without querying the biome registry. */
public final class HabitatMap {
    private record Choice(int i,int j,int index) {}
    private final AtomicReferenceArray<Choice> choices=new AtomicReferenceArray<>(2048);
    private final long seed;
    public HabitatMap(long seed){this.seed=seed;}

    public int select(Heightmap map,int x,int z) {
        long key=TrailBiomes.regionKey(seed,x,z);
        int i=(int)(key>>32),j=(int)key;
        int slot=(int)hash(seed+742,i,j)&2047;
        var saved=choices.get(slot);
        if(saved!=null && saved.i==i && saved.j==j)return saved.index;
        int index=(int)hash(seed+173,i,j)&7;
        if(index<6){
            int px=(int)Math.round(364*(i+.19+.62*unit(seed+121,i,j)));
            int pz=(int)Math.round(364*(j+.19+.62*unit(seed+128,i,j)));
            var cell=new Cell();
            map.applyColumn(cell,px,pz,true);
            double elevation=cell.height*map.levels().worldHeight;
            double moisture=cell.regionMoisture,heat=cell.regionTemperature;
            double river=cell.riverMask;
            double low=elevation,high=elevation,mean=0;
            for(int d=0;d<4;d++){
                int dx=d==0?-48:d==1?48:0;
                int dz=d==2?-48:d==3?48:0;
                map.applyGroundColumn(cell.reset(),px+dx,pz+dz);
                double y=cell.height*map.levels().worldHeight;
                low=Math.min(low,y);
                high=Math.max(high,y);
                mean+=y*.25;
                river=Math.min(river,cell.riverMask);
            }
            index=choose(index,heat,moisture,high-low,mean-elevation,river);
        }
        choices.set(slot,new Choice(i,j,index));
        return index;
    }

    static int choose(int pick,double heat,double moisture,double range,double hollow,double river){
        if(pick>=6)return pick;
        if(range>54 && hollow<-7)return 3; // exposed crest
        if(heat>.62 && moisture<.31 && (pick==1||pick==5))return 0;
        if(heat<.23 && pick==2)return 0;
        if(river<.36 && hollow>2 && moisture>.39 && range<35)return 5;
        if(pick==5 && (hollow<-3 || moisture<.34 || range>47))return range>31?3:0;
        if(pick==3 && range<8)return moisture>.56?1:2;
        if(pick==4 && moisture<.28)return 0;
        if(pick==0 && moisture>.76 && hollow>2)return 1;
        return pick;
    }
}
