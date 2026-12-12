package raccoonman.reterraforged.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WorldTileSizeTest {
	@TempDir
	Path world;

	@AfterEach
	void clear() {
		WorldTileSize.clear();
	}

	// a new world, or one made before the file: the config's size, stored
	@Test
	void theFirstStartStoresTheConfiguredSize() throws IOException {
		assertEquals(4, WorldTileSize.of(this.world, 4));
		Path file = this.world.resolve(WorldTileSize.FILE);
		assertTrue(Files.readString(file).contains("\"tileSize\":4"));
	}

	// another machine's or an edited performance.conf: no seams, the world keeps its size
	@Test
	void laterStartsKeepTheWorldsSize() {
		WorldTileSize.of(this.world, 2);
		WorldTileSize.clear();
		assertEquals(2, WorldTileSize.of(this.world, 5));
	}

	@Test
	void everyDimensionGetsTheSameSize() {
		assertEquals(3, WorldTileSize.of(this.world, 3));
		assertEquals(3, WorldTileSize.of(this.world, 1));
		assertEquals(3, WorldTileSize.current(1));
	}

	// a random state outside a ChunkMap with no world running: the config
	@Test
	void withoutAWorldTheConfigApplies() {
		assertEquals(4, WorldTileSize.current(4));
	}

	@Test
	void invalidMetadataFailsWithoutChangingIt() throws IOException {
		Path file = this.world.resolve(WorldTileSize.FILE);
		Files.createDirectories(file.getParent());
		for (String invalid : new String[] {"{tileSize:", "{tileSize:4}", "{\"tileSize\":9}",
			"{\"tileSize\":1.5}", "{\"tileSize\":\"2\"}", "{\"tileSize\":2,\"tileSize\":3}", "{}"}) {
			Files.writeString(file, invalid);
			IllegalStateException failure = assertThrows(IllegalStateException.class, () -> WorldTileSize.of(this.world, 3));
			assertTrue(failure.getMessage().contains(file.toString()));
			assertEquals(invalid, Files.readString(file));
		}
		Files.writeString(file, "{\"tileSize\":2}");
		assertEquals(2, WorldTileSize.of(this.world, 5));
	}

	@Test
	void firstStartFailsWhenMetadataCannotBeStored() throws IOException {
		Path parent = this.world.resolve(WorldTileSize.FILE).getParent();
		Files.writeString(parent, "file occupying the metadata directory");
		assertThrows(IllegalStateException.class, () -> WorldTileSize.of(this.world, 3));
		assertEquals("file occupying the metadata directory", Files.readString(parent));
	}
}
