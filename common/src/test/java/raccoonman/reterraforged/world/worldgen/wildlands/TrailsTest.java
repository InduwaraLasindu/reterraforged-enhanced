package raccoonman.reterraforged.world.worldgen.wildlands;

import org.junit.jupiter.api.Test;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;

class TrailsTest {
    @Test void regionalChoices() {
        int[] baseline=IntStream.range(-8192,8192).map(x->TrailBiomes.region(73,x*31,-17*x)).toArray();
        int[] parallel=IntStream.range(-8192,8192).parallel().map(x->TrailBiomes.region(73,x*31,-17*x)).toArray();
        assertArrayEquals(baseline,parallel);
        assertEquals(8,IntStream.of(baseline).distinct().count());
        assertTrue(IntStream.range(-8192,8192).filter(x->TrailBiomes.region(74,x*31,-17*x)!=baseline[x+8192]).count()>12000);
    }
    @Test void rimAndApron() {
        for(int level=1;level<=10;level++){
            int radius=225+65*level;
            var vent=new Caldera.Vent(-1,0,-1600,560,radius,84723,62,200*level);
            for(int a=0;a<360;a++){
                double dx=radius*Math.cos(Math.toRadians(a)),dz=radius*Math.sin(Math.toRadians(a));
                assertEquals(90,vent.height(-1600+dx,560+dz,1,90));
                assertTrue(vent.height(-1600+.15*dx,560+.15*dz,.15,90)>vent.height(-1600,560,0,90));
                assertTrue(vent.height(-1600+.29*dx,560+.29*dz,.29,90)>vent.height(-1600+.48*dx,560+.48*dz,.48,90));
            }
            assertEquals(vent.run(-1700,560,100.0/radius),vent.run(-1700,560-1e-9,100.0/radius),1e-6);
        }
    }
    @Test void frontsOpenFromSummitToFoot() {
        assertTrue(TrailCooling.arrival(.155,1)<TrailCooling.arrival(.26,0));
        assertTrue(TrailCooling.arrival(.26,1)<TrailCooling.arrival(.58,0));
        for(int i=155;i<=580;i++){
            double r=i*.001;
            assertTrue(TrailCooling.delay(r,0)-TrailCooling.arrival(r,1)>200);
        }
    }
    @Test void coolingOrder() {
        assertTrue(TrailCooling.delay(.58,1)<TrailCooling.delay(.155,0));
        assertTrue(TrailCooling.delay(.58,0)>30);
    }
}
