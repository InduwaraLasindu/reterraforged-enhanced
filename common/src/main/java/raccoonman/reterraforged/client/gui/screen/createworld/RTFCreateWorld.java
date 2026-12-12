package raccoonman.reterraforged.client.gui.screen.createworld;

import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationContext;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.PackRepository;
import raccoonman.reterraforged.RTFCommon;
import raccoonman.reterraforged.client.data.RTFTranslationKeys;
import raccoonman.reterraforged.client.gui.Toasts;
import raccoonman.reterraforged.client.gui.screen.presetconfig.PresetConfigScreen;
import raccoonman.reterraforged.concurrent.LatestTask;
import raccoonman.reterraforged.data.worldgen.PresetExport;
import raccoonman.reterraforged.data.worldgen.preset.settings.Preset;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;
import raccoonman.reterraforged.registries.RTFRegistries;

/**
 * ReTerraForged on the create world screen: the preset goes into the new world as a datapack (a new file name each
 * time, see apply), a new world gets the Default preset at once (before, the world stayed vanilla unless the player
 * found Customize on the World tab), and the Game tab has the switch between ReTerraForged and vanilla generation and
 * the button to the settings.
 */
public final class RTFCreateWorld {
	public static final String PACK_NAME = "reterraforged-preset";
	// the files apply makes; a pack of the player's that only starts like them is theirs
	// the id of a pack in the screen's datapack folder
	private static final String PACK_PREFIX = "file/";
	private static final Pattern OWN_PACK = Pattern.compile("^" + PACK_NAME + "-(?:\\d+|[0-9a-f-]{36})\\.zip$");
	// what an export the game was closed in the middle of left next to them
	private static final Pattern OWN_TEMP = Pattern.compile("^" + PACK_NAME + "-(?:\\d+|[0-9a-f-]{36})\\.zip\\.tmp$");
	// vanilla's message for the reload of the datapacks that follows the export: one message for both
	private static final String PREPARING = "createWorld.preparing";
	// the preset each create world screen has, to put it back when the switch goes from vanilla to ReTerraForged
	private static final Map<CreateWorldScreen, Pair<Component, Preset>> APPLIED_PRESETS = new WeakHashMap<>();
	private static final Set<CreateWorldScreen> INITIALIZED = Collections.newSetFromMap(new WeakHashMap<>());
	// the export of each create world screen, off the render thread: it froze the game for seconds when the screen
	// opened and on Done. A new one supersedes the one before
	private static final Map<CreateWorldScreen, LatestTask<Path>> EXPORTS = new WeakHashMap<>();
	// the pack each screen has in it, to skip an export that would make it again (AppliedExport)
	private static final Map<CreateWorldScreen, AppliedExport> APPLIED_EXPORTS = new WeakHashMap<>();
	private static final Map<CreateWorldScreen, PendingApply> PENDING_APPLIES = new WeakHashMap<>();
	private static final Map<CreateWorldScreen, Path> OWNED_PACKS = new WeakHashMap<>();
	private static final Map<CreateWorldScreen, GameControls> GAME_CONTROLS = new WeakHashMap<>();
	// the screens whose last apply was skipped as unchanged (the tests tell it from an apply that did not happen)
	private static final Set<CreateWorldScreen> SKIPPED = Collections.newSetFromMap(new WeakHashMap<>());
	private static boolean freshPending;

	private RTFCreateWorld() {
	}

	// CreateWorldScreen.openFresh: the next create world screen is for a new world (not a copy of an existing one)
	public static void markFresh() {
		freshPending = true;
	}

	// CreateWorldScreen.createFromExisting: an existing world's settings, whatever openFresh left behind when it failed
	public static void markExisting() {
		freshPending = false;
	}

	public static void onInit(CreateWorldScreen screen) {
		if (!INITIALIZED.add(screen)) {
			return;
		}
		boolean fresh = freshPending;
		freshPending = false;
		if (fresh && !isEnabled(screen)) {
			// after init: applying reloads the datapacks of the screen
			Minecraft.getInstance().execute(() -> enable(screen));
		}
	}

	public static boolean isEnabled(CreateWorldScreen screen) {
		// the preset in the screen's registries, whichever pack brought it: an exported preset chosen on the Data Packs
		// screen, under its own name, was shown as vanilla generation
		return screen.getUiState().getSettings().worldgenLoadContext().registry(RTFRegistries.PRESET).map((presets) -> presets.containsKey(Preset.KEY)).orElse(false);
	}

	// an export for the screen is on its way (the tests wait for it)
	public static boolean isExporting(CreateWorldScreen screen) {
		LatestTask<Path> task = EXPORTS.get(screen);
		return PENDING_APPLIES.containsKey(screen) || (task != null && task.isBusy());
	}

