package raccoonman.reterraforged.world.worldgen.feature.template;

import org.junit.jupiter.api.Test;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;
import static org.junit.jupiter.api.Assertions.*;

class TrailPaletteTest {
    @Test void plantingPatterns() {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var signatures=new java.util.HashSet<Integer>();
        for(var site:TrailBiomes.SITES.values()) {
            var palette=TrailPalette.of(site);
            assertNotNull(palette);
            int hash=1;
            for(int i=-100;i<=100;i++) {
                double sample=palette.density(site,75,3*i,7*i,.84);
                assertTrue(sample>=0 && sample<=1);
                hash=31*hash+(int)(sample*100);
            }
            assertTrue(signatures.add(hash),site.id().toString());
        }
        assertEquals(108,signatures.size());
    }
}
