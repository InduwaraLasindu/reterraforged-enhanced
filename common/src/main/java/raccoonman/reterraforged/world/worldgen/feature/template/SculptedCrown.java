package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.*;
import static java.lang.Math.*;

/** Authored habit curves, sampled into the same local coordinate format as the imported library.
 * X,Z range -15..15, Y range 0..40. Species palettes are bound only at placement. */
public final class SculptedCrown {
    public enum Style { BIRCH, BROAD, TROPICAL, WILLOW, WISTERIA }
    public static final int VARIANTS=40;
    private static final int[] H={3,6,10,15,21,29}, R={2,4,6,8,11,14};
    private final int height,radius;
    private final Style style;
    private final SplittableRandom rng;
    private final Map<Integer,Integer> grid=new LinkedHashMap<>();
    private final int[] top=new int[1024];
    private static final int[] ADJ={1,-1,32,-32,1024,-1024};
    private record P(int x,int y,int z) {
        int key(){return (x+15)+32*(z+15)+1024*y;}
        P shift(double a,double b,double c){return new P(x+(int)round(a),y+(int)round(b),z+(int)round(c));}
    }
    public static int[] grow(Style style,int band,int variant) {
        return new SculptedCrown(style,band,variant).create(band,variant);
    }
    private SculptedCrown(Style s,int b,int v) {
        style=s;
        rng=new SplittableRandom(903733L + 700003L*s.ordinal()+10813L*b+v);
        height=H[b]+(b<2?0:rng.nextInt(-1,2));
        radius=R[b];
    }
    private boolean inside(P p){return abs(p.x)<=radius && abs(p.z)<=radius && p.y>=0 && p.y<=40;}
    private void wood(P p,int role) {
        if(inside(p))grid.put(p.key(),role);
    }
    // Face-connected stair steps. Branch tips are never a floating diagonal voxel.
    private void limb(P a,P b) {
        int n=max(1,max(abs(b.y-a.y),max(abs(b.x-a.x),abs(b.z-a.z))));
        P last=a;
        for(int i=1;i<=n;i++){
            double u=i/(double)n;
            P p=a.shift((b.x-a.x)*u,(b.y-a.y)*u,(b.z-a.z)*u);
            if(last.y!=p.y)wood(new P(last.x,p.y,last.z),10);
            if(last.x!=p.x)wood(new P(p.x,p.y,last.z),9);
            if(last.z!=p.z)wood(p,11);
            last=p;
        }
    }
    private void clump(P p,double r,double depth) {
        double spread=r*rng.nextDouble(.82,1.16);
        int n=(int)ceil(max(depth,max(spread,r)));
        for(int i=-n;i<=n;i++)for(int k=-n;k<=n;k++)for(int j=-n;j<=n;j++) {
            P q=p.shift(i,j,k);
            if(q.y<1||!inside(q))continue;
            double d=i*i/(r*r)+k*k/(spread*spread)+j*j/(depth*depth);
            if(d<rng.nextDouble(.78,1.25))grid.putIfAbsent(q.key(),-1);
        }
    }
    private int[] create(int band,int variant) {
        boolean white=style==Style.BIRCH, weep=style==Style.WILLOW, bloom=style==Style.WISTERIA;
        boolean vine=style==Style.TROPICAL, giant=band>=4, slender=white && variant%3==0;
        double a=rng.nextDouble(0,2*PI);
        double r=radius*(slender?.70:1);
        double mass=band<2?1.45: min(3.75,1.35+r*.195);
        int cap=height-(int)ceil(mass*.7);
        int fork=max(1,(int)(cap*(slender?.51:white?.22:weep?.26:vine?.47:bloom?.33:.38)));
        P foot=new P(0,0,0);
        P crotch=foot.shift(cos(a)*band*.32,fork,sin(a)*band*.32);
        P apex=crotch.shift(-cos(a)*band*.31,cap-fork,-sin(a)*band*.31);
        wood(foot,10);
        limb(foot,crotch);
        limb(crotch,apex);
        if(band>=2 && !slender){
            int count=giant?4:2;
            for(int k=0;k<count;k++){
                double angle=a+2*PI*k/count;
                P ankle=foot.shift(cos(angle),0,sin(angle));
                wood(ankle,10);
                limb(ankle,crotch.shift(0,giant?0:-max(0,fork-2),0));
                if((vine||weep) && giant){
                    P end=foot.shift(2.4*cos(angle),0,2.4*sin(angle));
                    limb(end,ankle.shift(0,1,0));
                }
            }
        }
        if(band==0) {
            clump(apex,1.65,1.28);
            clump(apex.shift(cos(a),-1,sin(a)),1.2,1.05);
        } else {
            int arms=(white?3:4)+band+rng.nextInt(2);
            for(int k=0;k<arms;k++){
                double theta=a+k*2.39996+rng.nextDouble(-.24,.24);
                double dx=cos(theta),dz=sin(theta);
                double t=(k+.3)/arms;
                boolean lower=!weep&&!bloom&&(!white||slender)&&k<arms/3;
                int start=white?fork:fork+(int)((cap-fork)*.63*t);
                P base=crotch.shift(0,start-fork,0);
                if(!white)limb(crotch,base);
                double reach=(r-.72*mass)*rng.nextDouble(.79,1.07)*(lower?.87:1);
                int tipY=lower?max(start+1,(int)(height*(.46+t*.61))):
                    max(start+1,cap-(int)(rng.nextDouble(.01,weep?.25:.145)*height));
                P tip=new P((int)round(dx*reach),tipY,(int)round(dz*reach));
                P elbow=base.shift(dx*reach*.52,(tipY-start)*(white?.46:weep?.86:.29),dz*reach*.52);
                limb(base,elbow);limb(elbow,tip);
                double size=mass*(lower?.68:1);
                clump(tip,size,size*(white?.88:.73));
                if(band>=2) {
                    P spray=tip.shift(-dz*size*.78,rng.nextInt(-1,2),dx*size*.78);
                    clump(spray,size*.74,size*.72);
                    if(!lower)clump(tip.shift(-dx*size*.54,1,-dz*size*.54),size*.88,size*.75);
                }
            }
            clump(apex,mass*1.11,mass*.91);
            clump(apex.shift(-sin(a)*mass,.2,cos(a)*mass),mass*.83,mass*.71);
        }
        // Keep the authored foliage within the game's six face steps of real wood.
        var queue=new ArrayDeque<Integer>();
        for(var e:grid.entrySet())if(e.getValue()>=9)queue.add(e.getKey());
        for(int d=1;d<=6;d++){
            for(int i=queue.size();i>0;i--){
                int p=queue.remove();
                for(int offset:ADJ)if(grid.replace(p+offset,-1,d+2))queue.add(p+offset);
            }
        }
        grid.values().removeIf(v->v==-1);
        // Fringe follows the lower envelope. Cluster long curtains instead of a uniform skirt.
        int[] low=new int[1024];Arrays.fill(low,99);
        grid.forEach((p,c)->{int j=p&1023;low[j]=min(low[j],p>>10);top[j]=max(top[j],p>>10);});
        for(int j=0;j<1024;j++){
            int x=(j&31)-15,z=(j>>5)-15,y=low[j];
            if(y<3||y==99||hypot(x,z)<radius*.29)continue;
            int p=j+1024*y;
            if(grid.get(p)>=9)continue;
            if(bloom){
                double side=sin(x*.69+z*.35+a);
                for(int i=y;i<=top[j];i++){
                    int key=j+i*1024;
                    if(grid.getOrDefault(key,99)>8)continue;
                    double t=(i-y)/(1.+top[j]-y);
                    // Retain live cherry leaves next to wood. The outer bracts are ornamental.
                    if(grid.get(key)>=5)grid.put(key,t>.65?29:t>.34?28:side>0?27:26);
                }
                if(rng.nextDouble()<.35) {
                    int n=min(y-2,rng.nextInt(1,2+band));
                    for(int i=1;i<=n;i++)grid.put(p-i*1024,i==n?31:30);
                }
            } else if((weep||vine)&&rng.nextDouble()<(weep?.61:.17)){
                int side=rng.nextInt(4),start=p+ADJ[side];
                int length=min(y-1,2+rng.nextInt(max(1,(int)(height*(weep?.56:.35)))));
                if(abs((start&31)-15)>radius||abs(((start>>5)&31)-15)>radius)continue;
                for(int i=0;i<length;i++){
                    int q=start-i*1024;
                    if(grid.putIfAbsent(q,15+(side^1))!=null)break;
                }
            }
        }
        if((white||style==Style.BROAD)&&band>=2){
            // A few short twigs span a gap from real branch wood to a leaf cluster.
            int twigs=0;
            for(int p:new ArrayList<>(grid.keySet())){
                if(twigs>=band+1)break;
                if((p>>10)<fork||grid.get(p)<9||grid.get(p)>11)continue;
                for(int i=0;i<4;i++){
                    int k=p+ADJ[i],end=k+ADJ[i];
                    if(grid.containsKey(k)||grid.getOrDefault(end,99)>8)continue;
                    if(((k&31)-15)>radius||abs(((k>>5)&31)-15)>radius||abs((k&31)-15)>radius)continue;
                    grid.put(k,i<2?32:33);twigs++;break;
                }
            }
        }
        return grid.entrySet().stream().mapToInt(e->e.getKey()|(e.getValue()<<16)).toArray();
    }
}