	// the last apply on the screen found its pack up to date: no export, no reload, no waiting screen
	public static boolean lastApplySkipped(CreateWorldScreen screen) {
		return SKIPPED.contains(screen);
	}

	public static Component presetName(CreateWorldScreen screen) {
		Pair<Component, Preset> applied = APPLIED_PRESETS.get(screen);
		if (applied != null) {
			return applied.getFirst();
		}
		// a preset from a pack of the player's: the pack's name
		return screen.getUiState().getSettings().dataConfiguration().dataPacks().getEnabled().stream().filter((id) -> id.startsWith("file/")).reduce((first, last) -> last)
			.<Component>map((id) -> Component.literal(id.substring("file/".length()))).orElseGet(RTFCreateWorld::defaultName);
	}

	private static Component defaultName() {
		return Component.translatable(RTFTranslationKeys.GUI_DEFAULT_PRESET_NAME);
	}

	// the preset the screen had before, or Default
	public static void enable(CreateWorldScreen screen) {
		Pair<Component, Preset> applied = APPLIED_PRESETS.get(screen);
		Toasts.tryOrToast(RTFTranslationKeys.GUI_CREATE_WORLD_APPLY_FAILED, () -> apply(screen, applied != null ? applied.getFirst() : defaultName(), applied != null ? applied.getSecond() : Presets.makeDefault()));
	}

	// The data generation runs off the render thread, and until its pack is in the screen's datapacks the create world
	// screen waits behind vanilla's "preparing" message, the one vanilla shows for the reload that follows. So Create New
	// World cannot be pressed with the old datapacks (the world would get the old preset or none), and no vanilla button,
	// different on every version, has to be watched for it. Throws only for what fails before the export starts; a
	// failed export is a toast, and the create world screen comes back
	public static void apply(CreateWorldScreen screen, Component name, Preset preset) throws IOException {
		Minecraft minecraft = Minecraft.getInstance();
		WorldCreationContext settings = screen.getUiState().getSettings();
		Pair<Path, PackRepository> path = screen.getDataPackSelectionSettings(settings.dataConfiguration());
		Path folder = path.getFirst();
		PackRepository repository = path.getSecond();
		String presetName = name.getString();
		RegistryAccess registries = settings.worldgenLoadContext();
		List<String> enabledBefore = List.copyOf(settings.dataConfiguration().dataPacks().getEnabled());
		Preset snapshot = preset.copy();
		JsonElement presetJson = encode(snapshot);
		if (presetJson == null) {
			throw new IOException("Could not encode the preset before applying it");
		}
		AppliedExport applied = appliedExport(screen);
		if (applied.isCurrent(presetJson.toString(), presetName, registries, enabledBefore, (id) -> Files.isRegularFile(folder.resolve(id.substring(PACK_PREFIX.length()))))) {
			SKIPPED.add(screen);
			return;
		}
		SKIPPED.remove(screen);
		Path exportPath = folder.resolve(PACK_NAME + "-" + UUID.randomUUID() + ".zip");
		Screen waiting = new GenericMessageScreen(Component.translatable(PREPARING));
		minecraft.setScreen(waiting);
		exports(screen).submit(() -> {
			removeLeftovers(folder);
			PresetExport.toZip(snapshot, presetName, registries, exportPath);
			return exportPath;
		}, RTFCreateWorld::deleteQuietly, (file, error) -> {
			if (minecraft.screen != waiting) {
				// another screen took over meanwhile: the pack is not put in behind its back
				deleteQuietly(exportPath);
				return;
			}
			PendingApply candidate = new PendingApply(settings, repository, List.copyOf(repository.getSelectedIds()),
				OWNED_PACKS.get(screen), exportPath, name, snapshot, presetJson);
			PENDING_APPLIES.put(screen, candidate);
			try {
				if (error != null) {
					throw error;
				}
				repository.reload();
				List<String> selected = new ArrayList<>(candidate.selectedBefore());
				int previous = candidate.previousPack() == null ? -1
					: selected.indexOf(PACK_PREFIX + candidate.previousPack().getFileName());
				if (previous == -1) {
					selected.add(candidate.packId());
				} else {
					selected.set(previous, candidate.packId());
				}
				repository.setSelected(selected);
				if (!List.copyOf(repository.getSelectedIds()).equals(selected)) {
					throw new IOException("The game could not select the preset datapack " + exportPath);
				}
				// Vanilla calls this consumer if the asynchronous validation fails and the player leaves its
				// failure screen. Successful reloads go through the WorldCreationUiState settings listener.
				screen.tryApplyNewDataPacks(repository, false, (data) ->
					rollback(screen, candidate, new IOException("Minecraft could not reload the new preset datapack"), true));
			} catch (Exception e) {
				rollback(screen, candidate, e, true);
			}
		});
	}

