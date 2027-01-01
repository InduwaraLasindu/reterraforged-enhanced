package raccoonman.reterraforged.world.worldgen.wildlands;

import java.util.*;
import java.util.concurrent.atomic.AtomicReferenceArray;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** One immutable plan per 12x12 chunk square. Only the ground sampler is consulted.
 * Adjacent plans choose their pass from exactly the same ordered boundary samples. */
public final class TrailNetwork {
    public static final int SIDE=192;
    private static final int STEP=8, N=SIDE/STEP+1, COUNT=N*N;
    private final AtomicReferenceArray<Plan> cache=new AtomicReferenceArray<>(256);
    private final AtomicReferenceArray<Draft> drafts=new AtomicReferenceArray<>(256);
    private final long seed;
    private static final class Draft {
        final int x,z;
        final int[] passes={-1,-1,-1,-1};
        final int[][] paths=new int[4][];
        final BitSet flexible=new BitSet(COUNT);
        Draft(int x,int z){this.x=x;this.z=z;}
    }
    private static int index(int x,int z) {
        return (Math.floorDiv(x,SIDE)&15) | ((Math.floorDiv(z,SIDE)&15)<<4);
    }
    private Draft draft(int x,int z,Ground ground) {
        int i=index(x,z);
        Draft d=drafts.get(i);
        if(d!=null && d.x==x && d.z==z)return d;
        d=build(x,z,ground);
        drafts.set(i,d);
        return d;
    }
    private final boolean meander;
    public TrailNetwork(long seed) { this(seed,false); }
    TrailNetwork(long seed,boolean meander) {
        this.seed=seed;
        this.meander=meander;
    }

