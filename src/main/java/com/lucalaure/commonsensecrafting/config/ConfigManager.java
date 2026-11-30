package com.lucalaure.commonsensecrafting.config;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Loads and saves {@link ModConfig}. The file is re-read on every data reload
 * ({@code /reload}), so edits apply without restarting the game.
 */
public final class ConfigManager {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(CommonSenseCrafting.MOD_ID + ".json");

	/** Known static recipe keys and their default state. Filled by {@link RecipeKeys}. */
	private static final Map<String, Boolean> DEFAULTS = new LinkedHashMap<>();

	private static volatile ModConfig config = new ModConfig();

	private ConfigManager() {}

	public static ModConfig get() {
		return config;
	}

	public static void registerDefault(String key, boolean enabled) {
		DEFAULTS.put(key, enabled);
	}

	/** Reads the file (creating it if missing), fills in missing keys and writes it back. */
	public static synchronized void load() {
		ModConfig loaded = null;
		if (Files.exists(PATH)) {
			try (Reader reader = Files.newBufferedReader(PATH)) {
				loaded = GSON.fromJson(reader, ModConfig.class);
			} catch (IOException | JsonParseException e) {
				CommonSenseCrafting.LOGGER.error("Could not read {}, using defaults for this session. Fix or delete the file.", PATH, e);
				config = withDefaults(new ModConfig());
				return; // don't overwrite a file the user is editing
			}
		}
		config = withDefaults(loaded == null ? new ModConfig() : loaded);
		save();
	}

	public static synchronized void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH)) {
				GSON.toJson(config, writer);
			}
		} catch (IOException e) {
			CommonSenseCrafting.LOGGER.error("Could not write {}", PATH, e);
		}
	}

	private static ModConfig withDefaults(ModConfig cfg) {
		if (cfg.dynamic == null) cfg.dynamic = new ModConfig.Dynamic();
		if (cfg.enchanting == null) cfg.enchanting = new ModConfig.Enchanting();
		if (cfg.enchanting.bottle_xp_cost < ModConfig.Enchanting.MIN_BOTTLE_XP_COST) {
			CommonSenseCrafting.LOGGER.warn("enchanting.bottle_xp_cost {} is below {} (a thrown bottle can drop up to 11 XP, "
					+ "so it would be an infinite XP loop); using {}", cfg.enchanting.bottle_xp_cost,
					ModConfig.Enchanting.MIN_BOTTLE_XP_COST, ModConfig.Enchanting.MIN_BOTTLE_XP_COST);
			cfg.enchanting.bottle_xp_cost = ModConfig.Enchanting.MIN_BOTTLE_XP_COST;
		}
		if (cfg.dynamic.raw_metal_blocks_blasting_time == ModConfig.Dynamic.OLD_RAW_BLOCK_TIME) {
			CommonSenseCrafting.LOGGER.info("dynamic.raw_metal_blocks_blasting_time was the old default 600; using 900 so a raw block "
					+ "isn't faster than its 9 raw items");
			cfg.dynamic.raw_metal_blocks_blasting_time = 900;
		}
		if (cfg.config_version < 1 && cfg.enchanting.apple_level_cost == ModConfig.Enchanting.OLD_APPLE_LEVEL_COST) {
			CommonSenseCrafting.LOGGER.info("enchanting.apple_level_cost was the old default 30; using the new default 50. "
					+ "Set it back to 30 if you want, it won't be changed again");
			cfg.enchanting.apple_level_cost = 50;
		}
		if (cfg.config_version < 1 && cfg.dynamic.metal_salvage_list != null) {
			java.util.Set<String> listed = new java.util.HashSet<>();
			for (String line : cfg.dynamic.metal_salvage_list) listed.add(line.split(",")[0].trim());
			int added = 0;
			for (String line : ModConfig.Dynamic.VANILLA_BACKPORT_SALVAGE) {
				if (listed.add(line.split(",")[0].trim())) { cfg.dynamic.metal_salvage_list.add(line); added++; }
			}
			if (added > 0) CommonSenseCrafting.LOGGER.info("Added {} Vanilla Backport entries to dynamic.metal_salvage_list", added);
		}
		cfg.config_version = ModConfig.CONFIG_VERSION;
		if (cfg.disabled_generated == null) cfg.disabled_generated = new java.util.ArrayList<>();
		Map<String, Boolean> merged = new TreeMap<>();
		DEFAULTS.forEach(merged::put);
		if (cfg.recipes != null) {
			java.util.List<String> unknown = new java.util.ArrayList<>();
			cfg.recipes.forEach((key, value) -> {
				if (DEFAULTS.containsKey(key)) merged.put(key, value);
				else unknown.add(key);
			});
			if (!unknown.isEmpty()) {
				CommonSenseCrafting.LOGGER.info("Removed config keys for recipes this version no longer has: {}", unknown);
			}
		}
		cfg.recipes = merged;
		return cfg;
	}

	/** Default state of a static recipe key (true if unknown). */
	public static boolean defaultFor(String key) {
		return DEFAULTS.getOrDefault(key, true);
	}

	/** Used by the {@code commonsensecrafting:config} resource condition. Unknown keys count as disabled. */
	public static boolean isRecipeEnabled(String key) {
		if (config.restore_1_21_1_recipes && RecipeKeys.REPLACES_1_21_1.contains(key)) return false;
		Boolean value = config.recipes.get(key);
		if (value == null) value = DEFAULTS.get(key);
		if (value == null) {
			CommonSenseCrafting.LOGGER.warn("Unknown recipe config key '{}', treating it as disabled", key);
			return false;
		}
		return value;
	}

	/** Whether a generated recipe ID was switched off individually. */
	public static boolean isGeneratedDisabled(String id) {
		for (String entry : config.disabled_generated) {
			if (entry.endsWith("*") ? id.startsWith(entry.substring(0, entry.length() - 1)) : id.equals(entry)) {
				return true;
			}
		}
		return false;
	}
}
