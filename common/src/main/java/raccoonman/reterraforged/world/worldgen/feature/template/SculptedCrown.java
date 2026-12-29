package raccoonman.reterraforged.world.worldgen.feature.template;

import java.util.*;
import static java.lang.Math.*;

/** Authored habit curves, sampled into the same local coordinate format as the imported library.
 * X,Z range -15..15, Y range 0..40. Species palettes are bound only at placement. */
public final class SculptedCrown {
    public enum Style { BIRCH, BROAD, TROPICAL, WILLOW, WISTERIA,
        RACEME, BLOSSOM, WIDE, SCRUB, STILT, BAMBOO, JOSHUA, TABLE, BOTTLE, PALM, CONIFER, COLUMN, REDWOOD }
    public static final int VARIANTS=48;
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
        return grow(style,band,variant,"");
    }
    public static int[] grow(Style style,int band,int variant,String wood) {
        if (band<0 || band>=H.length || variant<0 || variant>=VARIANTS) throw new IllegalArgumentException();
        long salt = wood.startsWith("minecraft:") ? 0 : (long)wood.hashCode()*0x9E3779B97F4A7C15L;
        return new SculptedCrown(style,band,variant,salt).create(band,variant);
    }
    private SculptedCrown(Style s,int b,int v,long salt) {
        style=s;
        rng=new SplittableRandom(903733L + salt + 700003L*s.ordinal()+10813L*b+v);
        height=switch (s) {
            case BAMBOO, JOSHUA, SCRUB -> 4 + b*(s==Style.BAMBOO?3:2) + rng.nextInt(3);
            case PALM -> 5 + b*4 + rng.nextInt(3);
            case REDWOOD -> 4 + b*6 + rng.nextInt(4);
            default -> H[b]+(b<2?0:rng.nextInt(-1,2));
        };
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
    // Resolve against the registered pair's family. Never guess a new block from a biome name.
    public static Style style(String log, String family) {
        return switch (log.substring(log.indexOf(':') + 1)) {
            case "wisteria_log" -> Style.RACEME;
            case "cherry_log" -> Style.WISTERIA;
            case "bamboo_log" -> Style.BAMBOO;
            case "joshua_log" -> Style.JOSHUA;
            case "mangrove_log" -> Style.STILT;
            case "pale_oak_log" -> Style.WIDE;
            case "white_mangrove_log" -> Style.STILT;
            case "socotra_log" -> Style.TABLE;
            case "sakura_log", "magnolia_log", "jacaranda_log" -> Style.BLOSSOM;
            case "sugi_log", "cypress_log" -> Style.COLUMN;
            case "holly_log", "olive_log", "saxaul_log", "small_oak_log" -> Style.SCRUB;
            default -> switch (family) {
                case "SLENDER" -> Style.BIRCH;
                case "WILLOW" -> Style.WILLOW;
                case "PALM" -> Style.PALM;
                case "BAOBAB" -> Style.BOTTLE;
                case "SAVANNA" -> Style.TABLE;
                case "CONIFER" -> Style.CONIFER;
                case "REDWOOD" -> Style.REDWOOD;
                case "TROPICAL" -> Style.TROPICAL;
                case "WIDE" -> Style.WIDE;
                case "BLOSSOM" -> Style.BLOSSOM;
                case "ROUND" -> Style.BROAD;
                default -> throw new IllegalArgumentException(family);
            };
        };
    }

    /** Trails grows a scaffold first. Only the tips carry foliage, leaving windows between boughs. */
    public static int[] trail(Style style, int band, int variant, String wood) {
        if (band < 0 || band >= H.length || variant < 0 || variant >= VARIANTS) throw new IllegalArgumentException();
        var tree = new SculptedCrown(style, band, variant, 0x9E3779B97F4A7C15L * wood.hashCode() + 87031);
        double bearing = tree.rng.nextDouble(2 * PI);
        switch (style) {
            case BAMBOO -> tree.canes(band, bearing);
            case PALM -> tree.palm(band, bearing);
            case COLUMN, REDWOOD, CONIFER -> tree.spire(band, bearing,true);
            case JOSHUA -> tree.dry(band,bearing);
            default -> tree.forked(band, bearing, variant);
        }
        return tree.finish(band, bearing, false, style == Style.WILLOW, false, style == Style.TROPICAL,true);
    }

    // Fork height, lateral reach, crown depth, lean and missing sector in radians.
    // Profiles describe an architecture, independent of species, age and rotation.
    private record Form(double fork,double reach,double depth,double lean,double gap) {}
    // Each bough is a clock direction (a..l), start height and terminal height
    // in tenths. Separate leaders leave light wells through the crown.
    private static final String[] BOUGHS={
        "a29 g37 d56 k58 e79",       // twin leader
        "j26 a38 d48 g57 l69 b79",   // orchard
        "b38 l46 c57 a69",           // leeward
        "a25 f27 i48 c58 g79",       // low fork
        "k48 c59 h69 b79",           // raised canopy
        "a36 d37 g36 j37 b69 h69",   // pollard
        "e28 f47 j59 b67",           // split saddle
        "i26 k37 a48 c59 e68",       // crescent
        "b37 f38 k39 h58 d68",       // vase
        "a24 h37 e49 k57 c79",       // veteran
        "j39 b49 d57 i68",           // narrow cleft
        "a28 e27 i28 c59 g59 k59",   // cathedral
        "j25 a36 c47 l58 b69",       // prevailing wind
        "c38 h39 a47 j58 f79",       // open centre
        "a47 e58 i69 l79",           // high spiral
        "l26 c38 f48 i57 a69 e79"    // broken ring
    };
    public static int[] grove(Style style,int band,int variant,String wood) {
        if(band<0 || band>=H.length || variant<0 || variant>=VARIANTS) throw new IllegalArgumentException();
        if(style==Style.BROAD && !wood.startsWith("minecraft:")) {
            String path=wood.substring(wood.indexOf(':')+1);
            if(path.endsWith("palm_log")) style=Style.PALM;
            else if(path.endsWith("willow_log")) style=Style.WILLOW;
            else if(path.endsWith("birch_log")) style=Style.BIRCH;
            else if(path.endsWith("maple_log")) style=Style.BLOSSOM;
            else if(path.endsWith("pine_log") || path.endsWith("spruce_log") || path.endsWith("fir_log")) style=Style.CONIFER;
        }
        switch(style) {
            case BAMBOO, PALM, COLUMN, REDWOOD, CONIFER, JOSHUA:
                return trail(style,band,variant,wood);
            default: break;
        }
        var tree=new SculptedCrown(style,band,variant,wood.hashCode()*0x9E3779B97F4A7C15L+295117);
        double wind=tree.rng.nextDouble(2*PI);
        tree.boughs(band,variant,wind);
        return tree.finish(band,wind,false,style==Style.WILLOW,false,style==Style.TROPICAL,true);
    }

    private void boughs(int band,int variant,double wind) {
        boolean tall=style==Style.BIRCH, flat=style==Style.TABLE;
        boolean heavy=style==Style.BOTTLE || style==Style.WIDE;
        boolean flower=style==Style.WISTERIA || style==Style.BLOSSOM || style==Style.RACEME;
        int h=flat ? max(3,height*3/4) : height;
        int treatment=variant/16;
        double lean=radius*(treatment==0?.08:treatment==1?.24:.34);
        double mass=(1.24+band*.49)*(tall?.79:heavy?1.15:1);
        double depth=flat?1.2:mass*(tall?1.38:flower?.71:.89);
        P root=new P(0,0,0);
        wood(root,10);
        P[] spine=new P[h+1];
        spine[0]=root;
        int leader=tall?h:max(2,h*(treatment==2?7:8)/10);
        for(int y=1;y<=leader;y++) {
            double u=(double)y/leader;
            double bend=lean*u*u, bow=sin(u*PI)*radius*.105;
            spine[y]=root.shift(bend*cos(wind)-bow*sin(wind),y,bend*sin(wind)+bow*cos(wind));
            limb(spine[y-1],spine[y]);
        }
        if(band>=3 && !tall) {
            int n=style==Style.STILT?5:heavy?4:3;
            for(int i=0;i<n;i++) {
                double angle=wind+2*PI*i/n;
                double r=style==Style.STILT?band*.8:heavy?1.5:1;
                limb(spine[min(leader,heavy?h/3:band)],root.shift(r*cos(angle),0,r*sin(angle)));
            }
        }
        if(tall && band>=2) clump(spine[h*3/4],mass*1.14,depth);
        if(tall || treatment!=2) clump(spine[leader],mass,depth);
        String plan=BOUGHS[variant%16];
        int count=min((plan.length()+1)/4,band+2);
        for(int i=0;i<count;i++) {
            int j=i*4;
            double a=wind+(plan.charAt(j)-'a')*PI/6+rng.nextDouble(-.12,.12);
            int start=min(leader,max(1,h*(plan.charAt(j+1)-'0')/10));
            int end=max(start+1,flat?h-i%2:h*(plan.charAt(j+2)-'0')/10);
            double reach=radius*(tall?.34:flat?.82:.66)*rng.nextDouble(.78,1.12);
            P base=spine[start];
            P elbow=base.shift(cos(a-.32)*reach*.47,(end-start)*(treatment==1?.33:.63),sin(a-.32)*reach*.47);
            P tip=base.shift(reach*cos(a),end-start,reach*sin(a));
            limb(base,elbow);
            limb(elbow,tip);
            clump(tip,mass,depth);
            if(band>=2) {
                double split=a+(i%2==0?1.1:-1.35);
                P spur=elbow.shift(.46*reach*cos(split),flat?end-elbow.y:max(1,(end-elbow.y)/2),.46*reach*sin(split));
                limb(elbow,spur);
                clump(spur,mass*.79,depth*.84);
                if(band>=3) {
                    P bud=tip.shift(-sin(a)*mass*.78,flower?-1:1,cos(a)*mass*.78);
                    clump(bud,mass*.63,depth*.69);
                    if(flower) {
                        for(int drop=1;drop<=2;drop++) {
                            P tassel=bud.shift(0,-drop,0);
                            if(inside(tassel)) grid.putIfAbsent(tassel.key(),-1);
                        }
                    }
                }
            }
        }
    }

    private static final Form[] FORMS={
        new Form(.34,.86,.84,.03,0),    // spreading park tree
        new Form(.48,.64,1.13,.05,.3),  // woodland competitor
        new Form(.27,.78,.76,.21,1.2),  // exposed headland
        new Form(.24,.92,.62,.02,.6),   // low orchard
        new Form(.42,.59,1.24,.10,0),   // narrow ravine
        new Form(.31,.77,.93,.14,.8),   // river bend
        new Form(.38,.82,.67,.04,1.4),  // lost scaffold
        new Form(.56,.69,.78,.07,.2),   // high canopy
        new Form(.28,.86,1.04,.09,.4),  // open-grown veteran
        new Form(.45,.72,.81,.16,1.1),  // wind flag
        new Form(.39,.64,1.05,.02,.7),  // forked spire
        new Form(.33,.84,.69,.12,.5),   // layered crown
        new Form(.52,.55,1.18,.04,.3),  // shaded sapling
        new Form(.30,.74,.92,.17,.9),   // bank lean
        new Form(.26,.88,.74,.06,1.0),  // hollow centre
        new Form(.37,.73,.99,.08,0)     // round crown
    };

    private void forked(int band, double wind, int variant) {
        Form form=FORMS[variant%FORMS.length];
        boolean flat=style==Style.TABLE || style==Style.SCRUB;
        boolean curtain=style==Style.WISTERIA || style==Style.WILLOW || style==Style.RACEME;
        boolean tall=style==Style.BIRCH || style==Style.TROPICAL;
        boolean stout=style==Style.WIDE || style==Style.BOTTLE || style==Style.STILT;
        int cap=max(2,height-2);
        int split=min(cap-1,max(band<2?1:3,(int)(cap*(flat?.58:tall?.51:stout?.26:form.fork))));
        double drift=radius*form.lean, dx=cos(wind), dz=sin(wind);
        P foot=new P(0,0,0);
        wood(foot,10);
        P stem=foot.shift(0,min(split,3),0);
        limb(foot,stem);
        P fork=foot.shift(dx*drift*.55,split,dz*drift*.55);
        limb(stem,fork);
        // Root flares terminate in soil. Never put a horizontal log shelf at knee height.
        if (band>=4 && (stout || variant%5==0)) {
            for(int i=0;i<4;i++) {
                if(i==variant%4 && !stout)continue;
                P p=foot.shift(cos(i*PI/2),0,sin(i*PI/2));
                wood(p,10);
                limb(p,p.shift(0,1+rng.nextInt(min(split,band)),0));
            }
        }
        double spread=radius*(tall?.43:flat?.84:form.reach);
        double pad=1.22+.34*band;
        int arms=flat ? 3+band/2 : 3+band+rng.nextInt(3);
        P previous=fork;
        for(int i=0;i<arms;i++) {
            double t=i/(double)arms;
            double a=wind+PI+form.gap/2+((i*.38196601125+.12)%1)*(2*PI-form.gap);
            int y=split+(int)((cap-split)*t*(flat?.28:.73));
            P base=foot.shift(dx*drift*(.55+t),y,dz*drift*(.55+t));
            limb(previous,base);
            previous=base;
            double len=spread*(1-.39*t*t)*rng.nextDouble(.71,1.04);
            double up=(cap-y)*(flat?.90:curtain?.57:rng.nextDouble(.35,.87));
            P elbow=base.shift(.48*len*cos(a),up*(curtain?.78:.28),.48*len*sin(a));
            P tip=base.shift(len*cos(a),up,len*sin(a));
            limb(base,elbow);
            limb(elbow,tip);
            double size=pad*rng.nextDouble(.87,1.15)*(flat?1.32:1.08);
            clump(tip,size,flat?1.16:size*form.depth);
            if(band>=2) {
                double side=a+((i&1)==0?.87:-.87);
                P twig=elbow.shift(.49*len*cos(side),up*(flat?.74:.56),.49*len*sin(side));
                limb(elbow,twig);
                clump(twig,size*.79,flat?1.08:size*.66);
                // Offset sprays break the spherical envelope without exposing log ends.
                P spray=tip.shift(-sin(side)*size*.71,.45,cos(side)*size*.71);
                clump(spray,size*.69,flat?1.01:size*.58);
            }
        }
        P leader=foot.shift(dx*drift*1.5,cap,dz*drift*1.5);
        limb(previous,leader);
        clump(leader,pad,flat?1.08:pad*form.depth);
    }

    private void canes(int band, double a) {
        // Each column has its own soil contact. No horizontal logs, even in old stands.
        int count = 2 + rng.nextInt(2 + band);
        for (int i = 0; i < count; i++) {
            double t = a + 2.39996*i, r = i == 0 ? 0 : rng.nextDouble(1, min(radius, 2.2 + .4*band));
            P foot = new P(0,0,0).shift(r*cos(t), 0, r*sin(t));
            int h = max(1, height - 2 - rng.nextInt(1 + band));
            wood(foot,10);
            limb(foot,foot.shift(0,h,0));
            for (int j = h; j >= max(1,h-2-band); j--) {
                double angle = t + 2.4*j;
                P bud = foot.shift(cos(angle),j,sin(angle));
                clump(bud, rng.nextDouble(1.03,1.62),1.12);
            }
            clump(foot.shift(0,h+1,0),1.1,1.0);
        }
    }

    private void palm(int band,double angle) {
        P root=new P(0,0,0);
        wood(root,10);
        int rise=height-3;
        double lean=min(radius*.36,rise*rng.nextDouble(.09,.26));
        P neck=root.shift(0,max(1,rise/3),0);
        P tip=root.shift(lean*cos(angle),rise,lean*sin(angle));
        limb(root,neck);
        limb(neck,tip);
        int count=6+rng.nextInt(4);
        for(int i=0;i<count;i++) {
            double a=angle+2*PI*i/count;
            double length=min(radius*.76,2+band*1.08)*rng.nextDouble(.84,1.14);
            P last=tip;
            for(int j=1;j<=length;j++) {
                double u=j/length;
                P next=tip.shift(j*cos(a),4*u*(1-u)-u*u,j*sin(a));
                // Short woody ribs anchor the long leaves within six face steps.
                if(j<=min(3,band)) limb(last,next);
                else {
                    P corner=new P(next.x,last.y,last.z);
                    for(P q:List.of(corner,new P(next.x,last.y,next.z),next))
                        if(inside(q)&&q.y>0)grid.putIfAbsent(q.key(),-1);
                }
                if(u<.84)clump(next,1.19,1.08);
                last=next;
            }
        }
        clump(tip.shift(0,1,0),1.81,1.48);
    }

    private void fronds(int band, double a) {
        P root = new P(0,0,0);
        wood(root,10);
        double lean = height*rng.nextDouble(.04,.17);
        P tip = root.shift(lean*cos(a),height-3,lean*sin(a));
        limb(root, root.shift(0,max(1,height/3),0));
        limb(root.shift(0,max(1,height/3),0),tip);
        int count = rng.nextInt(7,12);
        for (int i=0;i<count;i++) {
            double t = a + 2*PI*i/count + rng.nextDouble(-.17,.17);
            int length = min(radius, 3+min(band,2)+rng.nextInt(2));
            P last = tip;
            for (int j=1;j<=length;j++) {
                double u = j/(double)length;
                P q=tip.shift(j*cos(t), 5*u*(1-u)-u*u,j*sin(t));
                // Bridge the bend with leaves, tapering to one voxel.
                for (P p : List.of(new P(q.x,last.y,last.z),new P(q.x,last.y,q.z),q))
                    if (inside(p) && p.y>0) grid.putIfAbsent(p.key(),-1);
                if (j<length-1) clump(q,1.16,.85);
                last=q;
            }
        }
        clump(tip.shift(0,1,0),1.34,1.32);
    }

    private void spire(int band,double a,boolean trail) {
        boolean column = style==Style.COLUMN, red = style==Style.REDWOOD;
        P root = new P(0,0,0);
        wood(root,10);
        int cap=height-2;
        limb(root,root.shift(0,cap,0));
        if (band>=3 && red) for (int i=0;i<4;i++) {
            P foot = root.shift(cos(PI*i/2),0,sin(PI*i/2));
            int flare = rng.nextInt(3, max(4,cap/2));
            wood(foot,10);
            limb(foot,foot.shift(0,flare,0));
        }
        int start = max(1,(int)(cap*rng.nextDouble(red?.38:.14,red?.59:.33)));
        if(trail && band>=3) start=max(start,cap/4);
        for (int y=start;y<cap;y+=rng.nextInt(2,4)) {
            double u=(cap-y)/(double)(cap-start);
            double spread=min(radius-1,(column? .27:red?.52:.74)*radius*pow(u,column?.24:.73));
            int whorl = rng.nextInt(4,8);
            a+=2.4;
            for (int i=0;i<whorl;i++) {
                double t=a+2*PI*i/whorl;
                double length=spread*rng.nextDouble(.64,1.05);
                P base=root.shift(0,y,0);
                P tip=base.shift(length*cos(t),-length*.22,length*sin(t));
                limb(base,tip);
                clump(tip,1.12+min(1.25,length*.28),column?2.0:rng.nextDouble(1.05,1.76));
                if(trail && length>3) {
                    for(int d=1;d<length-1;d+=2)
                        clump(base.shift(d*cos(t),-.22*d,d*sin(t)),1.62,1.23);
                } else if(length>3) clump(base.shift(.51*length*cos(t),0,.51*length*sin(t)),1.8,1.19);
            }
        }
        clump(root.shift(0,cap,0),1.48,1.67);
    }

    private void dry(int band, double a) {
        boolean joshua=style==Style.JOSHUA, bottle=style==Style.BOTTLE;
        int fork=max(1,(int)(height*(joshua?.32:bottle?.57:.44)));
        P root=new P(0,0,0), joint=root.shift(0,fork,0);
        wood(root,10);
        limb(root,joint);
        if (bottle && band>=2) {
            for (int dx=-1;dx<=1;dx++) for (int dz=-1;dz<=1;dz++) {
                P foot=root.shift(dx,0,dz);
                wood(foot,10);
                limb(foot,foot.shift(0,fork-rng.nextInt(max(1,fork/3)),0));
            }
        }
        int arms=rng.nextInt(3,6)+(joshua?0:band);
        for (int i=0;i<arms;i++) {
            double t=a+2.39996*i;
            double r=radius*rng.nextDouble(.33,joshua?.54:.79);
            int h=max(fork+1,height-2-rng.nextInt(max(1,joshua?height/3:band)));
            P elbow=joint.shift(cos(t)*r*(joshua?1:.51),joshua?0:(h-fork)*.76,sin(t)*r*(joshua?1:.51));
            P tip=root.shift(cos(t)*r,h,sin(t)*r);
            limb(joint,elbow);
            limb(elbow,tip);
            clump(tip,joshua?rng.nextDouble(1.21,1.81):1.45+.45*band,joshua?1.42:1.15+.13*band);
            if(!joshua) clump(elbow,1.22+.31*band,1.1);
        }
    }

    private int[] create(int band,int variant) {
        boolean white=style==Style.BIRCH, weep=style==Style.WILLOW, bloom=style==Style.WISTERIA;
        boolean vine=style==Style.TROPICAL, giant=band>=4, slender=white && variant%3==0;
        double a=rng.nextDouble(0,2*PI);
        switch (style) {
            case BAMBOO -> canes(band,a);
            case PALM -> fronds(band,a);
            case JOSHUA, TABLE, BOTTLE -> dry(band,a);
            case CONIFER, COLUMN, REDWOOD -> spire(band,a,false);
            default -> crown(band,white,weep,bloom,vine,giant,slender,a);
        }
        return finish(band,a,white,weep,bloom,vine,false);
    }
    private void crown(int band,boolean white,boolean weep,boolean bloom,boolean vine,boolean giant,boolean slender,double a) {
        double r=radius*(slender?.70:style==Style.SCRUB?.68:1);
        double mass=band<2?1.45: min(3.75,1.35+r*.195);
        int cap=height-(int)ceil(mass*.7);
        int fork=max(1,(int)(cap*(slender?.51:white?.22:weep?.26:vine?.47:bloom?.33:style==Style.WIDE?.23:style==Style.BLOSSOM?.31:.38)));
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
                if ((vine||weep||style==Style.STILT) && (giant||style==Style.STILT)){
                    P end=foot.shift(2.4*cos(angle),0,2.4*sin(angle));
                    wood(end,10);
                    limb(end,ankle.shift(0,1,0));
                }
            }
        }
        if(band==0) {
            clump(apex,rng.nextDouble(1.35,2.16),rng.nextDouble(1.08,1.61));
            clump(apex.shift(cos(a),-1,sin(a)),1.2,1.05);
        } else {
            int arms=(white?3:style==Style.WIDE?6:4)+band+rng.nextInt(2);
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
    }
    private int[] finish(int band,double a,boolean white,boolean weep,boolean bloom,boolean vine,boolean trail) {
        // Native wisteria hangs in live flowering clusters. Its mod supplies the colour.
        if (style==Style.RACEME || weep) {
            for (int p:new ArrayList<>(grid.keySet())) {
                if (grid.get(p)!=-1 || grid.containsKey(p-1024) || rng.nextDouble()>(weep?.38:.62)) continue;
                int n=min((p>>10)-1,1+rng.nextInt(2+band));
                for (int i=1;i<=n;i++) if (grid.putIfAbsent(p-1024*i,-1)!=null) break;
            }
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
        if(!trail && (white||style==Style.BROAD)&&band>=2){
            // A few short twigs span a gap from real branch wood to a leaf cluster.
            int twigs=0;
            for(int p:new ArrayList<>(grid.keySet())){
                if(twigs>=band+1)break;
                if((p>>10)<max(1,height/4)||grid.get(p)<9||grid.get(p)>11)continue;
                for(int i=0;i<4;i++){
                    int k=p+ADJ[i],end=k+ADJ[i];
                    if(grid.containsKey(k)||grid.getOrDefault(end,99)>8)continue;
                    if(abs(((k>>5)&31)-15)>radius||abs((k&31)-15)>radius)continue;
                    grid.put(k,i<2?32:33);twigs++;break;
                }
            }
        }
        if (bloom) {
            // A glass bract is not a live leaf. Restore the distance invariant after ornamentation.
            for (int d=4; d<=8; d++) {
                for (var entry:grid.entrySet()) {
                    if (entry.getValue()!=d) continue;
                    boolean linked=false;
                    for(int offset:ADJ) if(grid.getOrDefault(entry.getKey()+offset,0)==d-1)linked=true;
                    if (!linked) entry.setValue(28);
                }
            }
        }
        return grid.entrySet().stream().mapToInt(e->e.getKey()|(e.getValue()<<16)).toArray();
    }
}
