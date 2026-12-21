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
 * Currents require Streams Reflowing, including in Wildlands. Cache the
 * server operator's preference, never the first world's choice of terrain.
 */
public final class RiverCurrentConfig {
	private static final String STREAMS = "streamsreflowing";
	private enum Mode { ON, OFF }
	private static volatile Mode preference;

	private RiverCurrentConfig() {
	}

	public static boolean enabled() {
		return enabled(false);
	}

	public static boolean enabled(boolean wildlands) {
		Mode mode = preference;
		if (mode == null) mode = initialize();
		// Keep the boolean overload for API compatibility. A preset or an old "on"
		// setting must never opt a standalone installation into flowing rivers.
		return mode == Mode.ON;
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
					# With Streams Reflowing installed, auto and on enable river directions.
					# off disables RTF currents. Water stays still without Streams Reflowing.
					riverCurrent=auto
					""");
			} catch (IOException e) {
				RTFCommon.LOGGER.error("Could not write {}", path, e);
			}
		}
		boolean installed = ModLoaderUtil.isLoaded(STREAMS);
		Mode result = installed && !mode.equals("off") && !mode.equals("false") ? Mode.ON : Mode.OFF;
		RTFCommon.LOGGER.info("[RTF Highlands] River current {} (Streams Reflowing installed {}, preference {})", result, installed, mode);
		return result;
	}
}
