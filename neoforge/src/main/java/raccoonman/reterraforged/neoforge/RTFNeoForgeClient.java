package raccoonman.reterraforged.neoforge;

class RTFNeoForgeClient {

	// another server must not keep this world's altitude cooling scale (the client thread's own, AltitudeCooling)
	static void registerEvents() {
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> net.minecraft.client.Minecraft.getInstance().execute(raccoonman.reterraforged.world.worldgen.AltitudeCooling::clearClient));
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) -> net.minecraft.client.Minecraft.getInstance().execute(raccoonman.reterraforged.world.current.RiverCurrentClient::clear));
		// the river current is kept for the client's level only, and its loaded chunks (RiverCurrentClient)
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientTickEvent.Post event) -> raccoonman.reterraforged.world.current.RiverCurrentClient.tick(net.minecraft.client.Minecraft.getInstance().level));
		net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.level.ChunkEvent.Unload event) -> {
			if (event.getLevel().isClientSide()) {
				raccoonman.reterraforged.world.current.RiverCurrentClient.unload(event.getLevel(), event.getChunk().getPos().x(), event.getChunk().getPos().z());
			}
		});
	}
}
