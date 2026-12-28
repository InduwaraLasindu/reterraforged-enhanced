package raccoonman.reterraforged.world.worldgen.wildlands;

import static java.lang.Math.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Heightmap;
import raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType;

/** A vent belongs to one square. Its whole apron fits inside that square. */
public final class Caldera {
    private final long seed;
    private final int pitch, radius, top;
    private final AtomicReferenceArray<Vent> cache=new AtomicReferenceArray<>(256);

    Caldera(long seed,int level,int top) {
        this.seed=seed;
        this.radius=225+65*level;
        this.pitch=radius*6;
        this.top=top;
    }

    public record Vent(int i,int j,int x,int z,int radius,long salt,int sea,double rise) {
        public double distance(double px,double pz) {
            return hypot(px-x,pz-z)/radius;
        }
        // An integer angular frequency keeps the seam at -pi/pi closed.
        public double run(double px,double pz,double r) {
            double phase=atan2(pz-z,px-x)*5+unit(salt,4,8)*6.28;
            double curl=.55*sin(14*r)+.36*noise(salt+87,px,pz,46);
            return abs(sin(phase+curl))*r*radius/5;
        }
        public double height(double px,double pz,double r,double natural) {
            double rough=noise(salt+113,px,pz,41);
            double d=r+.035*rough*ramp(.06,.40,r);
            double wall=pow(max(0,1-max(0,d-.14)/.86),1.54);
            double bowl=.28*(1-ramp(.06,.145,d));
            double cut=(1-ramp(1,6,run(px,pz,r)))*ramp(.10,.20,r)*ramp(.81,.58,r);
            double h=sea+rise*(wall-bowl+.023*rough)-cut*4;
            return mix(max(natural,h),natural,ramp(.75,1,r));
        }
    }
    public Vent at(Heightmap map,int x,int z) {
        int i=floorDiv(x,pitch),j=floorDiv(z,pitch);
        int slot=(int)hash(seed+911,i,j)&255;
        Vent vent=cache.get(slot);
        if (vent==null || vent.i!=i || vent.j!=j) {
            long salt=hash(seed+912,i,j);
            int sea=map.levels().waterY;
            int cx=i*pitch+radius+(int)(unit(salt,7,8)*(pitch-2*radius));
            int cz=j*pitch+radius+(int)(unit(salt,1,2)*(pitch-2*radius));
            boolean inland=unit(salt,5,6)<.52;
            Cell point=new Cell();
            for(int k=-1;k<8 && inland;k++) {
                double offset=k<0 ? 0 : radius*.61;
                map.applySource(point.reset(),cx+(float)(offset*cos(k*PI/4)),cz+(float)(offset*sin(k*PI/4)));
                inland=point.height*map.levels().worldHeight>sea+3;
            }
            double rise=(top-sea)*(.65+.21*unit(salt,9,1));
            vent=new Vent(i,j,cx,cz,radius,salt,sea,inland ? rise : 0);
            cache.set(slot,vent);
        }
        return vent.rise>0 && abs(x-vent.x)<radius && abs(z-vent.z)<radius ? vent : null;
    }
    void uplift(Heightmap map,Cell cell,float x,float z) {
        Vent vent=at(map,(int)floor(x),(int)floor(z));
        if(vent==null)return;
        double r=vent.distance(x,z);
        if(r>=1)return;
        double y=cell.height*map.levels().worldHeight;
        double cone=vent.height(x,z,r,y);
        if(cone<=y)return;
        cell.height=(float)(cone*map.levels().unit);
        if(r<.73)cell.terrain=TerrainType.VOLCANO;
    }
}
