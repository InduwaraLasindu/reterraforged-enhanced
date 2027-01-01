package raccoonman.reterraforged.world.worldgen.wildlands;

import java.nio.file.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class DrainagePlanTest {
    @TempDir Path root;
    private Hillslope make(int scale,int quality,int offset) {
        return new Hillslope(174381,(x,z)->80+15*Math.sin(.03*x)+.01*z+offset,scale,quality,.65);
    }

    @Test void reloadOrderAndDistantExtension() throws Exception {
        for(int scale:new int[]{1,5,10})for(int quality=1;quality<=3;quality++) {
            Path dir=root.resolve(scale+"-"+quality);
            var reference=make(scale,quality,0);
            var plan=new DrainagePlan(dir,reference);
            plan.prepare(0,0,n->assertTrue(n>=0 && n<=64));
            var fresh=make(scale,quality,0);
            fresh.plan=new DrainagePlan(dir,fresh);
            assertNotNull(fresh.plan.lookup(-1,0));
            assertNull(fresh.plan.lookup(127,-128));
            try(var pool=Executors.newFixedThreadPool(3)) {
                var checks=new java.util.ArrayList<Callable<Void>>();
                for(int i=18;i>=-18;i--) {
                    int x=i;
                    checks.add(()->{
                        for(int z=18;z>=-18;z--)
                            assertEquals(reference.node(x,z),fresh.node(x,z));
                        return null;
                    });
                }
                for(var result:pool.invokeAll(checks))result.get();
            }
            // Reload the original area after evicting direct-mapped cache slots.
            for(int i=0;i<130;i++)fresh.node(i*128,i*-128);
            assertEquals(reference.node(0,0),fresh.node(0,0));
        }
    }

    @Test void interruptedWriteResumesAndRejectsStaleInputs() throws Exception {
        var plan=new DrainagePlan(root,make(3,2,0));
        assertThrows(CancellationException.class,()->plan.prepare(0,0,n->{
            if(n==18)throw new CancellationException();
        }));
        try(var files=Files.list(root)){assertEquals(1,files.count());}
        new DrainagePlan(root,make(3,2,0)).prepare(0,0,n->{});
        try(var files=Files.list(root)){assertEquals(4,files.count());}
        assertNull(new DrainagePlan(root,make(3,2,1)).lookup(0,0));
        var file=root.resolve("0_0.bin");
        byte[] bytes=Files.readAllBytes(file);
        bytes[55]^=1;
        Files.write(file,bytes);
        assertNull(new DrainagePlan(root,make(3,2,0)).lookup(0,0));
        Files.write(file,new byte[7]);
        assertNull(new DrainagePlan(root,make(3,2,0)).lookup(0,0));
        new DrainagePlan(root,make(3,2,0)).prepare(0,0,n->{});
        assertNotNull(new DrainagePlan(root,make(3,2,0)).lookup(0,0));
    }

    @Test void everyOutletStrictlyDescendsOrIsASink() {
        for(int seed=0;seed<32;seed++) {
            int s=seed;
            var slope=new Hillslope(s,(x,z)->90+Field.noise(s,x,z,200)*30,3,3,.65);
            for(int z=-18;z<18;z++)for(int x=-18;x<18;x++) {
                int dir=slope.direction(x,z);
                double h=slope.height(x,z);
                if(dir!=4)assertTrue(h>slope.height(x+dir%3-1,z+dir/3-1));
                else for(int i=0;i<9;i++)assertTrue(h<=slope.height(x+i%3-1,z+i/3-1));
            }
        }
    }

    @Test void overlappingPreviewsShareTheLastDiskSlot() throws Exception {
        for(int i=0;i<4095;i++)Files.createFile(root.resolve(i+"_90.bin"));
        var left=make(3,2,0);
        var right=make(3,2,0);
        var a=new DrainagePlan(root,left);
        var b=new DrainagePlan(root,right);
        var start=new CyclicBarrier(2);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var first=pool.submit(()->{start.await(); a.prepare(0,0,n->{}); return true;});
            var second=pool.submit(()->{start.await(); b.prepare(16*right.pitch,0,n->{}); return true;});
            first.get(30,TimeUnit.SECONDS);
            second.get(30,TimeUnit.SECONDS);
        }
        try(var files=Files.list(root)){assertEquals(4096,files.count());}
        var reference=make(3,2,0);
        var reload=new DrainagePlan(root,make(3,2,0));
        int persisted=0;
        for(int z=-16;z<16;z++)for(int x=-16;x<32;x++) {
            var expected=reference.node(x,z);
            if(x<16)assertEquals(expected,a.lookup(x,z));
            if(x>=0)assertEquals(expected,b.lookup(x,z));
            var cached=reload.lookup(x,z);
            if(cached!=null) {
                persisted++;
                assertEquals(expected,cached);
            }
        }
        assertEquals(256,persisted);
    }

    @Test void forwardRainMatchesRecursiveUpstreamFlow() {
        // Push each source downstream, independently of the solver's upstream traversal.
        for(int quality=1;quality<=3;quality++) {
            var h=make(3,quality,0);
            double[][] expected=new double[16][16];
            for(int i=-8-h.steps;i<8+h.steps;i++)for(int j=-8-h.steps;j<8+h.steps;j++) {
                int x=i,z=j;
                double lee=Math.tanh((.62*h.height(i-2,j)+.38*h.height(i-5,j-1)-h.height(i,j))/(2.4*h.pitch));
                double rain=Math.clamp(.5+.32*Field.noise(174381-538,i*h.pitch,j*h.pitch,617)
                    -.30*lee+.13*Hillslope.hardness(174381,i*h.pitch,j*h.pitch),.04,1);
                for(int n=0;n<=h.steps;n++) {
                    if(x>=-8 && x<8 && z>=-8 && z<8)expected[z+8][x+8]+=rain;
                    int best=4;
                    double grade=0;
                    for(int dir=0;dir<9;dir++) {
                        if(dir==4)continue;
                        int dx=dir%3-1,dz=dir/3-1;
                        double g=(h.height(x,z)-h.height(x+dx,z+dz))/Math.hypot(dx,dz);
                        if(g>grade){best=dir; grade=g;}
                    }
                    assertEquals(best,h.direction(x,z));
                    if(best==4)break;
                    x+=best%3-1;
                    z+=best/3-1;
                    rain*=.92;
                }
            }
            for(int z=0;z<16;z++)for(int x=0;x<16;x++)
                assertEquals(expected[z][x],h.node(x-8,z-8).flow(),1e-10);
        }
    }
}
