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
        if (Math.floorMod(cx,20) != 3+(int)(14*unit(salt,0,0))
                || Math.floorMod(cz,20) != 3+(int)(14*unit(salt,1,0))) return;
        var cell = ctx.cache.provideAtChunk(cx,cz).getChunkReader(cx,cz).getCell(8,8);
        if (cell.terrain.isVolcano() || cell.erosionMask || cell.riverMask < 0.58 || cell.gradient > 0.21) return;
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,8,8);
        BlockPos middle = new BlockPos(x+8,y,z+8);
        if (y < ctx.levels.waterY+3 || world.isOutsideBuildHeight(middle.above(9))) return;
        var biome = world.getBiome(middle);
        if (!biome.unwrapKey().map(k -> k.identifier().getNamespace().equals("minecraft")).orElse(false)) return;
        var home = Province.of(biome,cell);
        boolean sand = home == Province.DESERT || home == Province.MESA;
        boolean cold = home == Province.PINE || home == Province.ICE;
        if (!sand && !cold && home != Province.OPEN && home != Province.MEADOW && home != Province.SAVANNA) return;
        boolean ruin = unit(salt,2,1) < 0.27;
        int highest = y, lowest = y;
        int[][] floor = new int[16][16];
        boolean turn = unit(salt,0,4) < 0.5;
        // Validate the whole construction and both approaches before the first write.
        for (int v=1; v<=14; v++) for (int u=1;u<=14;u++) {
            int a = turn ? 15-u : u, b = turn ? 15-v : v;
            int h = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,a,b);
            highest = Math.max(highest,h);
            lowest = Math.min(lowest,h);
            if (highest-lowest > 2) return;
            floor[u][v] = h;
            BlockPos p = new BlockPos(x+a,h,z+b);
            var state = world.getBlockState(p);
            if (!world.ensureCanWrite(p) || !state.getFluidState().isEmpty()
                    || !state.isFaceSturdy(world,p,net.minecraft.core.Direction.UP)
                    || !(state.is(GRASS_BLOCK) || state.is(DIRT) || state.is(PODZOL) || state.is(COARSE_DIRT)
                    || state.is(SAND) || state.is(RED_SAND) || state.is(STONE) || state.is(SANDSTONE))) return;
            for (int dy=1;dy<=8;dy++) {
                var old = world.getBlockState(p.above(dy));
                if (!old.isAir() && !old.is(SHORT_GRASS) && !old.is(FERN)) return;
            }
        }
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
            // Short worn path to the work yard. Raise only where needed for an accessible step.
            if (v>=11 && v<=13 && u>=5 && u<=12) {
                int target = Math.max(h, highest-1);
                if (target>h) set(world,p.offset(0,h-highest,0),stone);
                Block tread = v==12 || u==6 ? (sand ? SANDSTONE : COARSE_DIRT) : (sand ? SAND : GRAVEL);
                set(world,p.offset(0,target-highest,0),tread);
                set(world,p.above(target-highest+1),AIR);
                if (u==12 && v==12 && !ruin) set(world,p.above(target-highest+1),STONECUTTER);
            }
        }
    }
    private static void set(WorldGenRegion world,BlockPos pos,Block block) {
        world.setBlock(pos,block.defaultBlockState(),2);
    }
}
