package raccoonman.reterraforged.world.current;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.platform.ConfigUtil;
import raccoonman.reterraforged.platform.ModLoaderUtil;

/**
 * Auto enables currents in Wildlands and worlds with Streams Reflowing. Cache the
 * server operator's preference, never the first world's choice of terrain.
 */
public final class RiverCurrentConfig {
	private static final boolean STREAMS = ModLoaderUtil.isLoaded("streamsreflowing");
	private enum Mode { ON, AUTO, OFF }
	private static volatile Mode preference;

	private RiverCurrentConfig() {
	}

	/** Mod presence is fixed for the process. The current itself remains per-world. */
	public static boolean streamsLoaded() {
		return STREAMS;
	}

	public static boolean enabled() {
		return enabled(false);
	}

	public static boolean enabled(boolean wildlands) {
		Mode mode = preference;
		if (mode == null) mode = initialize();
		return mode == Mode.ON || mode == Mode.AUTO && wildlands;
	}

	private static synchronized Mode initialize() {
		if (preference == null) preference = read(ConfigUtil.rtf("rivers.conf"));
		return preference;
	}

	private static Mode read(Path path) {
		String mode = "auto";
		if (Files.exists(path)) {
			try (BufferedReader reader = Files.newBufferedReader(path)) {
				Properties props = new Properties();
				props.load(reader);
				mode = props.getProperty("riverCurrent", mode).trim().toLowerCase(Locale.ROOT);
			} catch (IOException | IllegalArgumentException e) {
				RTFCommon.LOGGER.error("Could not read {}, the river current is on auto", path, e);
			}
		} else {
			try {
				Files.createDirectories(path.getParent());
				Files.writeString(path, """
					# ReTerraForged rivers
					# riverCurrent: auto, on or off. With a current, the water of ReTerraForged's rivers pushes items, boats,
					#   mobs and players downstream towards the river's mouth, and is drawn as flowing water. auto (the
					#   default): in Wildlands or with Streams Reflowing installed. An explicit off also applies to Wildlands.
					riverCurrent=auto
					""");
			} catch (IOException e) {
				RTFCommon.LOGGER.error("Could not write {}", path, e);
			}
		}
		Mode result = switch (mode) {
			case "on", "true" -> Mode.ON;
			case "off", "false" -> Mode.OFF;
			default -> STREAMS ? Mode.ON : Mode.AUTO;
		};
		RTFCommon.LOGGER.info("River current preference {} ({} outside Wildlands)", mode, result == Mode.ON ? "on" : "off");
		return result;
	}
}
