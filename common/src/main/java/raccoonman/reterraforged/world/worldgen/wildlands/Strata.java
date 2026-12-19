package raccoonman.reterraforged.world.worldgen.wildlands;

import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;
import static raccoonman.reterraforged.world.worldgen.wildlands.Field.*;

/**
 * A suite supplies bedrock, two companion lithologies, small inclusions and
 * a weathered material. Regional facies and exposure shift their proportions.
 * Keep all five distinct, including variants with the smallest inclusion count.
 */
public enum Strata {
    GRAVEL_BAR(GRAVEL, ANDESITE, STONE, COBBLESTONE, CLAY),
    SILT_BAR(CLAY, GRAVEL, DIRT, MUD, SAND),
    RIVER_SAND(SAND, SANDSTONE, GRAVEL, CLAY, COARSE_DIRT),
    RIVER_LEDGE(ANDESITE, STONE, GRAVEL, COBBLESTONE, MOSSY_COBBLESTONE),
    TARN(GRAVEL, TUFF, ANDESITE, STONE, COBBLESTONE),
    DUNE_BEACH(SAND, SANDSTONE, SMOOTH_SANDSTONE, CALCITE, GRAVEL),
    SHELL_BEACH(SAND, SANDSTONE, CALCITE, DIORITE, CLAY),
    PEBBLE_BEACH(GRAVEL, ANDESITE, STONE, TUFF, COBBLESTONE),
    HEADLAND(STONE, ANDESITE, TUFF, GRAVEL, COBBLESTONE),
    RED_COAST(RED_SAND, RED_SANDSTONE, TERRACOTTA, Clay.ORANGE, SAND),
    GRANITE_RANGE(STONE, GRANITE, ANDESITE, TUFF, COBBLESTONE),
    SLATE_RANGE(STONE, DEEPSLATE, ANDESITE, COBBLESTONE, TUFF),
    DARK_CRAG(DEEPSLATE, STONE, TUFF, ANDESITE, COBBLED_DEEPSLATE),
    LIMESTONE(STONE, DIORITE, ANDESITE, CALCITE, COBBLESTONE),
    MORAINE(ANDESITE, STONE, GRAVEL, COBBLESTONE, DEEPSLATE),
    SCREE(TUFF, STONE, ANDESITE, DEEPSLATE, COBBLESTONE),
    SNOWFIELD(SNOW_BLOCK, STONE, ANDESITE, DEEPSLATE, COBBLESTONE),
    DUNE(SAND, SANDSTONE, SMOOTH_SANDSTONE, TERRACOTTA, Clay.YELLOW),
    OCHRE(Clay.ORANGE, TERRACOTTA, RED_SANDSTONE, Clay.RED, Clay.BROWN),
    CHALK(SANDSTONE, Clay.WHITE, SMOOTH_SANDSTONE, TERRACOTTA, Clay.YELLOW),
    SIENNA(TERRACOTTA, Clay.RED, Clay.ORANGE, Clay.BROWN, RED_SANDSTONE),
    FOREST_FLOOR(GRASS_BLOCK, PODZOL, COARSE_DIRT, ROOTED_DIRT, MOSS_BLOCK),
    FIELD(GRASS_BLOCK, COARSE_DIRT, DIRT, ROOTED_DIRT, MOSS_BLOCK),
    WETLAND(MUD, CLAY, DIRT, MOSS_BLOCK, ROOTED_DIRT),
    GROTTO(STONE, TUFF, ANDESITE, CALCITE, MOSS_BLOCK),
    KARST(DRIPSTONE_BLOCK, TUFF, STONE, ANDESITE, GRANITE),
    ICE_CAVE(STONE, DEEPSLATE, ANDESITE, CALCITE, PACKED_ICE),
    VAULT(DEEPSLATE, TUFF, COBBLED_DEEPSLATE, STONE, CALCITE),
    DRY_CAVE(TERRACOTTA, GRANITE, STONE, TUFF, RED_SANDSTONE);

    private final Block[] rock;
    Strata(Block... rock) { this.rock = rock; }

    // Ten families of local bedding, five degrees of weathering in each.
    // Matrix is 48..71%, minor host 12..21%, vein 7..11%, inclusion 4..6%, weathering 6..14%.
    public static int[] weights(int bed, int wear) {
        int host = 12 + bed, vein = 7 + wear, fleck = 4 + bed % 3, weather = 6 + 2 * wear;
        return new int[] {100 - host - vein - fleck - weather, host, vein, fleck, weather};
    }

    private static final int[][] WEIGHTS = new int[50][];
    static {
        for (int i = 0; i < 50; i++) WEIGHTS[i] = weights(i / 5, i % 5);
    }

    public static int recipe(long seed, int x, int z, double exposure) {
        // Dominant material varies over a ridge. Smaller deposits follow the local slope.
        int bed = Math.clamp((int) (5 + 7.6 * noise(seed + 732, x, z, 188)), 0, 9);
        int wear = Math.clamp((int) (0.85 + 3.7 * exposure + 1.8 * noise(seed + 91, x, z, 33)), 0, 4);
        return bed * 5 + wear;
    }

    public Block pick(int key, long seed, int x, int y, int z) {
        // Samples are correlated along a tilted vein, with about one in four
        // blocks picking up a finer texture. No checkerboard dithering on faces.
        long salt = seed + ordinal() * 6739L;
        if (key < 0) {
            // In the new profiles use a single continuous vein for cave walls and lake beds.
            return rock[noise(salt, x + y * 0.42, z - y * 0.23, 19) < -0.42 ? 1 : 0];
        }
        double r = unit(salt + 53L * y, x, z);
        if (r > 0.26) {
            int band = Math.floorDiv(y + Math.floorDiv(x - z, 11), 4);
            r = unit(salt + 1187L * band, Math.floorDiv(x + band, 4), Math.floorDiv(z + y / 3, 3));
        } else r /= 0.26;
        int threshold = (int) (r * 100);
        int[] w = WEIGHTS[key];
        for (int i = 0; i < 4; i++) if ((threshold -= w[i]) < 0) return rock[i];
        return rock[4];
    }
}
