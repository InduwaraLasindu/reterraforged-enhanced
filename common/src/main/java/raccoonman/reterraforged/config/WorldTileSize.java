package raccoonman.reterraforged.config;

import java.io.IOException;
import java.io.Reader;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

import org.jetbrains.annotations.Nullable;

import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import raccoonman.reterraforged.RTFCommon;

/**
 * The tile size a world was made with. Erosion runs per tile, so another size (another server's performance.conf, an
 * edited one) put seams between the chunks made before and after. The first start of a world writes the configured
 * size into the world's folder; later starts take it from there, and the config applies to new worlds only. A world
 * made before this has no file: it gets the configured size, as it always did, and keeps it from then on.
 *
 * A small JSON file rather than SavedData: its API changes between Minecraft versions, a file in the world's folder
 * does not. Previews and random states made outside a ChunkMap know no world: they take the config (or the running
 * world's size, current).
 */
public final class WorldTileSize {
	/** In the world's folder, next to level.dat */
	public static final String FILE = "reterraforged/generation.json";
	private static final String KEY = "tileSize";

	// the running world's: every dimension asks, the file is read once and the line logged once
	@Nullable
	private static Path cachedDir;
	private static int cachedSize;

	private WorldTileSize() {
	}

	/** The tile size of the level's world (a server level a ChunkMap set up) */
	public static int of(ServerLevel level, int configured) {
		return of(level.getServer().getWorldPath(LevelResource.ROOT), configured);
	}

	/** The tile size of the world in this folder: the stored one, else the configured one, stored */
	public static synchronized int of(Path worldDir, int configured) {
		Path dir = worldDir.toAbsolutePath().normalize();
		if (dir.equals(cachedDir)) {
			return cachedSize;
		}
		int size = resolve(dir.resolve(FILE), clamp(configured));
		cachedDir = dir;
		cachedSize = size;
		return size;
	}

	/** The running world's tile size if one was resolved, else the configured one (a random state made outside a ChunkMap) */
	public static synchronized int current(int configured) {
		return cachedDir != null ? cachedSize : configured;
	}

	/** The world stopped: the next one is read from its own folder */
	public static synchronized void clear() {
		cachedDir = null;
	}

	private static int resolve(Path file, int configured) {
		try {
			int stored;
			try (Reader reader = Files.newBufferedReader(file); JsonReader json = new JsonReader(reader)) {
				stored = read(json);
			} catch (NoSuchFileException e) {
				// A dangling symlink is existing metadata with an unavailable target.
				if (!Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) {
					throw e;
				}
				write(file, configured);
				return configured;
			}
			if (stored != configured) {
				RTFCommon.LOGGER.info("[RTF] this world was made with tileSize {}: performance.conf's {} applies to new worlds only", stored, configured);
			}
			return stored;
		} catch (IOException | IllegalArgumentException | IllegalStateException e) {
			throw new IllegalStateException("Could not read or store ReTerraForged generation metadata at " + file
				+ ". Restore the original generation.json from a backup or make the world directory writable.", e);
		}
	}

	private static int read(JsonReader json) throws IOException {
		int size = 0;
		json.beginObject();
		while (json.hasNext()) {
			if (!KEY.equals(json.nextName())) {
				json.skipValue();
				continue;
			}
			if (size != 0 || json.peek() != JsonToken.NUMBER) {
				throw new IOException("Expected one numeric " + KEY);
			}
			String value = json.nextString();
			if (!value.matches("[1-9][0-9]*")) {
				throw new IOException("Expected an integer " + KEY);
			}
			size = Integer.parseInt(value);
			if (size > PerformanceConfig.MAX_TILE_SIZE) {
				throw new IOException("Unsupported " + KEY + ": " + size);
			}
		}
		json.endObject();
		if (size == 0 || json.peek() != JsonToken.END_DOCUMENT) {
			throw new IOException("Missing " + KEY + " or unexpected trailing metadata");
		}
		return size;
	}

	private static void write(Path file, int size) throws IOException {
		Files.createDirectories(file.getParent());
		// World startup owns Minecraft's session lock. Publish only a complete file, with a
		// temporary name unique to this write, before the first persistent chunk can be made.
		Path temp = Files.createTempFile(file.getParent(), "generation-", ".tmp");
		try {
			try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
				ByteBuffer data = StandardCharsets.UTF_8.encode("{\"" + KEY + "\":" + size + "}\n");
				while (data.hasRemaining()) {
					channel.write(data);
				}
				channel.force(true);
			}
			Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE);
		} finally {
			Files.deleteIfExists(temp);
		}
	}

	private static int clamp(int size) {
		return Math.max(1, Math.min(PerformanceConfig.MAX_TILE_SIZE, size));
	}
}
