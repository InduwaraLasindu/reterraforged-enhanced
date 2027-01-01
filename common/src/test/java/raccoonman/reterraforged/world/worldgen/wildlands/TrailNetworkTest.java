package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.*;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.TrailNetwork.SIDE;
import org.junit.jupiter.api.Test;

class TrailNetworkTest {
    static final TrailNetwork.Ground PLAIN=(x,z)->100;
    private int signature(TrailNetwork.Plan p) {
        int n=1;
        for(int z=p.z;z<p.z+SIDE;z++)for(int x=p.x;x<p.x+SIDE;x++)
            if(p.path(x,z))n=n*31+31*x+z;
        return n;
    }
    @Test void boundariesAgree() {
        var net=new TrailNetwork(14);
        for(int i=-4;i<=4;i++)for(int j=-4;j<=4;j++) {
            int x=i*SIDE,z=j*SIDE;
            var p=net.at(x,z,PLAIN);
            assertEquals(4,p.links());
            var east=net.at(x+SIDE,z,PLAIN);
            var south=net.at(x,z+SIDE,PLAIN);
            assertEquals(p.pass(1),east.pass(3));
            assertEquals(p.pass(2),south.pass(0));
            assertTrue(p.path(x+SIDE-1,z+p.pass(1)) && east.path(x+SIDE,z+p.pass(1)));
            assertTrue(p.path(x+p.pass(2),z+SIDE-1) && south.path(x+p.pass(2),z+SIDE));
        }
    }
    @Test void routeGoesThroughSaddleAndRemainsWalkableInPlan() {
        var plan=new TrailNetwork(64).at(0,0,(x,z)->x==48 && z!=144?170:100);
        assertEquals(4,plan.links());
        assertTrue(plan.path(48,144));
        for(int z=0;z<SIDE;z++)if(Math.abs(z-144)>2)assertFalse(plan.path(48,z));
        var seen=new BitSet();
        var queue=new ArrayDeque<Integer>();
        queue.add(plan.pass(0));
        while(!queue.isEmpty()){
            int id=queue.remove();
            if(id<0||id>=SIDE*SIDE||seen.get(id)||!plan.path(id%SIDE,id/SIDE))continue;
            seen.set(id);
            if(id%SIDE>0)queue.add(id-1);
            if(id%SIDE<SIDE-1)queue.add(id+1);
            queue.add(id+SIDE);queue.add(id-SIDE);
        }
        for(int z=0;z<SIDE;z++)for(int x=0;x<SIDE;x++)
            if(plan.path(x,z))assertTrue(seen.get(z*SIDE+x) && plan.reserved(x,z));
    }
    @Test void coastalDeadEndsAreNotPublished() {
        var net=new TrailNetwork(92);
        TrailNetwork.Ground coast=(x,z)->x<=SIDE?88:Integer.MIN_VALUE;
        var a=net.at(0,0,coast);
        var b=net.at(SIDE,0,coast);
        assertEquals(-1,a.pass(1));
        assertEquals(-1,b.pass(3));
        assertEquals(3,a.links());
        assertEquals(0,b.links());
    }
    @Test void oceanAndRebuilds() {
        assertEquals(0,new TrailNetwork(87).at(0,0,(x,z)->Integer.MIN_VALUE).links());
        var net=new TrailNetwork(71);
        int[] expected=IntStream.range(-64,64).map(i->signature(net.at(i*SIDE,0,PLAIN))).toArray();
        int[] actual=IntStream.range(-64,64).parallel().map(i->signature(net.at(i*SIDE,0,PLAIN))).toArray();
        assertArrayEquals(expected,actual);
    }

    @Test void revisionNineBendsStayConnected() {
        int longest=0;
        for(int seed=0;seed<128;seed++){
            var net=new TrailNetwork(seed,true);
            var p=net.at(-SIDE,0,PLAIN);
            var east=net.at(0,0,PLAIN);
            assertEquals(4,p.links());
            assertEquals(p.pass(1),east.pass(3));
            assertTrue(p.path(-1,p.pass(1)) && east.path(0,p.pass(1)));
            var seen=new BitSet();
            var queue=new ArrayDeque<Integer>();
            queue.add(p.pass(0));
            while(!queue.isEmpty()) {
                int k=queue.remove();
                if(k<0||k>=SIDE*SIDE||seen.get(k)||!p.path(k%SIDE-SIDE,k/SIDE))continue;
                seen.set(k);
                if(k%SIDE>0)queue.add(k-1);
                if(k%SIDE<SIDE-1)queue.add(k+1);
                queue.add(k+SIDE);
                queue.add(k-SIDE);
            }
            for(int z=0;z<SIDE;z++){
                int row=0,col=0;
                for(int x=0;x<SIDE;x++) {
                    if(p.path(x-SIDE,z))assertTrue(seen.get(z*SIDE+x),"disconnected seed "+seed);
                    row=p.path(x-SIDE,z)?row+1:0;
                    col=p.path(z-SIDE,x)?col+1:0;
                    longest=Math.max(longest,Math.max(row,col));
                }
            }
        }
        assertTrue(longest<40,"longest axis run "+longest);
        var saddle=new TrailNetwork(64,true).at(0,0,(x,z)->x==48 && z!=144?170:100);
        assertTrue(saddle.path(48,144));
        for(int z=0;z<SIDE;z++)if(Math.abs(z-144)>2)assertFalse(saddle.path(48,z));
    }
}
