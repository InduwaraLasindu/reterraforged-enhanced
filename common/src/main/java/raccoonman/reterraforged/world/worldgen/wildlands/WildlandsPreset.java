package raccoonman.reterraforged.world.worldgen.wildlands;

import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;

/** One factory for the client editor and the server's exported datapack. */
public final class WildlandsPreset {
    private WildlandsPreset() {}

    public static Preset create() {
        Preset p = Presets.makeDefault();
        p.miscellaneous().wildlands = true;
        p.miscellaneous().enhancedTreeLibrary = true;
        p.miscellaneous().grassDensity = 1.15F;
        p.miscellaneous().plantDensity = 1.26F;
        p.miscellaneous().treeDensity = 1.08F;
        p.miscellaneous().mountainBiomeUsage = 0.84F;
        p.world().properties.worldHeight = 384;
        p.climate().biomeShape.biomeSize = 264;
        p.terrain().mountains.weight = 7.4F;
        p.terrain().mountains.verticalScale = 1.22F;
        p.terrain().hills.weight = 2.6F;
        p.terrain().dales.weight = 2.5F;
        p.terrain().badlands.weight = 2.1F;
        p.terrain().volcano.weight = 0.7F;
        p.island().enableArchipelago = true;
        p.island().islandDensity = 0.50F;
        p.island().islandSize = 315F;
        p.island().volcanoChance = 0.075F;
        var r = p.rivers();
        r.riverCount = 12;
        r.valleyFollowsMeanders = true;
        r.valleyWidth = 1.21F;
        r.valleySlope = 38;
        r.gorgeChance = 0.29F;
        r.mainRivers.bankWidth = 26;
        r.mainRivers.bedWidth = 11;
        r.mainRivers.bedDepth = 7;
        r.lakes.chance = 0.50F;
        r.lakes.sizeMin = 64;
        r.lakes.sizeMax = 178;
        p.filters().erosion.dropletsPerChunk = 168;
        return p;
    }
}
