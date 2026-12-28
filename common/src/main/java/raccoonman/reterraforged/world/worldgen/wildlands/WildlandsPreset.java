package raccoonman.reterraforged.world.worldgen.wildlands;

import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;

/** One factory for the client editor and the server's exported datapack. */
public final class WildlandsPreset {
    private WildlandsPreset() {}

    public static Preset create() {
        return create(3);
    }

    public static Preset headwaters() {
        Preset p = create(3);
        p.miscellaneous().headwaters = Headwaters.DEFAULT;
        p.miscellaneous().forestEcosystem = true;
        p.miscellaneous().proceduralTrees = false;
        return p;
    }

    public static Preset trails() {
        Preset p = headwaters();
        p.miscellaneous().headwaters = new Headwaters(6,2,65,100,65,true,true,false);
        p.miscellaneous().proceduralTrees = true;
        return p;
    }

    public static Preset alpine() {
        Preset p = headwaters();
        p.miscellaneous().headwaters = new Headwaters(5,2,65,100,65,true,true,false);
        return p;
    }

    public static Preset mosaic() {
        Preset p = headwaters();
        p.miscellaneous().headwaters = new Headwaters(4,2,65,100,65,true,true,false);
        return p;
    }

    public static Preset living() {
        Preset p = headwaters();
        p.miscellaneous().headwaters = new Headwaters(3,2,65,100,65,true,true,false);
        return p;
    }

    public static Preset sculpted() {
        Preset p = headwaters();
        p.miscellaneous().headwaters = new Headwaters(2,2,65,100,65,true,true,false);
        return p;
    }

    public static Preset forests() {
        Preset p = create();
        p.miscellaneous().forestEcosystem = true;
        p.miscellaneous().proceduralTrees = true;
        return p;
    }

    public static Preset create(int level) {
        Preset p = Presets.makeDefault();
        p.miscellaneous().wildlands = true;
        p.miscellaneous().enhancedTreeLibrary = true;
        p.miscellaneous().grassDensity = 1.15F;
        p.miscellaneous().plantDensity = 1.26F;
        p.miscellaneous().treeDensity = 1.08F;
        p.miscellaneous().mountainBiomeUsage = 0.64F;
        // Leave grass and sand intact. Epic surfaces handle cliffs and scree after the material rules.
        p.miscellaneous().erosionDecorator = false;
        p.miscellaneous().naturalSnowDecorator = false;
        p.miscellaneous().snowLine.enabled = true;
        p.miscellaneous().snowLine.depth = 2;
        p.miscellaneous().snowLine.peakDepth = 7;
        p.caves().ravineCarverProbability = 0;
        p.caves().caveCarverProbability = 0;
        p.caves().deepCaveCarverProbability = 0;
        p.caves().entranceCaveProbability = 0;
        p.terrain().general.fancyMountains = false;
        p.terrain().mountains.weight = 7.4F;
        p.terrain().mountains.verticalScale = 1.22F;
        p.terrain().hills.weight = 2.6F;
        p.terrain().dales.weight = 2.5F;
        p.terrain().badlands.weight = 2.1F;
        p.terrain().volcano.weight = 0.7F;
        p.island().enableArchipelago = true;
        p.island().islandDensity = 0.50F;
        p.island().volcanoChance = 0.075F;
        var r = p.rivers();
        r.valleyFollowsMeanders = true;
        r.gorgeChance = 0.04F;
        r.lakes.chance = 0.55F;
        p.filters().erosion.dropletsPerChunk = 125;
        p.filters().smoothing.iterations = 2;
        p.filters().smoothing.smoothingRadius = 2.35F;
        p.world().continent.continentJitter = 0.51F;
        p.world().continent.continentSkipping = 0.12F;
        p.world().continent.continentSizeVariance = 0.18F;
        applyScale(p, level);
        return p;
    }

    /** Apply absolute values once. Later manual changes survive copy, export and reload. */
    public static void applyScale(Preset p, int level) {
        EpicScale scale = EpicScale.of(level);
        int n = level - 1;
        p.miscellaneous().epicScale = level;
        var world = p.world().properties;
        world.worldHeight = scale.top();
        world.worldDepth = scale.depth();
        // Each tectonic cell already spans four times the continent setting. Keep the coast
        // irregular without stretching a single offshore basin across the entire starting area.
        var continents = p.world().continent;
        continents.continentScale = 3000 + n * (220 + n * 29);
        var shape = p.climate().biomeShape;
        shape.biomeSize = scale.biomeSize();
        shape.biomeWarpScale = 150 + n * 37;
        shape.biomeWarpStrength = 80 + n * 32;
        var terrain = p.terrain();
        terrain.general.terrainRegionSize = 1200 + n * 420;
        terrain.mountains.horizontalScale = 1 + n * 0.53F;
        terrain.mountains.verticalScale = 1.03F + n * 0.026F;
        terrain.volcano.horizontalScale = 1 + n * 0.115F;
        terrain.volcano.verticalScale = 1.18F + n * 0.027F;
        terrain.badlands.horizontalScale = 1 + n * 0.43F;
        terrain.hills.horizontalScale = terrain.plateau.horizontalScale = 1 + n * 0.29F;
        terrain.dales.horizontalScale = terrain.plains.horizontalScale = terrain.steppe.horizontalScale = 1 + n * 0.18F;
        p.island().islandSize = 275 + n * 25;
        var snow = p.miscellaneous().snowLine;
        snow.height = scale.snowLine(world.seaLevel);
        snow.variation = 16 + n * 5;
        snow.depthRange = 55 + n * 21;
        var r = p.rivers();
        r.riverCount = 9 + n;
        r.valleyWidth = 1.38F + n * 0.18F;
        r.valleySlope = 21 + n / 2;
        r.mainRivers.bankWidth = 25 + (25 * n) / 9;
        r.mainRivers.bedWidth = 11 + n;
        r.mainRivers.bedDepth = 5 + n / 2;
        r.branchRivers.bankWidth = 16 + n * 3;
        r.branchRivers.bedWidth = 6 + n;
        r.lakes.sizeMin = 55 + n * 5;
        r.lakes.sizeMax = 140 + n * 38;
        r.lakes.depth = 9 + n;
    }
}