	private static void finishApply(CreateWorldScreen screen, AppliedExport applied, WorldCreationContext settings) {
		PendingApply candidate = PENDING_APPLIES.get(screen);
		if (candidate == null || settings.worldgenLoadContext() == candidate.before().worldgenLoadContext()) {
			applied.settingsChanged(settings.worldgenLoadContext(), settings.dataConfiguration().dataPacks().getEnabled());
			return;
		}
		List<String> loadedPacks = settings.dataConfiguration().dataPacks().getEnabled();
		JsonElement loadedPreset = settings.worldgenLoadContext().lookup(RTFRegistries.PRESET)
			.flatMap((registry) -> registry.get(Preset.KEY)).map((holder) -> encode(holder.value())).orElse(null);
		if (!loadedPacks.equals(List.copyOf(candidate.repository().getSelectedIds()))
				|| !loadedPacks.contains(candidate.packId()) || !candidate.presetJson().equals(loadedPreset)) {
			rollback(screen, candidate, new IOException("The reloaded datapack did not contain the selected ReTerraForged preset"), false);
			return;
		}
		PENDING_APPLIES.remove(screen);
		APPLIED_PRESETS.put(screen, Pair.of(candidate.name(), candidate.preset()));
		applied.exported(candidate.presetJson().toString(), candidate.name().getString(), candidate.packId(),
			candidate.before().worldgenLoadContext(), candidate.before().dataConfiguration().dataPacks().getEnabled());
		applied.settingsChanged(settings.worldgenLoadContext(), loadedPacks);
		OWNED_PACKS.put(screen, candidate.file());
		if (candidate.previousPack() != null) {
			deleteQuietly(candidate.previousPack());
		}
	}

	private static void rollback(CreateWorldScreen screen, PendingApply candidate, Exception failure, boolean returnToScreen) {
		if (!PENDING_APPLIES.remove(screen, candidate)) {
			return;
		}
		candidate.repository().setSelected(candidate.selectedBefore());
		deleteQuietly(candidate.file());
		if (screen.getUiState().getSettings() != candidate.before()) {
			screen.getUiState().setSettings(candidate.before());
		}
		RTFCommon.LOGGER.warn("Could not apply the new preset datapack {}", candidate.file(), failure);
		Toasts.tryOrToast(RTFTranslationKeys.GUI_CREATE_WORLD_APPLY_FAILED, () -> {
			throw failure;
		});
		if (returnToScreen) {
			Minecraft.getInstance().setScreen(screen);
		}
	}

	private record PendingApply(WorldCreationContext before, PackRepository repository, List<String> selectedBefore,
			@Nullable Path previousPack, Path file, Component name, Preset preset, JsonElement presetJson) {
		String packId() {
			return PACK_PREFIX + this.file.getFileName();
		}
	}

