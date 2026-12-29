package raccoonman.reterraforged.data.worldgen;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.nio.file.*;
import net.minecraft.data.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.Biome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;
import raccoonman.reterraforged.world.worldgen.wildlands.TrailBiomes;

class TrailDataTest {
    @Test void export(@TempDir Path temp) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var access=net.minecraft.data.registries.VanillaRegistries.createWorldLookup();
        var ops=access.createSerializationContext(JsonOps.INSTANCE);
        var pack=new PackOutput(temp);
        new TrailData(pack,access).run(CachedOutput.NO_CACHE).join();
        assertEquals(108,TrailBiomes.SITES.size());
        var floors=new java.util.HashSet<raccoonman.reterraforged.world.worldgen.wildlands.GroveFloor>();
        for(var site:TrailBiomes.SITES.values()) {
            var floor=raccoonman.reterraforged.world.worldgen.wildlands.GroveFloor.of(site);
            assertTrue(floors.add(floor),site.id().toString());
            assertTrue(floor.ceiling()>=1 && floor.ceiling()<=5);
            var path=pack.createRegistryElementsPathProvider(Registries.BIOME).json(site.id().identifier());
            var json=JsonParser.parseString(Files.readString(path));
            var biome=Biome.DIRECT_CODEC.parse(ops,json).getOrThrow();
            assertFalse(biome.getGenerationSettings().features().isEmpty());
        }
    }
}
