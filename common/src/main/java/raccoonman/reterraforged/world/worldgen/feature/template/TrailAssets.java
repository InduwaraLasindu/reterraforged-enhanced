package raccoonman.reterraforged.world.worldgen.feature.template;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes.Site;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/** A single exposed site, read only after the canopy has been written. */
final class TrailAssets {
    static boolean dress(WorldGenRegion world, BlockPos pos, BlockState floor, Site site, long seed,
                         double roll, double grade, double moisture, double heat, int sea) {
        if (roll>.24 || heat<.24) return false;
        int x=pos.getX(),z=pos.getZ();
        double cluster=noise(seed+1331,x,z,11)+.32*noise(seed+1375,x,z,4);
        Block asset=null;
        if (floor.is(WATER)) {
            if (roll>.08 || cluster<.32 || !floor.getFluidState().isSource()
                    || world.getBlockState(pos.below(3)).is(WATER)
                    || !world.getBlockState(pos.below(2)).getFluidState().isEmpty()) return false;
            asset=LILY_PAD;
        } else if (floor.is(SAND) && pos.getY()<=sea+4) {
            if (roll<.018 && cluster>.41) asset=SANDSTONE_SLAB;
        } else if (floor.is(STONE)||floor.is(ANDESITE)||floor.is(TUFF)||floor.is(COBBLESTONE)) {
            if (grade<.09 || cluster<.09) return false;
            if (moisture>.39 && cluster>.36 && roll<.18) {
                if (roll<.075 && world.getBlockState(pos.below(2)).isSolidRender()) {
                    world.setBlock(pos.below(),MOSS_BLOCK.defaultBlockState(),2);
                    asset=FERN;
                } else asset=MOSS_CARPET;
            } else if (roll<.047) asset=cluster>.54 ? COBBLESTONE_SLAB : ANDESITE_SLAB;
        } else if (site!=null && (floor.is(GRASS_BLOCK)||floor.is(PODZOL)||floor.is(MOSS_BLOCK))) {
            if (cluster<.12) return false;
            asset=switch(site.cover()) {
                case HEATH -> roll<.08 ? SHORT_DRY_GRASS : SHORT_GRASS;
                case FERN -> cluster>.51 ? MOSS_CARPET : FERN;
                case FLOWERS -> cluster>.55 ? ALLIUM : cluster>.32 ? OXEYE_DAISY : CORNFLOWER;
                case SCREE -> roll<.055 ? ANDESITE_SLAB : null;
                case THICKET -> roll<.045 && moisture>.45 ? SWEET_BERRY_BUSH : FERN;
                case SPRINGS -> moisture>.42 && grade<.23 ? BLUE_ORCHID : SHORT_GRASS;
            };
        }
        if (asset==null || !floor.is(WATER) && !floor.isFaceSturdy(world,pos.below(),Direction.UP)) return false;
        var state=asset.defaultBlockState();
        return state.canSurvive(world,pos) && world.setBlock(pos,state,2);
    }
}
