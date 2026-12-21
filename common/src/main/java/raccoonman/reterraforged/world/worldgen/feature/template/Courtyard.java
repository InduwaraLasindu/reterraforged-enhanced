package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.Arrays;
import java.util.Comparator;
import java.util.PriorityQueue;

/** All coordinates are interior to one preflighted compound, in its local orientation.
 * Yard path graph connects the front step to the work area, a garden/store and the approach.
 * No terrain writes or chunk loads while planning. */
final class Courtyard {
    record Step(int index,int cost) {}
    enum Zone { WORK, GARDEN, STORE, NONE }
    final int[] wear=new int[256];
    final Zone[] uses=new Zone[256];
    final int[] grades=new int[256];
    static int key(int u,int v){return u+v*16;}

    static Courtyard plan(int[][] ground,int top,boolean dry,boolean cold,boolean ruined) {
        var yard=new Courtyard();
        Arrays.fill(yard.uses,Zone.NONE);
        int home=key(6,10);
        int[] dist=new int[256],prev=new int[256];
        Arrays.fill(dist,Integer.MAX_VALUE);
        Arrays.fill(prev,-1);
        int garden=-1,work=-1,front=-1;
        var open=new PriorityQueue<>(Comparator.comparingInt(Step::cost).thenComparingInt(Step::index));
        dist[home]=0;
        open.offer(new Step(home,0));
        for(int v=10;v<=14;v++) for(int u=1;u<=14;u++){
            yard.grades[key(u,v)]=v==10?top:Math.max(ground[u][v],top-1);
        }
        while(!open.isEmpty()){
            Step step=open.remove();
            int p=step.index;
            if(step.cost!=dist[p])continue;
            int u=p%16,v=p/16;
            if(front<0 && v==14 && ground[u][v]>=top-1)front=p;
            // Work on bare, firm high ground. Give a sheltered low corner to a small garden.
            if(work<0 && u>=11 && v>=12 && v<=13 && ground[u][v]==top)work=p;
            if(garden<0 && u<=3 && v>=12 && v<=13 && ground[u][v]>=top-1)garden=p;
            for(int delta:new int[]{-1,1,16,-16}){
                int n=p+delta, x=n%16,z=n/16;
                if(x<1||x>14||z<11||z>14)continue;
                int rise=Math.abs(yard.grades[n]-yard.grades[p]);
                int cost=step.cost+10+rise*14+(yard.grades[n]-ground[x][z])*20;
                if(prev[p]>=0 && p-prev[p]!=delta)cost+=3;
                if(cost>=dist[n])continue;
                dist[n]=cost; prev[n]=p; open.offer(new Step(n,cost));
            }
        }
        if(front<0)return null;
        if(work<0)work=key(12,12);
        if(garden<0)garden=key(3,12);
        for(int target:new int[]{front,work,garden}){
            for(int p=target;p!=home;p=prev[p])yard.wear[p]++;
        }
        // Never block an approach, even if its cheapest route crosses a proposed work station.
        if(!ruined) {
            if(yard.wear[work]==1)yard.uses[work]=Zone.WORK;
            if(yard.wear[garden]==1)yard.uses[garden]=dry||cold?Zone.STORE:Zone.GARDEN;
        }
        return yard;
    }
}
