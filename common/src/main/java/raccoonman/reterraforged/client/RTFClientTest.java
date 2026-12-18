package raccoonman.reterraforged.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.LevelBasedPermissionSet;
import net.minecraft.tags.StructureTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.world.worldgen.wildlands.Field;
import raccoonman.reterraforged.client.gui.screen.createworld.RTFCreateWorld;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetConfigScreen;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetListPage.PresetEntry;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;
import raccoonman.reterraforged.client.gui.widget.WidgetList;

/**
 * Client check for tools/clienttest.sh, only with -Drtf.clienttest=&lt;world folder name&gt;: opens the preset screen
 * (with the live preview) and takes a screenshot, then loads that world (a copy of the server test world), flies to
 * the highest mountain, a desert and a river nearby, takes a screenshot at each and quits. Called every client tick.
 */
public final class RTFClientTest {
	private static final String WORLD = System.getProperty("rtf.clienttest");
	// tools/showcase.sh (pictures for the README, with shaders): evening sun and lower cameras
	private static final boolean SHOWCASE = Boolean.getBoolean("rtf.showcase");
	private static final boolean TREE_GALLERY = Boolean.getBoolean("rtf.treeGallery");
	// a button press as if made with the keyboard (Enter)
	private static final KeyEvent PRESS = new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false);
	// tools/clienttest.sh with BIOMES="biomesoplenty:lavender_field,...": one more screenshot in each of these biomes
	private static final String BIOMES = System.getProperty("rtf.clientbiomes", "");
	// SPOTS="3260,1160;3608,922": a screenshot looking down at each of these places (pits found by "rtf holes");
	// "x,z,distance,pitch" sets the camera
	private static final String SPOTS = System.getProperty("rtf.clientspots", "");
	private static final Set<String> CONFIRM_KEYS = Set.of("gui.proceed", "gui.yes", "gui.continue", "selectWorld.backupJoinSkipButton");
	private static int step;
	private static int wait;
	private static int shot;
	private static int captureProbes;
	private static int settledProbes;
	private static float[][] spots;
	private static CompletableFuture<float[][]> search;

	private RTFClientTest() {
	}

	public static void tick(Minecraft mc) {
		if (WORLD == null || WORLD.isEmpty()) return;
		try {
			// tools/clienttest.sh <loader> gui|widgets: a world made through the screens with mouse clicks (RTFGuiTest),
			// every widget of the settings pages used (RTFWidgetTest)
			if (WORLD.equals("gui")) RTFGuiTest.tick(mc);
			else if (WORLD.equals("widgets")) RTFWidgetTest.tick(mc);
			else run(mc);
		} catch (Throwable t) {
			RTFCommon.LOGGER.error("[RTF clienttest] failed", t);
			mc.stop();
		}
	}

	private static void run(Minecraft mc) {
		if (wait > 0) {
			wait--;
			return;
		}
		switch (step) {
			case 0 -> {
				if (mc.gui.screen() instanceof TitleScreen title) {
					mc.options.renderDistance().set(TREE_GALLERY ? 13 : 16);
					if (TREE_GALLERY) {
						step = 4;
						return;
					}
					CreateWorldScreen.openFresh(mc, () -> mc.gui.setScreen(title));
					next(60);
				} else if (mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().equals("LoadingErrorScreen")) {
					// NeoForge: mods with loading warnings (the deprecated logoFile of other mods, 26.2+) show a screen that waits
					// for "Proceed": the test waited for the title screen until the watchdog stopped it
					mc.gui.setScreen(new TitleScreen());
				}
			}
			case 1 -> {
				// the Default preset's export runs in the background: its waiting screen first
				if (mc.gui.screen() instanceof CreateWorldScreen create && !RTFCreateWorld.isExporting(create)) {
					mc.gui.setScreen(new PresetConfigScreen(create));
					next(40);
				}
			}
			case 2 -> {
				// select the first preset ("Default") and go to its settings page with the live preview
				if (mc.gui.screen() instanceof PresetConfigScreen screen) {
					if (selectFirstPreset(screen)) screen.nextButton.onPress(PRESS);
					else RTFCommon.LOGGER.warn("[RTF clienttest] no preset in the list");
				}
				next(200);
			}
			case 3 -> {
				shoot(mc, "preset-screen");
				mc.gui.setScreen(new TitleScreen());
				checkPresetSave();
				next(20);
			}
			case 4 -> {
				mc.createWorldOpenFlows().openWorld(WORLD, () -> {
					RTFCommon.LOGGER.error("[RTF clienttest] could not open world {}", WORLD);
					mc.stop();
				});
				next(20);
			}
			case 5 -> {
				// "experimental settings" / backup questions when loading the world: answer yes
				if (mc.player == null) {
					confirm(mc.gui.screen());
					wait = 10;
					return;
				}
				if (search == null) {
					// searched on the server thread, the client keeps rendering meanwhile
					MinecraftServer server = mc.getSingleplayerServer();
					search = server.submit(() -> findSpots(server));
				}
				if (!search.isDone()) return;
				spots = search.join();
				command(mc, "gamemode spectator");
				command(mc, TREE_GALLERY ? "time set 2200" : SHOWCASE ? "time set 10500" : "time set 6000");
				command(mc, "weather clear");
				// the time stops: doDaylightCycle up to 1.21.10, advance_time since 1.21.11 (the other one just fails)
				command(mc, "gamerule doDaylightCycle false");
				command(mc, "gamerule advance_time false");
				if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle();
				if (!TREE_GALLERY) mc.options.cloudStatus().set(CloudStatus.OFF);
				next(20);
			}
			default -> {
				int i = step - 6;
				if (i < spots.length * 2) {
					float[] spot = spots[i / 2];
					if (i % 2 == 0) {
						if (TREE_GALLERY && i == 38) command(mc, "effect give @s minecraft:night_vision 240 0 true");
						captureProbes = settledProbes = 0;
						command(mc, String.format(java.util.Locale.ROOT, "tp @s %.1f %.1f %.1f %.1f %.1f", spot[0], spot[1], spot[2], spot[3], spot[4]));
						next(Integer.getInteger("rtf.showcase.wait", 500)); // chunks around the new place are generated and rendered (far ones too, with Distant Horizons)
					} else {
						if (!SHOWCASE && !readyToCapture(mc, spot, names[i / 2])) return;
						shoot(mc, names[i / 2]);
						next(20);
					}
				} else {
					RTFCommon.LOGGER.info("[RTF clienttest] done, {} screenshots", shot);
					mc.stop();
				}
			}
		}
	}

	private static String[] names = { "mountains", "desert", "river", "overview", "village" };

	// The standard cameras face north. Check the foreground without asking the
	// server to generate anything or requiring chunks beyond vanilla view distance.
	private static boolean readyToCapture(Minecraft mc, float[] spot, String name) {
		int cx = Mth.floor(spot[0]) >> 4;
		int cz = Mth.floor(spot[2]) >> 4;
		int depth = Math.clamp(mc.options.getEffectiveRenderDistance() - 2, 1, 12);
		int width = Math.min(4, depth / 2);
		int missing = 0;
		int forwardX = TREE_GALLERY ? Math.round(-Mth.sin(spot[3] * Mth.DEG_TO_RAD)) : 0;
		int forwardZ = TREE_GALLERY ? Math.round(Mth.cos(spot[3] * Mth.DEG_TO_RAD)) : -1;
		for (int forward = 0; forward <= depth; forward++) {
			for (int side = -width; side <= width; side++) {
				int x = cx + forwardX * forward + forwardZ * side;
				int z = cz + forwardZ * forward - forwardX * side;
				// ClientLevel.hasChunk always returns true in 26.4. Disable the empty chunk fallback.
				if (mc.level == null || mc.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) == null) {
					missing++;
				}
			}
		}
		boolean settled = mc.levelRenderer.hasRenderedAllSections();
		settledProbes = missing == 0 && settled ? settledProbes + 1 : 0;
		if (settledProbes >= (TREE_GALLERY ? 11 : 3)) {
			RTFCommon.LOGGER.info("[RTF clienttest] {} ready after {} terrain probes", name, captureProbes + 1);
			return true;
		}
		if (++captureProbes >= 110) {
			// Keep a diagnostic image, but do not certify a partial view.
			RTFCommon.LOGGER.error("[RTF clienttest] FAIL {} did not settle ({} missing chunks, render queue empty: {})", name, missing, settled);
			return true;
		}
		wait = 9;
		return false;
	}

	private static void next(int ticks) {
		step++;
		wait = ticks;
	}

	private static void shoot(Minecraft mc, String name) {
		Screenshot.grab(mc.gameDirectory, "rtf-" + name + ".png", mc.gameRenderer.mainRenderTarget(), 1, (message) -> {
			RTFCommon.LOGGER.info("[RTF clienttest] {}", message.getString());
		});
		shot++;
	}

	// a preset saved as the preset screen saves it (PresetEntry.save): the whole file, no temporary file left, read back
	private static void checkPresetSave() {
		PresetEntry entry = new PresetEntry(Component.literal("rtf-clienttest-save"), Presets.makeLegacyDefault(), false, (b) -> {});
		java.nio.file.Path path = entry.getPath();
		try {
			entry.save();
			boolean temp = java.nio.file.Files.exists(path.resolveSibling(path.getFileName() + ".tmp"));
			try (java.io.Reader reader = java.nio.file.Files.newBufferedReader(path)) {
				boolean read = Preset.DIRECT_CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseReader(reader)).result().isPresent();
				if (read && !temp) RTFCommon.LOGGER.info("[RTF clienttest] preset save PASS ({} bytes)", java.nio.file.Files.size(path));
				else RTFCommon.LOGGER.error("[RTF clienttest] preset save FAIL: read back {}, temporary file left {}", read, temp);
			}
			java.nio.file.Files.deleteIfExists(path);
		} catch (Exception e) {
			RTFCommon.LOGGER.error("[RTF clienttest] preset save FAIL", e);
		}
	}

	// selects the first preset in the list like a mouse click does (the next page needs the list selection)
	private static boolean selectFirstPreset(Screen screen) {
		for (GuiEventListener child : screen.children()) {
			if (child instanceof WidgetList<?> list && selectFirstPreset(list)) return true;
		}
		return false;
	}

	private static <T extends AbstractWidget> boolean selectFirstPreset(WidgetList<T> list) {
		for (WidgetList.Entry<T> entry : list.children()) {
			if (entry.getWidget() instanceof PresetEntry preset) {
				list.setSelected(entry);
				preset.onPress(PRESS);
				return true;
			}
		}
		return false;
	}

	static void confirm(Screen screen) {
		if (screen == null) return;
		for (var child : screen.children()) {
			if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents contents && CONFIRM_KEYS.contains(contents.getKey())) {
				RTFCommon.LOGGER.info("[RTF clienttest] pressing {} on {}", contents.getKey(), screen.getClass().getSimpleName());
				button.onPress(PRESS);
				return;
			}
		}
	}

	private static void command(Minecraft mc, String command) {
		MinecraftServer server = mc.getSingleplayerServer();
		server.execute(() -> {
			ServerPlayer player = server.getPlayerList().getPlayer(mc.player.getUUID());
			server.getCommands().performPrefixedCommand(player.createCommandSourceStack().withPermission(LevelBasedPermissionSet.OWNER), command);
		});
	}

	// camera spots: x, y, z, yaw, pitch
	private static float[][] findSpots(MinecraftServer server) {
		ServerLevel level = server.overworld();
		var gen = level.getChunkSource().getGenerator();
		var rs = level.getChunkSource().randomState();
		BlockPos spawn = level.getRespawnData().pos();
		if (TREE_GALLERY) return treeGallerySpots(level, spawn);

		int bestX = spawn.getX(), bestZ = spawn.getZ(), bestY = Integer.MIN_VALUE;
		for (int x = -1536; x <= 1536; x += 64) {
			for (int z = -1536; z <= 1536; z += 64) {
				int y = gen.getFirstFreeHeight(spawn.getX() + x, spawn.getZ() + z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
				if (y > bestY) {
					bestY = y;
					bestX = spawn.getX() + x;
					bestZ = spawn.getZ() + z;
				}
			}
		}
		RTFCommon.LOGGER.info("[RTF clienttest] highest point {} {} {}", bestX, bestY, bestZ);
		float[] mountains = SHOWCASE ? lookAt(bestX, bestY, bestZ, 300, 4) : lookAt(bestX, bestY, bestZ, 160, 25);
		float[] desert = biomeSpot(level, spawn, Biomes.DESERT);
		float[] river = biomeSpot(level, spawn, Biomes.RIVER);
		int sy = gen.getFirstFreeHeight(spawn.getX(), spawn.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, rs);
		float[] overview = { spawn.getX(), Math.min(sy + (SHOWCASE ? 40 : 80), level.getMaxY() - 9), spawn.getZ() + 160, 180, SHOWCASE ? 12 : 30 };
		// the nearest village, from above: its houses on the terrain and its streets
		float[] village = overview;
		BlockPos villagePos = level.findNearestMapStructure(StructureTags.VILLAGE, spawn, 100, false);
		if (villagePos != null) {
			int vy = gen.getFirstFreeHeight(villagePos.getX(), villagePos.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, rs);
			RTFCommon.LOGGER.info("[RTF clienttest] village at {} {} {}", villagePos.getX(), vy, villagePos.getZ());
			village = lookAt(villagePos.getX(), vy, villagePos.getZ(), 70, 40);
		}
		if (SHOWCASE) {
			return showcaseSpots(level, spawn, mountains, overview, village);
		}
		List<float[]> list = new ArrayList<>(List.of(mountains, desert != null ? desert : overview, river != null ? river : overview, overview, village));
		List<String> named = new ArrayList<>(List.of("mountains", "desert", "river", "overview", "village"));
		for (String id : BIOMES.split(",")) {
			if (id.isBlank()) continue;
			float[] spot = biomeSpot(level, spawn, ResourceKey.create(Registries.BIOME, Identifier.parse(id.trim())));
			if (spot == null) continue;
			list.add(spot);
			named.add(id.trim().replace(':', '-'));
		}
		for (String spot : SPOTS.split(";")) {
			// "x,z" or "x,z,distance,pitch"
			String[] xz = spot.trim().split(",");
			if (xz.length != 2 && xz.length != 4) continue;
			int x = Integer.parseInt(xz[0]), z = Integer.parseInt(xz[1]);
			int y = gen.getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, level, rs);
			list.add(xz.length == 4 ? lookAt(x, y, z, Integer.parseInt(xz[2]), Float.parseFloat(xz[3])) : lookAt(x, y, z, 40, 50));
			named.add("spot_" + x + "_" + z);
		}
		names = named.toArray(String[]::new);
		return list.toArray(float[][]::new);
	}

    private static float[][] treeGallerySpots(ServerLevel level, BlockPos spawn) {
        var source = level.getChunkSource();
        var state = (raccoonman.reterraforged.world.worldgen.RTFRandomState) (Object) source.randomState();
        var ctx = state.generatorContext();
        var map = ctx.generator.getHeightmap();
        for (int[] site : new int[][]{{5296,2816},{6385,-2128},{1505,266},{2980,1613},{2840,872},{2080,1112},{1720,-448},{3472,200},{1240,272},{880,-120},{744,-1128},{1168,360},{2673,1146}}) {
            int x=site[0], z=site[1];
            level.getChunk(x >> 4,z >> 4);
            int y=level.getHeight(Heightmap.Types.WORLD_SURFACE,x,z)-1;
            RTFCommon.LOGGER.info("[Tour] reopened site {} {} {} {} cave {}",x,y,z,level.getBlockState(new BlockPos(x,y,z)),level.getBlockState(new BlockPos(x,1,z)));
        }
        if (map.landforms() == null || !state.preset().miscellaneous().enhancedTreeLibrary)
            throw new IllegalStateException("Wildlands is not active in the saved world");
        var sample = new raccoonman.reterraforged.world.worldgen.cell.Cell();
        List<float[]> shots = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int peak = -1000, px = 0, pz = 0, basins = 0, hills = 0, channels = 0;
        var tarn = map.landforms().basin(map, spawn.getX(), spawn.getZ());
        int score = -100000;
        for (int dx = -4032; dx <= 4032; dx += 32) for (int dz = -4032; dz <= 4032; dz += 32) {
            int x = spawn.getX() + dx, z = spawn.getZ() + dz;
            map.applyGroundColumn(sample.reset(), x, z);
            int y = ctx.levels.scale(sample.height);
            if (sample.terrain.isRiver()) channels++;
            if (y > 160) hills++;
            if (y > peak && !sample.terrain.isVolcano()) { peak = y; px = x; pz = z; }
            if (dx % 224 == 0 && dz % 224 == 0) {
                var lake = map.landforms().basin(map, x, z);
                if (lake.water() > 0) {
                    basins++;
                    int quality = (int) (lake.rx() + lake.rz()) - Math.abs(126 - lake.water()) / 2;
                    map.applyGroundColumn(sample.reset(), lake.cx(), lake.cz() - 82);
                    quality += Math.min(82, ctx.levels.scale(sample.height) - lake.water());
                    if (quality > score) { score = quality; tarn = lake; }
                }
            }
        }
        RTFCommon.LOGGER.info("[Wildlands] 64009 samples, {} high, {} channels, peak {} at {} {}, {} tarns in 1369 regions", hills, channels, peak, px, pz, basins);
        if (basins == 0 || channels == 0 || peak < 146) throw new IllegalStateException("No drainage or mountains");
        addTreeShot(level, shots, labels, "summit", px, peak - 49, pz, 0, 113, 50);
        addTreeShot(level, shots, labels, "rock-face", px, peak - 30, pz, 78, 0, 15);
        addTreeShot(level, shots, labels, "cirque", px, peak - 48, pz, -103, 0, 67);
        level.getChunk(tarn.cx() >> 4, tarn.cz() >> 4);
        BlockPos centre = new BlockPos(tarn.cx(), tarn.water(), tarn.cz());
        RTFCommon.LOGGER.info("[Wildlands] {} centre {}", tarn, level.getBlockState(centre));
        addTreeShot(level, shots, labels, "mountain-lake", tarn.cx(), tarn.water(), tarn.cz(), 0, 86, 43);
        addTreeShot(level, shots, labels, "tarn-shore", tarn.cx(), tarn.water() + 9, tarn.cz(), (int) tarn.rx() + 18, 0, 11);
        List<ResourceKey<Biome>> targets = List.of(Biomes.BADLANDS, Biomes.DESERT, Biomes.RIVER, Biomes.STONY_SHORE,
            Biomes.BEACH, Biomes.PLAINS, Biomes.MEADOW, Biomes.CHERRY_GROVE, Biomes.OLD_GROWTH_PINE_TAIGA,
            Biomes.FLOWER_FOREST, Biomes.FOREST, Biomes.TAIGA, Biomes.SAVANNA, Biomes.BIRCH_FOREST, Biomes.SWAMP, Biomes.JUNGLE);
        for (ResourceKey<Biome> biome : targets) {
            if (shots.size() >= 19) break;
            Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d(b -> b.is(biome),
                spawn.atY(level.getSeaLevel() + 8), 7400, 40, 4096);
            if (found == null) continue;
            int x = found.getFirst().getX(), z = found.getFirst().getZ();
            String name = biome.identifier().getPath().replace('_', '-');
            if (biome == Biomes.BADLANDS || biome == Biomes.DESERT) {
                int best = -1, bx = x, bz = z;
                for (int a = -9; a <= 9; a++) for (int b = -9; b <= 9; b++) {
                    int i = Math.floorDiv(x, 112) + a, j = Math.floorDiv(z, 112) + b;
                    long salt = Field.hash(ctx.seed.root() + 46L, i, j);
                    int u = 112*i + 40 + (int) (Field.unit(salt, 5, 3) * 32);
                    int v = 112*j + 40 + (int) (Field.unit(salt, 6, 1) * 32);
                    map.applyColumn(sample.reset(), u, v, true);
                    int y = ctx.levels.scale(sample.height);
                    if (sample.biome != raccoonman.reterraforged.world.worldgen.cell.biome.type.BiomeType.DESERT ||
                        y <= ctx.levels.waterY + 5 || y > ctx.levels.waterY + 45 || sample.riverMask < 0.64 ||
                        !((raccoonman.reterraforged.mixin.ServerLevelBiomeAccessor) level).reterraforged$uncachedBiomeResolver().getNoiseBiome(u >> 2, y >> 2, v >> 2).is(biome)) continue;
                    double angle = Field.unit(salt, 2, 3) * Math.PI;
                    int quality = (int) (Field.unit(salt, 9, 9) * 30) + (Field.unit(salt, 7, 8) < 0.54 ? 100 : 0)
                        + (int) (55 * Math.abs(Math.cos(angle))) + (Field.unit(salt, 0, 9) > 0.22 ? 19 : 0);
                    if (quality > best) { bx = u; bz = v; best = quality; }
                }
                x = bx; z = bz;
                RTFCommon.LOGGER.info("[Wildlands] {} fin score {} at {} {}", name, best, x, z);
            } else if (biome == Biomes.MEADOW || biome == Biomes.FLOWER_FOREST || biome == Biomes.PLAINS ||
                    biome == Biomes.OLD_GROWTH_PINE_TAIGA || biome == Biomes.CHERRY_GROVE) {
                int best = -10000, bx = x, bz = z;
                var resolver = ((raccoonman.reterraforged.mixin.ServerLevelBiomeAccessor) level).reterraforged$uncachedBiomeResolver();
                for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) {
                    int u = x + a*32, v = z + b*32;
                    map.applyGroundColumn(sample.reset(), u, v);
                    int top = ctx.levels.scale(sample.height);
                    if (top < ctx.levels.waterY + 5 || !resolver.getNoiseBiome(u >> 2, top >> 2, v >> 2).is(biome)) continue;
                    int quality = 0;
                    for (int sign : new int[]{-1,1}) for (int side : new int[]{0,1}) {
                        int i = u + sign * side * 39, j = v + sign * (1-side) * 39;
                        map.applyGroundColumn(sample.reset(), i, j);
                        int y = ctx.levels.scale(sample.height);
                        quality += (resolver.getNoiseBiome(i >> 2, y >> 2, j >> 2).is(biome) ? 30 : 0) - Math.abs(y - top);
                    }
                    if (quality > best) { best = quality; bx = u; bz = v; }
                }
                x = bx; z = bz;
            }
            int y = source.getGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                level, source.randomState());
            int target = y + (biome == Biomes.BADLANDS || biome == Biomes.DESERT ? 18 : 4);
            addTreeShot(level, shots, labels, name, x, target, z, 0, 88, biome == Biomes.RIVER ? 57 : biome == Biomes.MEADOW ? 25 : biome == Biomes.DESERT ? 18 : biome == Biomes.BADLANDS ? 25 : 33);
            if (shots.size() < 19 && (biome == Biomes.BADLANDS || biome == Biomes.RIVER || biome == Biomes.MEADOW || biome == Biomes.CHERRY_GROVE))
                addTreeShot(level, shots, labels, name + "-detail", x, target, z, biome == Biomes.BADLANDS ? 0 : -32, biome == Biomes.BADLANDS ? -61 : 0, biome == Biomes.MEADOW ? 3 : biome == Biomes.BADLANDS ? -9 : 6);
        }
        while (shots.size() < 19) addTreeShot(level, shots, labels, "foothills-" + shots.size(),
            px, peak - 58, pz, 0, -30 - shots.size() * 5, 66);
        int x = 0, y = 0, z = 0, bestAir = -1;
        for (int attempt = 0; attempt < 14 && bestAir < 234; attempt++) {
            var cave = raccoonman.reterraforged.world.worldgen.wildlands.Caverns.at(ctx.seed.root(),
                ctx.levels.waterY, level.getMinY(), spawn.getX() + 256 * (attempt % 4), spawn.getZ() + 256 * (attempt / 4));
            int u = cave.cx(), v = cave.cz(), mid = cave.y() + 2;
            level.getChunk(u >> 4, v >> 4);
            BlockPos pivot = new BlockPos(u, mid, v);
            int air = 0;
            for (int dx = -15; dx <= 15; dx += 5) for (int dy = -6; dy <= 12; dy += 4)
                for (int dz = -15; dz <= 15; dz += 5)
                    if (level.getBlockState(pivot.offset(dx,dy,dz)).isAir()) air++;
            RTFCommon.LOGGER.info("[Wildlands] chamber {} {} {} biome {} centre {} air {}/245", u,mid,v,
                level.getBiome(pivot).unwrapKey(), level.getBlockState(pivot),air);
            if (air <= bestAir) continue;
            for (int dx = 20; dx >= -12; dx -= 4) {
                BlockPos cam = pivot.offset(dx, 1, 0);
                boolean clear = true;
                for (int step = -6; step <= 1; step++)
                    for (int h = -1; h <= 2; h++)
                        if (!level.getBlockState(cam.offset(step,h,0)).isAir()) clear = false;
                if (!clear) continue;
                x = cam.getX(); y = cam.getY(); z = cam.getZ(); bestAir = air; break;
            }
        }
        if (bestAir < 0) throw new IllegalStateException("No open cavern camera");
        RTFCommon.LOGGER.info("[Wildlands] vault {} {} {} centre {} air {}", x,y,z,level.getBlockState(new BlockPos(x,y,z)),bestAir);
        shots.add(new float[]{x + 0.5F, y, z + 0.5F, 90.0F, 8.0F});
        labels.add("20-vault");
        names = labels.toArray(String[]::new);
        return shots.toArray(float[][]::new);
    }

	private static void addTreeShot(ServerLevel level, List<float[]> shots, List<String> labels, String name,
			int x, int targetY, int z, int dx, int dz, int rise) {
		int cameraX = x + dx;
		int cameraZ = z + dz;
		// A biome lookup does not load its chunks. Load the camera column before
		// reading its real surface, so a distant shot never uses the void height.
		level.getChunk(cameraX >> 4, cameraZ >> 4);
		int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, cameraX, cameraZ);
		if (surface <= level.getMinY()) throw new IllegalStateException("No camera surface at " + cameraX + ", " + cameraZ);
		float cameraY = Math.min(level.getMaxY() - 8, Math.max(targetY + rise, surface + 2));
		float yaw = (float) Math.toDegrees(Math.atan2(dx, -dz));
		float pitch = (float) Math.toDegrees(Math.atan2(cameraY - targetY, Math.hypot(dx, dz)));
		shots.add(new float[] { cameraX + 0.5F, cameraY, cameraZ + 0.5F, yaw, pitch });
		labels.add(String.format(java.util.Locale.ROOT, "%02d-%s", shots.size(), name));
		RTFCommon.LOGGER.info("[RTF clienttest] tree gallery {} at {} {} {} looking to {} {} {}", name,
			cameraX, cameraY, cameraZ, x, targetY, z);
	}

	// the README pictures: the landscapes of the world, each where it is nearest to the spawn
	private static float[][] showcaseSpots(ServerLevel level, BlockPos spawn, float[] mountains, float[] overview, float[] village) {
		java.util.List<String> shotNames = new java.util.ArrayList<>();
		java.util.List<float[]> shots = new java.util.ArrayList<>();
		shotNames.add("mountains");
		shots.add(mountains);
		Object[][] biomes = {
			{ "valley", Biomes.MEADOW }, { "cherry-grove", Biomes.CHERRY_GROVE }, { "flower-forest", Biomes.FLOWER_FOREST },
			{ "jungle", Biomes.JUNGLE }, { "badlands", Biomes.WOODED_BADLANDS }, { "snowy-taiga", Biomes.SNOWY_TAIGA },
			{ "swamp", Biomes.SWAMP }, { "desert", Biomes.DESERT }, { "coast", Biomes.BEACH }, { "river", Biomes.RIVER }
		};
		for (Object[] biome : biomes) {
			@SuppressWarnings("unchecked")
			float[] spot = biomeSpot(level, spawn, (ResourceKey<Biome>) biome[1]);
			if (spot != null) {
				shotNames.add((String) biome[0]);
				shots.add(spot);
			}
		}
		float[] lake = lakeSpot(level, spawn);
		if (lake != null) {
			shotNames.add("lake");
			shots.add(lake);
		}
		shotNames.add("overview");
		shots.add(overview);
		shotNames.add("village");
		shots.add(village);
		names = shotNames.toArray(String[]::new);
		return shots.toArray(float[][]::new);
	}

	// the nearest lake of the mod's rivermaps (lakes have no biome of their own)
	private static float[] lakeSpot(ServerLevel level, BlockPos spawn) {
		if (!((Object) level.getChunkSource().randomState() instanceof raccoonman.reterraforged.world.worldgen.RTFRandomState state) || state.generatorContext() == null) {
			return null;
		}
		var lookup = state.generatorContext().lookup;
		raccoonman.reterraforged.world.worldgen.cell.Cell cell = new raccoonman.reterraforged.world.worldgen.cell.Cell();
		for (int r = 0; r <= 3000; r += 48) {
			for (int dx = -r; dx <= r; dx += 48) {
				for (int dz = -r; dz <= r; dz += 48) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
					int x = spawn.getX() + dx, z = spawn.getZ() + dz;
					lookup.applyCell(cell.reset(), x, z, false);
					if (cell.terrain == raccoonman.reterraforged.world.worldgen.cell.terrain.TerrainType.LAKE) {
						int y = level.getSeaLevel();
						RTFCommon.LOGGER.info("[RTF clienttest] lake at {} {} {}", x, y, z);
						return lookAt(x, y, z, 110, 22);
					}
				}
			}
		}
		RTFCommon.LOGGER.warn("[RTF clienttest] no lake found");
		return null;
	}

	private static float[] biomeSpot(ServerLevel level, BlockPos origin, ResourceKey<Biome> biome) {
		Pair<BlockPos, Holder<Biome>> found = level.findClosestBiome3d((b) -> b.is(biome), origin.atY(level.getSeaLevel() + 8), 6400, 32, 4096);
		if (found == null) {
			RTFCommon.LOGGER.warn("[RTF clienttest] no {} found", biome.identifier());
			return null;
		}
		BlockPos pos = found.getFirst();
		var gen = level.getChunkSource().getGenerator();
		int y = gen.getFirstFreeHeight(pos.getX(), pos.getZ(), Heightmap.Types.WORLD_SURFACE_WG, level, level.getChunkSource().randomState());
		RTFCommon.LOGGER.info("[RTF clienttest] {} at {} {} {}", biome.identifier(), pos.getX(), y, pos.getZ());
		return SHOWCASE ? lookAt(pos.getX(), y, pos.getZ(), 120, 18) : lookAt(pos.getX(), y, pos.getZ(), 70, 35);
	}

	// a camera south of the target, raised so it looks down at it at the given angle
	private static float[] lookAt(int x, int y, int z, int distance, float pitch) {
		float height = distance * Mth.sin(pitch * Mth.DEG_TO_RAD) / Mth.cos(pitch * Mth.DEG_TO_RAD);
		return new float[] { x + 0.5F, Math.min(y + height, 310), z + distance, 180, pitch };
	}
}
