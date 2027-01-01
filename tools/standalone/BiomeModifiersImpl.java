package raccoonman.reterraforged.world.worldgen.biome.modifier.neoforge;

import net.minecraft.core.Registry;
import raccoonman.reterraforged.platform.RegistryUtil;
import raccoonman.reterraforged.registries.RTFRegistries;

public class BiomeModifiersImpl {
    public static String registryNamespace() { return "neoforge"; }
    public static Registry<?> typeRegistry() {
        return RegistryUtil.createRegistry(RTFRegistries.BIOME_MODIFIER_TYPE);
    }
}
