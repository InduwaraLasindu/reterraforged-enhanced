package raccoonman.reterraforged.world.worldgen.wildlands;

import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType;

/** Use biome tags and actual RTF climate even for namespaces we have never seen. */
public enum Province {
    SEA, BEACH, RIVER, MARSH, MESA, DESERT, SAVANNA, ICE, PINE, JUNGLE, MEADOW, WOOD, OPEN, SPECIAL;

    public static Province of(Holder<Biome> b, Cell cell) {
        var site = TrailBiomes.site(b);
        if (site != null) return site.range().province();
        if (b.is(Biomes.MUSHROOM_FIELDS) || b.is(Biomes.DEEP_DARK)) return SPECIAL;
        if (b.is(BiomeTags.IS_OCEAN)) return SEA;
        if (b.is(BiomeTags.IS_BEACH) || b.is(Biomes.STONY_SHORE)) return BEACH;
        if (b.is(BiomeTags.IS_RIVER)) return RIVER;
        if (b.is(Biomes.SWAMP) || b.is(Biomes.MANGROVE_SWAMP) || cell.terrain.isWetland()) return MARSH;
        if (b.is(BiomeTags.IS_BADLANDS)) return MESA;
        if (b.is(Biomes.DESERT)) return DESERT;
        if (b.is(BiomeTags.IS_TAIGA) || b.is(Biomes.GROVE)) return PINE;
        if (b.is(BiomeTags.IS_JUNGLE)) return JUNGLE;
        if (b.is(Biomes.MEADOW) || b.is(Biomes.CHERRY_GROVE) || b.is(Biomes.FLOWER_FOREST)) return MEADOW;
        if (b.is(BiomeTags.IS_FOREST)) return WOOD;
        if (b.is(Biomes.SAVANNA) || b.is(Biomes.SAVANNA_PLATEAU) || b.is(Biomes.WINDSWEPT_SAVANNA)) return SAVANNA;
        if (b.is(Biomes.SNOWY_PLAINS) || b.is(Biomes.SNOWY_SLOPES) || b.is(Biomes.FROZEN_PEAKS)
                || b.is(Biomes.JAGGED_PEAKS) || b.is(Biomes.ICE_SPIKES)) return ICE;
        if (b.is(Biomes.PLAINS) || b.is(Biomes.SUNFLOWER_PLAINS)) return OPEN;
        if (cell.biome == BiomeType.TAIGA) return PINE;
        if (cell.biome == BiomeType.TUNDRA || cell.biome == BiomeType.ALPINE) return ICE;
        if (cell.biome == BiomeType.TROPICAL_RAINFOREST) return JUNGLE;
        if (cell.biome == BiomeType.DESERT) return DESERT;
        if (cell.biome == BiomeType.SAVANNA) return SAVANNA;
        if (cell.biome == BiomeType.TEMPERATE_FOREST || cell.biome == BiomeType.TEMPERATE_RAINFOREST) return WOOD;
        return OPEN;
    }
}
