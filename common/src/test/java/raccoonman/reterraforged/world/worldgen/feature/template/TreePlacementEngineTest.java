package raccoonman.reterraforged.world.worldgen.feature.template;

import java.io.BufferedReader;
import java.io.StringReader;
import java.util.List;
import java.util.stream.IntStream;

import com.mojang.serialization.JsonOps;
import org.junit.jupiter.api.Test;

import raccoonman.reterraforged.data.worldgen.preset.settings.MiscellaneousSettings;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine.Habitat;
import raccoonman.reterraforged.world.worldgen.feature.template.TreePlacementEngine.Site;
import static org.junit.jupiter.api.Assertions.*;

class TreePlacementEngineTest {
    private static TreePlacementEngine engine(long seed, int spacing, int clearings, int rarity) {
        return new TreePlacementEngine(seed, 1, spacing, clearings, 80, rarity, true, 3);
    }

    private static List<Site> chunk(TreePlacementEngine e, int i) {
        return e.plan(i % 24 - 12, i / 24 - 12);
    }

    @Test void optionalBiomesRequireAProviderAndKnownPalette() throws Exception {
        String maple = "biomesoplenty:maple_woods";
        assertNull(ForestBiomes.resolve(maple, 23, 0, 0, false, false));
        assertNull(ForestBiomes.resolve("another:maple_woods", 23, 0, 0, true, true));
        assertNull(ForestBiomes.resolve("biomesoplenty:fir_clearing", 23, 0, 0, true, true));
        var pine = ForestBiomes.resolve("regions_unexplored:pine_taiga", 23, 0, 0, false, true);
        assertEquals("regions_unexplored:pine_log", pine.log());
        var sparse = ForestBiomes.resolve("regions_unexplored:sparse_redwoods", 23, 0, 0, false, true);
        assertTrue(sparse.abundance() < ForestBiomes.resolve("regions_unexplored:redwoods", 23, 0, 0, false, true).abundance());
        var shades = new java.util.HashSet<String>();
        try (var data = getClass().getResourceAsStream("/reterraforged/enhanced_trees/palettes.tsv")) {
            var table = new String(data.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
            for (int x = -256; x < 256; x++) {
                var pair = ForestBiomes.resolve(maple, 23, x, 0, true, false);
                assertTrue(table.contains(pair.log() + "\t" + pair.leaves() + "\t"));
                shades.add(pair.leaves());
            }
        }
        assertEquals(3, shades.size());
    }

    @Test void orderAndThreadsDoNotAffectOwnershipOrExclusion() {
        for (int spacing : new int[] {0, 45, 100}) {
            var e = engine(-20261013L, spacing, 35, 50);
            var plans = IntStream.range(0, 576).mapToObj(i -> chunk(e, i)).toList();
            IntStream.range(0, 576).parallel().forEach(i -> assertEquals(plans.get(575 - i), chunk(e, 575 - i)));
            for (int i = 0; i < 576; i++) {
                int cx = i % 24, cz = i / 24;
                assertTrue(plans.get(i).size() <= 16);
                for (Site a : plans.get(i)) {
                    assertEquals(cx - 12, a.x() >> 4);
                    assertEquals(cz - 12, a.z() >> 4);
                    assertTrue(a.heat() > 0 && a.heat() <= 1);
                    for (int z = Math.max(0, cz - 2); z <= Math.min(23, cz + 2); z++) {
                        for (int x = Math.max(0, cx - 2); x <= Math.min(23, cx + 2); x++) {
                            for (Site b : plans.get(z * 24 + x)) {
                                if (a == b) continue;
                                assertTrue(Math.hypot(b.x() - a.x(), b.z() - a.z()) >= a.radius() + b.radius());
                            }
                        }
                    }
                }
            }
        }
    }

    @Test void controlsChangeTheDistribution() {
        var sparse = engine(42719, 100, 35, 78);
        var dense = engine(42719, 0, 35, 78);
        var open = engine(42719, 0, 94, 78);
        var young = engine(42719, 0, 35, 100);
        int a = 0, b = 0, c = 0, veterans = 0;
        for (int i = 0; i < 576; i++) {
            a += chunk(sparse, i).size();
            b += chunk(dense, i).size();
            c += chunk(open, i).size();
            assertTrue(chunk(young, i).stream().noneMatch(s -> s.stage() == 5));
            veterans += (int) chunk(dense, i).stream().filter(s -> s.stage() == 5).count();
        }
        assertTrue(b > a && a > c && c > 0 && veterans > 0);
        assertTrue(new TreePlacementEngine(1, 0, 40, 50, 80, 50, true, 1).plan(0, 0).isEmpty());
        assertNotEquals(sparse.heat(734, -28), engine(42719L + (1L << 32), 100, 35, 78).heat(734, -28));
    }

    @Test void edgeAndTerrainLimits() {
        var e = engine(42, 45, 35, 78);
        var old = new Site(0, 0, 5, 8, 1, 1, 48);
        assertEquals(5, e.stage(old, new Habitat(0, 1, 1, 1, 64, false), 1));
        assertEquals(1, e.stage(old, new Habitat(0, 1, 0, 1, 64, false), 1));
        assertEquals(1, e.stage(old, new Habitat(0, 1, 1, 0, 64, false), 1));
        assertEquals(-1, e.stage(old, new Habitat(0, 1, 1, 1, 64, true), 1));
        assertEquals(-1, e.stage(old, new Habitat(0, 1, 1, 1, 0, false), 1));
        assertEquals(-1, e.stage(old, new Habitat(0.6, 1, 1, 1, 64, false), 1));
    }

    @Test void dryBanksGetMoreTreesThanTheShoreAndMountainsStayPatchy() {
        assertTrue(TreePlacementEngine.waterWeight(1, 0.6) < 0.05);
        assertTrue(TreePlacementEngine.waterWeight(2, 0.6) < 0.4);
        assertEquals(1, TreePlacementEngine.waterWeight(6, 0.6), 0.0001);
        assertEquals(0.6, TreePlacementEngine.waterWeight(16, 0.6), 0.0001);
        var e = engine(42719, 45, 35, 78);
        int guests = 0, planned = 0, mountain = 0;
        for (int i = 0; i < 2048; i++) {
            for (Site a : chunk(e, i)) {
                double weight = TreePlacementEngine.mountainWeight(42719, a.x(), a.z());
                assertTrue(weight >= 0 && weight < 0.4);
                if (weight > 0.25) mountain++;
                if (a.stage() >= 2 && e.guest(a.x(), a.z())) guests++;
                planned++;
            }
        }
        assertTrue(guests > 0 && guests < planned * 0.025);
        assertTrue(mountain > 0 && mountain < planned / 2);
    }

    @Test void rejectsBadProfilesAndResolvesInheritance() throws Exception {
        String valid = "RTF-forest-v1\nBASE - 1-2 30-50 3-5 80-95 80-110\n";
        var profiles = ForestGenome.parse(new BufferedReader(new StringReader(valid + "WIDE BASE 4-4 * * * *")));
        assertEquals(4, profiles.get("WIDE").sample(-2).roots());
        assertEquals(profiles.get("BASE").spread(), profiles.get("WIDE").spread());
        for (String bad : List.of("A A * * * * *", "BASE BASE * * * * *", "A BASE 0-5 * * * *",
                "A BASE * * 6-2 * *", "A UNKNOWN * * * * *")) {
            assertThrows(IllegalArgumentException.class,
                () -> ForestGenome.parse(new BufferedReader(new StringReader(valid + bad))));
        }
        assertNotNull(ForestGenome.sample("ROUND", 1));
        assertEquals(ForestGenome.sample("ROUND", 1), ForestGenome.sample("ROUND", 1));
    }

    @Test void oldPresetsStayOffAndNewSettingsSurviveCopyAndCodec() {
        var s = new MiscellaneousSettings(true, 200, true, false, true, false, true, true, true, true, true, 1, 1);
        var codec = MiscellaneousSettings.CODEC;
        var json = codec.encodeStart(JsonOps.INSTANCE, s).getOrThrow().getAsJsonObject();
        assertFalse(json.has("forestEcosystem"));
        assertFalse(codec.parse(JsonOps.INSTANCE, json).getOrThrow().forestEcosystem);
        s.enhancedTreeLibrary = s.forestEcosystem = s.proceduralTrees = true;
        s.forestSpacing = 71;
        s.forestClearings = 13;
        s.forestObjects = s.forestFloor = s.forestEdges = false;
        s.forestVariation = 47;
        s.oldGrowthRarity = 93;
        var data = codec.encodeStart(JsonOps.INSTANCE, s).getOrThrow();
        var copy = codec.parse(JsonOps.INSTANCE, data).getOrThrow().copy();
        assertEquals(data, codec.encodeStart(JsonOps.INSTANCE, copy).getOrThrow());
        assertTrue(copy.forestEcosystem && copy.enhancedTreeLibrary && copy.proceduralTrees);
        data.getAsJsonObject().addProperty("forestSpacing", 101);
        assertTrue(codec.parse(JsonOps.INSTANCE, data).error().isPresent());
    }
}
