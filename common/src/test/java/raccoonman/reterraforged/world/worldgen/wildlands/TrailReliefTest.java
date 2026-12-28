package raccoonman.reterraforged.world.worldgen.wildlands;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TrailReliefTest {
    @Test void linkedPoolsStayWetAcrossChunks() {
        for(int sign:new int[]{-1,1})for(int seed=0;seed<32;seed++) {
            int x=sign*112,z=sign*112;
            var lake=new Landforms.Basin(0,0,x,z,152,37,22,.38,seed,true);
            double angle=Field.unit(seed,79,3)*2*Math.PI;
            for(int i=0;i<=56;i++){
                double bend=5.6*Math.sin(i*Math.PI/28);
                int px=(int)Math.round(x+i*Math.cos(angle)-bend*Math.sin(angle));
                int pz=(int)Math.round(z+i*Math.sin(angle)+bend*Math.cos(angle));
                assertEquals(150,TrailRelief.bed(152,lake.distance(px,pz),207));
                assertEquals(lake.distance(px,pz),lake.distance((px>>4)*16+(px&15),(pz>>4)*16+(pz&15)));
            }
        }
    }
    @Test void shorelineAndSnowBounds() {
        for(int raw=40;raw<=200;raw++){
            int previous=0;
            for(int i=0;i<1150;i++) {
                int y=TrailRelief.bed(100,i*.001,raw);
                assertTrue(y>=previous && y<=106);
                if(i>0)assertTrue(y<=previous+1);
                if(i>=1010)assertTrue(y>100);
                previous=y;
            }
        }
        assertEquals(200,TrailRelief.snow(200,500,.29,1,1));
        assertTrue(TrailRelief.snow(200,500,.68,-1,-1)>500);
    }
    @Test void pathsAvoidCliffsAndMarshes() {
        int count=0;
        for(int x=-128;x<128;x++)for(int z=-128;z<128;z++) {
            assertFalse(TrailRelief.footpath(52,x,z,.8,.2,0));
            assertFalse(TrailRelief.footpath(52,x,z,.12,.9,0));
            if(TrailRelief.footpath(52,x,z,.12,.2,0))count++;
        }
        assertTrue(count>100 && count<4000);
    }
}