    @FunctionalInterface public interface Ground {
        // MIN_VALUE denotes a lake, channel, ocean or unsafe volcanic area.
        int elevation(int x,int z);
    }
    public static final class Plan {
        public final int x,z;
        private final BitSet tread=new BitSet(SIDE*SIDE);
        private final BitSet margin=new BitSet(SIDE*SIDE);
        private final int[] passes={-1,-1,-1,-1};
        private int links;
        private Plan(int x,int z) {this.x=x;this.z=z;}
        public int links(){return links;}
        public int pass(int side){return passes[side];}
        public boolean path(int px,int pz){return contains(tread,px,pz);}
        public boolean reserved(int px,int pz){return contains(margin,px,pz);}
        private boolean contains(BitSet bits,int px,int pz) {
            int u=px-x,v=pz-z;
            return u>=0 && v>=0 && u<SIDE && v<SIDE && bits.get(v*SIDE+u);
        }
        private void trace(int[] path,BitSet flexible,long seed,boolean meander) {
            // Ease bends only on open ground. Steep saddles and the shared gates are fixed.
            double[] us=new double[path.length],vs=new double[path.length];
            for(int i=0;i<path.length;i++) {
                int p=path[i],u=p%N*STEP,v=p/N*STEP;
                us[i]=u;
                vs[i]=v;
                if(!flexible.get(p))continue;
                double freedom=ramp(0,24,Math.min(Math.min(u,v),Math.min(SIDE-u,SIDE-v)));
                if(meander) {
                    // Shorter secondary bends only inside the surveyed 3x3 clearance.
                    // A shared gate or a narrow saddle cannot move.
                    double free=ramp(0,16,Math.min(Math.min(u,v),Math.min(SIDE-u,SIDE-v)));
                    us[i]+=free*(2.7*noise(seed+633,x+u,z+v,22)+3.7*Math.sin((z+v)*.17+2.6*noise(seed+637,x+u,z+v,44)));
                    vs[i]+=free*(2.7*noise(seed+635,x+u,z+v,22)+3.7*Math.sin((x+u)*.19+2.6*noise(seed+639,x+u,z+v,42)));
                    continue;
                }
                us[i]+=freedom*5.5*noise(seed+633,x+u,z+v,19);
                vs[i]+=freedom*5.5*noise(seed+635,x+u,z+v,19);
            }
            double lastX=us[0],lastZ=vs[0];
            for(int i=1;i<path.length;i++){
                boolean turn=flexible.get(path[i]) && i+1<path.length;
                double endX=turn?(us[i]+us[i+1])*.5:us[i];
                double endZ=turn?(vs[i]+vs[i+1])*.5:vs[i];
                int steps=(int)Math.ceil(2*Math.max(Math.hypot(us[i]-lastX,vs[i]-lastZ),
                        Math.hypot(us[i]-endX,vs[i]-endZ)))+1;
                for(int k=0;k<=steps;k++) {
                    double t=k/(double)steps,f=1-t;
                    int u=(int)Math.round(f*f*lastX+2*f*t*us[i]+t*t*endX);
                    int v=(int)Math.round(f*f*lastZ+2*f*t*vs[i]+t*t*endZ);
                    stamp(u,v,seed);
                }
                lastX=endX;lastZ=endZ;
            }
        }
        private void stamp(int u,int v,long seed) {
            double width=unit(seed+19,x+u,z+v);
            for(int j=-2;j<=2;j++)for(int k=-2;k<=2;k++) {
                int xx=u+k,zz=v+j;
                if(xx<0||zz<0||xx>=SIDE||zz>=SIDE)continue;
                int p=zz*SIDE+xx;
                margin.set(p);
                if(j*j+k*k<=1 && (j==0 && k==0 || j<0 || k<0 || width>.64))tread.set(p);
            }
        }
    }
    public Plan at(int x,int z,Ground ground) {
        int ox=Math.floorDiv(x,SIDE)*SIDE,oz=Math.floorDiv(z,SIDE)*SIDE;
        int index=index(ox,oz);
        Plan old=cache.get(index);
        if(old!=null && old.x==ox && old.z==oz)return old;
        Plan plan=new Plan(ox,oz);
        Draft d=draft(ox,oz,ground);
        // Confirm both approaches before committing a crossing. Drafts do not
        // request adjacent drafts, so the dependency stops one region away.
        for(int side=0;side<4;side++){
            int[] path=d.paths[side];
            if(path==null)continue;
            int x2=ox+(side==1?SIDE:side==3?-SIDE:0);
            int z2=oz+(side==0?-SIDE:side==2?SIDE:0);
            Draft neighbour=draft(x2,z2,ground);
            if(neighbour.paths[side^2]==null || neighbour.passes[side^2]!=d.passes[side])continue;
            plan.passes[side]=d.passes[side];
            plan.links++;
            plan.trace(path,d.flexible,seed,meander);
        }
        cache.set(index,plan);
        return plan;
    }
    private record Visit(int id,double cost) implements Comparable<Visit> {
        public int compareTo(Visit b) {
            int order=Double.compare(cost,b.cost);
            return order==0?Integer.compare(id,b.id):order;
        }
    }
    private static int edge(int face,int k) {
        return switch(face) {case 0 -> k; case 1 -> k*N+N-1; case 2 -> COUNT-N+k; default -> k*N;};
    }
    private Draft build(int ox,int oz,Ground ground) {
        Draft out=new Draft(ox,oz);
        int[] heights=new int[COUNT];
        int root=-1;
        double best=Double.POSITIVE_INFINITY;
        for(int i=0;i<COUNT;i++) {
            int u=i%N,v=i/N,x=ox+u*STEP,z=oz+v*STEP;
            heights[i]=ground.elevation(x,z);
            if(heights[i]==Integer.MIN_VALUE || u<4||v<4||u>=N-4||v>=N-4)continue;
            double score=Math.hypot(u-N/2,v-N/2)+4*unit(seed,x,z);
            if(score<best){best=score;root=i;}
        }
        for(int face=0;face<4;face++) {
            best=Double.POSITIVE_INFINITY;
            for(int k=4;k<N-4;k++) {
                int p=edge(face,k),h=heights[p];
                if(h==Integer.MIN_VALUE)continue;
                int left=heights[edge(face,k-1)],right=heights[edge(face,k+1)];
                if(left==Integer.MIN_VALUE||right==Integer.MIN_VALUE)continue;
                double score=Math.abs(left-h)+Math.abs(right-h)+6*unit(seed+5,ox+p%N*STEP,oz+p/N*STEP);
                if(score<best){best=score;out.passes[face]=k*STEP;}
            }
        }
        if(root<0)return out;
        // Prefer a longer traverse around a ridge to a short climb straight up it.
        double[] cost=new double[COUNT];
        Arrays.fill(cost,Double.POSITIVE_INFINITY);
        int[] previous=new int[COUNT];
        Arrays.fill(previous,-1);
        var queue=new PriorityQueue<Visit>();
        cost[root]=0;
        queue.add(new Visit(root,0));
        while(!queue.isEmpty()) {
            Visit at=queue.poll();
            int p=at.id,u=p%N,v=p/N;
            if(at.cost>cost[p]||u==0||v==0||u==N-1||v==N-1)continue;
            for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
                if(dx==0&&dz==0)continue;
                int q=p+dz*N+dx;
                if(heights[q]==Integer.MIN_VALUE)continue;
                boolean diagonal=dx*dz!=0;
                if(diagonal && (Math.abs((long)heights[p+dx]-heights[p])>5 || Math.abs((long)heights[p+dz*N]-heights[p])>5
                        || heights[p+dx]==Integer.MIN_VALUE||heights[p+dz*N]==Integer.MIN_VALUE
                        ||u+dx==0||u+dx==N-1||v+dz==0||v+dz==N-1))continue;
                int climb=Math.abs(heights[q]-heights[p]);
                if(climb>(diagonal?5:4))continue;
                double next=at.cost+(diagonal?1.4142:1)+.23*climb*climb
                    +.52*unit(seed+17,ox+q%N*STEP,oz+q/N*STEP);
                if(next>=cost[q])continue;
                cost[q]=next;
                previous[q]=p;
                queue.add(new Visit(q,next));
            }
        }
        for(int face=0;face<4;face++) {
            if(out.passes[face]<0)continue;
            int p=edge(face,out.passes[face]/STEP);
            if(previous[p]<0)continue;
            int length=1;
            for(int k=p;k!=root;k=previous[k])length++;
            int[] path=out.paths[face]=new int[length];
            for(int i=0;i<length;i++){
                path[i]=p;
                if(i>0){
                    boolean open=true;
                    for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++)
                        if(Math.abs((long)heights[p+dz*N+dx]-heights[p])>4)open=false;
                    if(open)out.flexible.set(p);
                }
                p=previous[p];
            }
        }
        return out;
    }
}