	@Nullable
	private static JsonElement encode(Preset preset) {
		try {
			return Preset.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, preset).result().orElse(null);
		} catch (RuntimeException e) {
			// not comparable: exported
			return null;
		}
	}

	// made with the first apply on a screen; it follows the screen's settings from then on
	private static AppliedExport appliedExport(CreateWorldScreen screen) {
		AppliedExport applied = APPLIED_EXPORTS.get(screen);
		if (applied == null) {
			applied = new AppliedExport((id) -> id.startsWith(PACK_PREFIX) && OWN_PACK.matcher(id.substring(PACK_PREFIX.length())).matches());
			APPLIED_EXPORTS.put(screen, applied);
			AppliedExport listener = applied;
			screen.getUiState().addListener((state) -> finishApply(screen, listener, state.getSettings()));
		}
		return applied;
	}

	private static LatestTask<Path> exports(CreateWorldScreen screen) {
		return EXPORTS.computeIfAbsent(screen, (key) -> new LatestTask<>(Minecraft.getInstance()));
	}

	// vanilla generation: the preset datapack out of the new world
	public static void disable(CreateWorldScreen screen) {
		// an export still on its way does not put the pack back in afterwards
		LatestTask<Path> task = EXPORTS.get(screen);
		boolean exporting = task != null && task.isBusy();
		PendingApply candidate = PENDING_APPLIES.get(screen);
		if (candidate != null) {
			rollback(screen, candidate, new IOException("Preset application cancelled"), false);
		}
		if (task != null) {
			task.cancel();
		}
		AppliedExport applied = APPLIED_EXPORTS.get(screen);
		if (applied != null) {
			applied.forget();
		}
		SKIPPED.remove(screen);
		Minecraft minecraft = Minecraft.getInstance();
		Pair<Path, PackRepository> path = screen.getDataPackSelectionSettings(screen.getUiState().getSettings().dataConfiguration());
		boolean[] reloading = { false };
		Toasts.tryOrToast(RTFTranslationKeys.GUI_CREATE_WORLD_APPLY_FAILED, () -> {
			if (removePacks(path.getFirst(), path.getSecond())) {
				OWNED_PACKS.remove(screen);
				path.getSecond().reload();
				reloading[0] = true;
				screen.tryApplyNewDataPacks(path.getSecond(), false, (data) -> {
				});
			}
		});
		// the cancelled export's waiting screen would stay
		if (exporting && !reloading[0] && minecraft.screen instanceof GenericMessageScreen) {
			minecraft.setScreen(screen);
		}
	}

	private static boolean removePacks(Path folder, PackRepository repository) throws IOException {
		List<Path> previous;
		try (Stream<Path> files = Files.list(folder)) {
			previous = files.filter((file) -> OWN_PACK.matcher(file.getFileName().toString()).matches()).toList();
		}
		for (Path file : previous) {
			repository.removePack(PACK_PREFIX + file.getFileName());
			deleteQuietly(file);
		}
		return !previous.isEmpty();
	}

	// on the export thread, before an export: the half-written zips of an export the game was closed in the middle of (no
	// other export runs then, LatestTask has one thread) and the data generation folders such exports left
	private static void removeLeftovers(Path folder) throws IOException {
		List<Path> temporary;
		try (Stream<Path> files = Files.list(folder)) {
			temporary = files.filter((file) -> OWN_TEMP.matcher(file.getFileName().toString()).matches()).toList();
		}
		temporary.forEach(RTFCreateWorld::deleteQuietly);
		PresetExport.removeOldTemporaryFolders(TimeUnit.HOURS.toMillis(1));
	}

	private static void deleteQuietly(Path file) {
		try {
			Files.deleteIfExists(file);
		} catch (IOException e) {
			// still open: it stays in the temporary folder, not selected
		}
	}

	// the Game tab (MixinCreateWorldGameTab): below its buttons, the generation switch, the settings button and the
	// preset the world gets
	public static void addGameTabWidgets(CreateWorldScreen screen, GridLayout layout) {
		Minecraft minecraft = Minecraft.getInstance();
		int[] rows = { 0 };
		layout.visitChildren((child) -> rows[0]++);
		boolean enabled = isEnabled(screen);
		CycleButton<Boolean> generation = CycleButton.booleanBuilder(Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_GENERATION_RTF), Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_GENERATION_VANILLA)).withInitialValue(enabled)
			.withTooltip((value) -> Tooltip.create(Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_GENERATION_TOOLTIP)))
			.create(0, 0, 210, 20, Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_GENERATION), (button, value) -> {
				if (value) {
					enable(screen);
				} else {
					disable(screen);
				}
			});
		Button settings = Button.builder(Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_SETTINGS), (button) -> {
			minecraft.setScreen(new PresetConfigScreen(screen));
		}).width(210).tooltip(Tooltip.create(Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_SETTINGS_TOOLTIP))).build();
		StringWidget status = new StringWidget(210, 9, status(screen, enabled), minecraft.font);
		layout.addChild(generation, rows[0], 0, layout.newCellSettings().alignHorizontallyCenter());
		layout.addChild(settings, rows[0] + 1, 0, layout.newCellSettings().alignHorizontallyCenter());
		layout.addChild(status, rows[0] + 2, 0, layout.newCellSettings().alignHorizontallyCenter());
		settings.active = enabled;
		GameControls controls = new GameControls(new WeakReference<>(generation), new WeakReference<>(settings),
			new WeakReference<>(status));
		if (GAME_CONTROLS.put(screen, controls) == null) {
			screen.getUiState().addListener((state) -> updateGameControls(screen));
		}
	}

	private static void updateGameControls(CreateWorldScreen screen) {
		GameControls controls = GAME_CONTROLS.get(screen);
		CycleButton<Boolean> generation = controls.generation().get();
		Button settings = controls.settings().get();
		StringWidget status = controls.status().get();
		boolean enabled = isEnabled(screen);
		if (generation != null) generation.setValue(enabled);
		if (settings != null) settings.active = enabled;
		if (status != null) status.setMessage(status(screen, enabled));
	}

	private record GameControls(WeakReference<CycleButton<Boolean>> generation, WeakReference<Button> settings,
			WeakReference<StringWidget> status) {
	}

	private static Component status(CreateWorldScreen screen, boolean enabled) {
		return enabled ? Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_PRESET, presetName(screen)).withStyle(ChatFormatting.GRAY) : Component.translatable(RTFTranslationKeys.GUI_CREATE_WORLD_VANILLA).withStyle(ChatFormatting.GRAY);
	}
}
