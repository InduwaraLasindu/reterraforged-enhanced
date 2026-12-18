package raccoonman.reterraforged.world.worldgen.wildlands;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** Look up the dye variants by stable block id, including versions with grouped colour sets. */
final class Clay {
    private Clay() {}
    static final Block PALE = colour("light_gray");
    static final Block GREY = colour("gray");
    static final Block ORANGE = colour("orange");
    static final Block WHITE = colour("white");
    static final Block RED = colour("red");
    static final Block BROWN = colour("brown");
    static final Block YELLOW = colour("yellow");

    private static Block colour(String name) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("minecraft:" + name + "_terracotta")).orElseThrow();
    }
}
