package raccoonman.reterraforged.world.worldgen.feature.template;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.world.worldgen.GeneratorContext;
import raccoonman.reterraforged.world.worldgen.wildlands.Province;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** Optional, one-chunk backcountry shelters. Called only after the structure reservation check.
 * A porch, store and workshop share a level foundation. Never terraform outside the footprint. */
final class Waystation {
    private Waystation() {}
    static void build(WorldGenRegion world, ChunkAccess chunk, GeneratorContext ctx) {
        if (ctx == null || ctx.cache == null) return;
        int x = chunk.getPos().getBlockX(0), z = chunk.getPos().getBlockZ(0);
        int cx = x >> 4, cz = z >> 4, i = Math.floorDiv(cx,20), j = Math.floorDiv(cz,20);
        long salt = hash(world.getSeed()+93678,i,j);
        boolean hiking=ctx.preset.miscellaneous().headwaters.hiking();
        boolean south=false;
        if (hiking) {
            var map=ctx.generator.getHeightmap();
            var route=map.landforms().route(map,x,z);
            // Accept a junction along one porch edge, never across the foundation.
            if(route==null || route.links()<2 || unit(salt+45,cx,cz)>.14)return;
            boolean north=false;
            for(int k=3;k<=12;k++){
                north|=route.path(x+k,z+1);
                south|=route.path(x+k,z+14);
            }
            if(!north && !south)return;
            for(int u=3;u<=12;u++)for(int v=3;v<=12;v++)
                if(route.path(x+u,z+v))return;
        } else if (Math.floorMod(cx,20) != 3+(int)(14*unit(salt,0,0))
                || Math.floorMod(cz,20) != 3+(int)(14*unit(salt,1,0))) return;
        var cell = ctx.cache.provideAtChunk(cx,cz).getChunkReader(cx,cz).getCell(8,8);
        if (cell.terrain.isVolcano() || cell.erosionMask || cell.riverMask < 0.58 || cell.gradient > 0.21) return;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,8,8);
        BlockPos middle = new BlockPos(x+8,y,z+8);
        if (y < ctx.levels.waterY+3 || world.isOutsideBuildHeight(middle.above(9))) return;
        var biome = world.getBiome(middle);
        if (hiking ? !raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes.owned(biome)
                : !biome.unwrapKey().map(k -> k.identifier().getNamespace().equals("minecraft")).orElse(false)) return;
        var home = Province.of(biome,cell);
        boolean sand = home == Province.DESERT || home == Province.MESA;
        boolean cold = home == Province.PINE || home == Province.ICE;
        if (!sand && !cold && home != Province.OPEN && home != Province.MEADOW && home != Province.SAVANNA) return;
        boolean ruin = unit(salt,2,1) < 0.27;
        int highest = y, lowest = y;
        int[][] floor = new int[16][16];
        boolean turn = hiking ? !south : unit(salt,0,4) < 0.5;
        // Validate the whole construction and both approaches before the first write.
        for (int v=1; v<=14; v++) for (int u=1;u<=14;u++) {
            int a = turn ? 15-u : u, b = turn ? 15-v : v;
            int h = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,a,b);
            highest = Math.max(highest,h);
            lowest = Math.min(lowest,h);
            if (highest-lowest > 2) return;
            floor[u][v] = h;
            BlockPos p = new BlockPos(x+a,h,z+b);
            if (hiking && (!raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes.owned(world.getBiome(p))
                    || !world.getBlockState(p.below()).isFaceSturdy(world,p.below(),net.minecraft.core.Direction.UP))) return;
            var state = world.getBlockState(p);
            if (!world.ensureCanWrite(p) || !state.getFluidState().isEmpty()
                    || !state.isFaceSturdy(world,p,net.minecraft.core.Direction.UP)
                    || !(state.is(GRASS_BLOCK) || state.is(DIRT) || state.is(PODZOL) || state.is(COARSE_DIRT)
                    || hiking && (state.is(GRAVEL) || state.is(ROOTED_DIRT) || state.is(ANDESITE)) || state.is(SAND) || state.is(RED_SAND) || state.is(STONE) || state.is(SANDSTONE))) return;
            for (int dy=1;dy<=8;dy++) {
                var old = world.getBlockState(p.above(dy));
                if (!old.isAir() && !old.is(SHORT_GRASS) && !old.is(FERN)) return;
            }
        }
        var yard = Courtyard.plan(floor,highest,sand,cold,ruin);
        if (yard == null) return;
        Block stone = sand ? SANDSTONE : COBBLESTONE;
        Block planks = cold ? SPRUCE_PLANKS : sand ? CUT_SANDSTONE : OAK_PLANKS;
        Block post = cold ? SPRUCE_LOG : sand ? SMOOTH_SANDSTONE : OAK_LOG;
        Block roof = sand ? SMOOTH_SANDSTONE : cold ? DARK_OAK_PLANKS : SPRUCE_PLANKS;
        for (int v=1;v<=14;v++) for (int u=1;u<=14;u++) {
            var p = new BlockPos(x+(turn ? 15-u : u), highest, z+(turn ? 15-v : v));
            int h = floor[u][v];
            boolean main = u>=3 && u<=9 && v>=3 && v<=9;
            boolean shed = u>=10 && u<=12 && v>=4 && v<=8;
            boolean porch = u>=5 && u<=7 && v==10;
            if (main || shed || porch) {
                for (int k=h;k<highest;k++) set(world,p.offset(0,k-highest,0),stone);
                set(world,p,planks);
                set(world,p.above(),AIR);
                if (porch) continue;
                boolean corner = (u==3 || u==9) && (v==3 || v==9) || u==12 && (v==4 || v==8);
                boolean wall = main ? u==3 || u==9 || v==3 || v==9 : u==12 || v==4 || v==8;
                boolean opening = u==6 && v==9 || u==9 && v==6;
                if (wall) for(int k=1;k<=(main ? 3 : 2);k++) {
                    if (opening && k<=2 || ruin && k>1 && unit(salt,u,v)<0.42) continue;
                    Block material = corner ? post : ruin && !sand && k==1 && unit(salt,u,v)<0.5
                        ? MOSSY_COBBLESTONE : k==2 && (u==6 || v==6) ? GLASS : planks;
                    set(world,p.above(k),material);
                }
                if (!ruin && (v==3 || v==9) && !sand)
                    for(int k=4;k<7-Math.abs(u-6);k++) set(world,p.above(k),planks);
                if (!ruin && u==4 && v==4) set(world,p.above(),CRAFTING_TABLE);
                if (!ruin && u==11 && v==5) set(world,p.above(),COMPOSTER);
                if (ruin && !wall && unit(salt,u,v)<0.22 && !sand) set(world,p.above(),MOSS_CARPET);
            }
            if (!ruin && u>=2 && u<=10 && v>=2 && v<=10)
                set(world,p.above(sand ? 4 : Math.max(3,7-Math.abs(u-6))),roof);
            if (!ruin && u>=10 && u<=13 && v>=3 && v<=9) set(world,p.above(3),roof);
            if (v<11) continue;
            int id = Courtyard.key(u,v);
            int uses = yard.wear[id];
            if (uses==0) {
                // Only disturb the original soil on the immediate shoulder of a busy track.
                if (yard.wear[id-1]+yard.wear[id+1]+yard.wear[id-16]+yard.wear[id+16]>=2)
                    set(world,p.offset(0,h-highest,0),sand ? SAND : GRAVEL);
                continue;
            }
            int target = yard.grades[id];
            if (target>h) set(world,p.offset(0,h-highest,0),stone);
            var tread = p.offset(0,target-highest,0);
            set(world,tread,sand ? SANDSTONE : uses>1 ? COARSE_DIRT : GRAVEL);
            set(world,tread.above(),AIR);
            switch(yard.uses[id]) {
                case WORK -> set(world,tread.above(),STONECUTTER);
                case GARDEN -> {
                    set(world,tread,DIRT);
                    set(world,tread.above(),SWEET_BERRY_BUSH);
                }
                case STORE -> set(world,tread.above(),COMPOSTER);
                case NONE -> {}
            }
        }
    }
    private static void set(WorldGenRegion world,BlockPos pos,Block block) {
        world.setBlock(pos,block.defaultBlockState(),2);
    }
}
