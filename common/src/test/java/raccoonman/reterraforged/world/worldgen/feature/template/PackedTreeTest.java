package raccoonman.reterraforged.world.worldgen.feature.template;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import org.junit.jupiter.api.Test;
import raccoonman.reterraforged.world.worldgen.wildlands.Headwaters;
import static org.junit.jupiter.api.Assertions.*;

class PackedTreeTest {
    @Test
    void everyPackedTreeHasAFittingBand() {
        int count = 0;
        for (var family : TreeGeometry.Family.values()) count += check(family, false);
        count += check(TreeGeometry.Family.ROUND, true);
        assertEquals(2220, count);
    }

    private static int check(TreeGeometry.Family family, boolean clean) {
        Set<TreeGeometry> seen = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int band = 0; band < 6; band++) {
            var shapes = family.fitting(band, clean);
            assertEquals(shapes.size(), shapes.stream().distinct().count());
            seen.addAll(shapes);
        }
        assertFalse(seen.isEmpty());
        return seen.size();
    }

    @Test
    void newRevisionsAreOptIn() {
        assertFalse(Headwaters.OFF.enabled());
        for (int revision = 1; revision <= 9; revision++) {
            var input = JsonParser.parseString("{\"revision\":" + revision + "}");
            var settings = Headwaters.CODEC.parse(JsonOps.INSTANCE, input).getOrThrow();
            assertEquals(revision >= 4, settings.mosaic());
            assertEquals(revision >= 5, settings.alpine());
            assertEquals(revision >= 6, settings.trails());
            assertEquals(revision >= 7, settings.hiking());
            assertEquals(revision >= 8, settings.grove());
            assertEquals(revision == 9, settings.continuousClimate());
            assertEquals(revision >= 3, settings.living());
            var encoded = Headwaters.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow();
            assertEquals(settings, Headwaters.CODEC.parse(JsonOps.INSTANCE, encoded).getOrThrow());
        }
        assertTrue(Headwaters.CODEC.parse(JsonOps.INSTANCE,
            JsonParser.parseString("{\"revision\":10}")).error().isPresent());
    }
}
