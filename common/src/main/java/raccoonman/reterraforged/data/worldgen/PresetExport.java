package raccoonman.reterraforged.data.worldgen;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.commons.io.file.PathUtils;

import com.google.common.collect.ImmutableMap;

import net.minecraft.core.RegistryAccess;
import net.minecraft.data.DataGenerator;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.data.worldgen.compat.CitadelRules;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;

/**
 * Writes a preset as a datapack zip. Used by the preset screen ("Export As Datapack", applying a preset) and by the
 * server test command "rtf exportpreset", so a dedicated server can get the preset datapack without a client. The
 * screens run it off the render thread (LatestTask): it reads only the preset and the registries it is given (frozen
 * worldgen registries), nothing of the client, and the data providers already ran on other threads before.
 */
public final class PresetExport {
	private static final String DATAGEN_PREFIX = "datagen-target-";
	private static final AtomicBoolean SWEPT = new AtomicBoolean();

	private PresetExport() {
	}

	public static void toZip(Preset preset, String presetName, RegistryAccess registryAccess, Path outputPath) throws IOException {
		Path target = outputPath.toAbsolutePath();
		Files.createDirectories(target.getParent());
		// Zip file systems add to existing archives. Give each export a private directory on the
		// destination filesystem and publish the finished archive in one move.
		Path publishDirectory = Files.createTempDirectory(target.getParent(), ".rtf-export-");
		try {
			Path datagenPath = Files.createTempDirectory(DATAGEN_PREFIX);
			try {
				Path datagenOutputPath = datagenPath.resolve("output");
				DataGenerator dataGenerator = Datapacks.makePreset(preset, registryAccess, datagenPath, datagenOutputPath, presetName);
				dataGenerator.run();
				mirrorBiomeModifiers(datagenOutputPath);
				// A pack with Alex's Caves Continued's surface rules wrapper did not load without the mod.
				CitadelRules.unwrapPack(datagenOutputPath);
				Path archive = publishDirectory.resolve("preset.zip");
				copyToZip(datagenOutputPath, archive);
				Files.move(archive, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} finally {
				deleteTempDirectory(datagenPath);
			}
		} finally {
			deleteTempDirectory(publishDirectory);
		}

		RTFCommon.LOGGER.info("Exported datapack to {}", outputPath);
	}

	private static void deleteTempDirectory(Path directory) {
		try {
			PathUtils.deleteDirectory(directory);
		} catch (IOException | UncheckedIOException e) {
			RTFCommon.LOGGER.warn("Could not delete the temporary files of the export in {}", directory, e);
		}
	}

	// Once a game: the data generation folders of exports that never reached their finally (the game was closed or
	// crashed in the middle of one) and are older than maxAgeMillis; a younger one may be another game's export now
	public static void removeOldTemporaryFolders(long maxAgeMillis) {
		if (!SWEPT.compareAndSet(false, true)) {
			return;
		}
		Path temp = Path.of(System.getProperty("java.io.tmpdir"));
		long before = System.currentTimeMillis() - maxAgeMillis;
		try (DirectoryStream<Path> folders = Files.newDirectoryStream(temp, DATAGEN_PREFIX + "*")) {
			for (Path folder : folders) {
				try {
					FileTime modified = Files.getLastModifiedTime(folder);
					if (Files.isDirectory(folder) && modified.toMillis() < before) {
						PathUtils.deleteDirectory(folder);
					}
				} catch (IOException | UncheckedIOException e) {
					// another user's folder, or still open: left alone
				}
			}
		} catch (IOException | UncheckedIOException e) {
			RTFCommon.LOGGER.warn("Could not look for old export folders in {}", temp, e);
		}
	}

	// The biome modifiers in the folders of both loaders: NeoForge reads data/<ns>/neoforge/biome_modifier, the mod's
	// registry on Fabric data/<ns>/forge/biome_modifier, and each skips the other's folder without a word. A pack
	// exported on one loader had no trees, erosion or swamp surface of the preset on the other, and the release file is
	// the NeoForge export. The JSON is the same on both (the types are the mod's own). A namespace that has both
	// folders is left as it is; each loader reads only its own, so nothing applies twice.
	public static void mirrorBiomeModifiers(Path pack) throws IOException {
		Path data = pack.resolve("data");
		if (!Files.isDirectory(data)) {
			return;
		}
		try (DirectoryStream<Path> namespaces = Files.newDirectoryStream(data)) {
			for (Path namespace : namespaces) {
				Path neoforge = namespace.resolve("neoforge").resolve("biome_modifier");
				Path fabric = namespace.resolve("forge").resolve("biome_modifier");
				if (Files.isDirectory(neoforge) && !Files.exists(fabric)) {
					copyFolder(neoforge, fabric);
				} else if (Files.isDirectory(fabric) && !Files.exists(neoforge)) {
					copyFolder(fabric, neoforge);
				}
			}
		}
	}

	private static void copyFolder(Path from, Path to) throws IOException {
		Files.createDirectories(to.getParent());
		PathUtils.copyDirectory(from, to);
	}

	// the path, not a "jar:" URI: the zip provider cuts such a URI at its first "!/", and Path.toUri does not escape "!".
	// With a folder whose name ends in "!" (an instance "Pack!", a Windows user "Name!" for the temporary files) the zip
	// was written to the path before it, and the export or the preset of every new world failed
	static void copyToZip(Path input, Path output) throws IOException {
		Map<String, String> env = ImmutableMap.of("create", "true");
		try (FileSystem fs = FileSystems.newFileSystem(output, env)) {
			PathUtils.copyDirectory(input, fs.getPath("/"), StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
