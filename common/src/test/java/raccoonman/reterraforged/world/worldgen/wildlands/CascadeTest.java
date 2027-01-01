package raccoonman.reterraforged.world.worldgen.wildlands;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CascadeTest {
    @Test void linkedOutletRemainsConnectedAcrossRotations() {
        for(int seed=0;seed<512;seed++) {
            int cx=(seed%3-1)*224+112,cz=-112;
            var b=new Landforms.Basin(0,0,cx,cz,150,26,21,.4,seed,true);
            Cascade c=Cascade.forBasin(b);
            assertNotNull(c);
            int drops=0;
            for(int i=-45;i<=45;i++)for(int j=-45;j<=45;j++){
                int x=cx+i,z=cz+j;
                if(c.along(x,z)<35 || c.along(x,z)>36)continue;
                if(c.falls(x,z)) {
                    drops++;
                    assertTrue(c.bed(x,z,148)<147);
                    assertTrue(c.falls((x>>4)*16+(x&15),(z>>4)*16+(z&15)));
                }
            }
            assertTrue(drops>0,"disconnected lip "+seed);
            double angle=Field.unit(seed,79,3)*2*Math.PI;
            for(int i=0;i<=56;i++) {
                double bend=5.6*Math.sin(i*Math.PI/28);
                int x=cx+(int)Math.round(i*Math.cos(angle)-bend*Math.sin(angle));
                int z=cz+(int)Math.round(i*Math.sin(angle)+bend*Math.cos(angle));
                int bed=c.bed(x,z,TrailRelief.bed(150,b.distance(x,z),156));
                assertTrue(bed<(c.along(x,z)<35?150:147),"dry outlet "+seed+" "+i);
            }
        }
        assertNull(Cascade.forBasin(new Landforms.Basin(0,0,112,112,150,37,22,0,1,true)));
        assertNull(Cascade.forBasin(new Landforms.Basin(0,0,112,112,150,25,22,0,1,false)));
    }
}
