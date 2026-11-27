package com.lucalaure.commonsensecrafting.client.compat;

import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.config.ModConfig;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Settings screen built with Cloth Config. Only loaded when Cloth Config is installed
 * (see {@link ModMenuCompat}). It edits the same JSON file; recipe changes apply on
 * /reload or when a world is next opened, enchanting changes apply immediately.
 */
final class ClothConfigScreen {
	private ClothConfigScreen() {}

	private static final Component RELOAD_NOTE = Component.literal("Recipe changes apply after /reload or when the world is reopened. "
			+ "On a server, the server's own config decides.");

	static Screen create(Screen parent) {
		ModConfig cfg = ConfigManager.get();
		ModConfig defaults = new ModConfig();
		ConfigBuilder builder = ConfigBuilder.create()
				.setParentScreen(parent)
				.setTitle(Component.literal("Common Sense Crafting"))
				.setSavingRunnable(ConfigManager::save);
		ConfigEntryBuilder e = builder.entryBuilder();

		// General
		ConfigCategory general = builder.getOrCreateCategory(Component.literal("General"));
		toggle(general, e, "Unlock all recipes in the recipe book", cfg.unlock_all_recipes, false, v -> cfg.unlock_all_recipes = v);
		toggle(general, e, "Use the 1.21.1 lead, lodestone, copper trapdoor and bundle recipes", cfg.restore_1_21_1_recipes, false,
				v -> cfg.restore_1_21_1_recipes = v);
		toggle(general, e, "Let other mods' recipes win on a clash", cfg.yield_to_other_mods, true, v -> cfg.yield_to_other_mods = v);

		// Generated recipes (Phase 1)
		ModConfig.Dynamic d = cfg.dynamic, dd = defaults.dynamic;
		ConfigCategory gen = builder.getOrCreateCategory(Component.literal("Generated recipes"));
		toggle(gen, e, "2 slabs -> block", d.slabs_to_blocks, dd.slabs_to_blocks, v -> d.slabs_to_blocks = v);
		toggle(gen, e, "Stairs -> block", d.stairs_to_blocks, dd.stairs_to_blocks, v -> d.stairs_to_blocks = v);
		toggle(gen, e, "Walls -> block", d.walls_to_blocks, dd.walls_to_blocks, v -> d.walls_to_blocks = v);
		toggle(gen, e, "Blasting for stonecutter blocks", d.blasting_stonecutter_blocks, dd.blasting_stonecutter_blocks, v -> d.blasting_stonecutter_blocks = v);
		toggle(gen, e, "Blasting for raw metal blocks", d.blasting_raw_metal_blocks, dd.blasting_raw_metal_blocks, v -> d.blasting_raw_metal_blocks = v);
		toggle(gen, e, "Smelting for raw metal blocks", d.smelting_raw_metal_blocks, dd.smelting_raw_metal_blocks, v -> d.smelting_raw_metal_blocks = v);
		gen.addEntry(e.startIntField(Component.literal("Raw metal block blasting time (ticks)"), d.raw_metal_blocks_blasting_time)
				.setDefaultValue(dd.raw_metal_blocks_blasting_time).setMin(1).setMax(72000)
				.setSaveConsumer(v -> d.raw_metal_blocks_blasting_time = v).build());
		toggle(gen, e, "Blasting for sand / red sand -> glass", d.blasting_glass, dd.blasting_glass, v -> d.blasting_glass = v);
		toggle(gen, e, "Extra blasting list", d.extra_blasting, dd.extra_blasting, v -> d.extra_blasting = v);
		strList(gen, e, "Extra blasting (input, output, xp)", d.extra_blasting_list, dd.extra_blasting_list, v -> d.extra_blasting_list = v);
		toggle(gen, e, "Unpacking", d.unpacking, dd.unpacking, v -> d.unpacking = v);
		strList(gen, e, "Unpacking (input, output, count)", d.unpacking_list, dd.unpacking_list, v -> d.unpacking_list = v);
		toggle(gen, e, "Any stone instead of cobblestone", d.stone_crafting_materials, dd.stone_crafting_materials, v -> d.stone_crafting_materials = v);
		strList(gen, e, "Recipes that accept any stone", d.stone_crafting_materials_list, dd.stone_crafting_materials_list,
				v -> d.stone_crafting_materials_list = v);
		toggle(gen, e, "Smelt metal gear into nuggets, scaled by durability", d.metal_salvage, dd.metal_salvage, v -> d.metal_salvage = v);
		gen.addEntry(e.startIntSlider(Component.literal("Metal returned at full durability (%)"), d.metal_salvage_percent, 1, 100)
				.setDefaultValue(dd.metal_salvage_percent).setTooltip(RELOAD_NOTE).setSaveConsumer(v -> d.metal_salvage_percent = v).build());
		strList(gen, e, "Metal gear (item, nugget, nuggets of metal in it)", d.metal_salvage_list, dd.metal_salvage_list,
				v -> d.metal_salvage_list = v);
		strList(gen, e, "Disabled generated recipe IDs (* = prefix)", cfg.disabled_generated, List.of(), v -> cfg.disabled_generated = v);

		// Individual static recipes (Phases 2-4)
		ConfigCategory recipes = builder.getOrCreateCategory(Component.literal("Recipes"));
		for (Map.Entry<String, Boolean> entry : cfg.recipes.entrySet()) {
			String key = entry.getKey();
			toggle(recipes, e, key, entry.getValue(), ConfigManager.defaultFor(key), v -> cfg.recipes.put(key, v));
		}

		// Enchanting table (Phase 5)
		ModConfig.Enchanting en = cfg.enchanting, de = defaults.enchanting;
		ConfigCategory table = builder.getOrCreateCategory(Component.literal("Enchanting table"));
		toggle(table, e, "Glass bottle -> bottle o' enchanting", en.bottle_enabled, de.bottle_enabled, v -> en.bottle_enabled = v);
		table.addEntry(e.startIntField(Component.literal("Bottle cost (XP points, min 11)"), en.bottle_xp_cost)
				.setDefaultValue(de.bottle_xp_cost).setMin(ModConfig.Enchanting.MIN_BOTTLE_XP_COST).setMax(100000)
				.setSaveConsumer(v -> en.bottle_xp_cost = v).build());
		table.addEntry(e.startIntField(Component.literal("Bottle cost (lapis)"), en.bottle_lapis_cost)
				.setDefaultValue(de.bottle_lapis_cost).setMin(0).setMax(64).setSaveConsumer(v -> en.bottle_lapis_cost = v).build());
		toggle(table, e, "Bottle: sneak + right-click the table", en.bottle_sneak_use_enabled, de.bottle_sneak_use_enabled, v -> en.bottle_sneak_use_enabled = v);
		toggle(table, e, "Golden apple -> enchanted golden apple", en.apple_enabled, de.apple_enabled, v -> en.apple_enabled = v);
		table.addEntry(e.startIntField(Component.literal("Apple cost (levels)"), en.apple_level_cost)
				.setDefaultValue(de.apple_level_cost).setMin(0).setMax(10000).setSaveConsumer(v -> en.apple_level_cost = v).build());
		table.addEntry(e.startIntField(Component.literal("Apple cost (lapis)"), en.apple_lapis_cost)
				.setDefaultValue(de.apple_lapis_cost).setMin(0).setMax(64).setSaveConsumer(v -> en.apple_lapis_cost = v).build());
		table.addEntry(e.startIntSlider(Component.literal("Apple: bookshelves needed"), en.apple_bookshelves, 0, 15)
				.setDefaultValue(de.apple_bookshelves).setSaveConsumer(v -> en.apple_bookshelves = v).build());
		toggle(table, e, "Apple: sneak + right-click the table", en.apple_sneak_use_enabled, de.apple_sneak_use_enabled, v -> en.apple_sneak_use_enabled = v);

		return builder.build();
	}

	private static void toggle(ConfigCategory cat, ConfigEntryBuilder e, String label, boolean value, boolean def, Consumer<Boolean> save) {
		cat.addEntry(e.startBooleanToggle(Component.literal(label), value).setDefaultValue(def)
				.setTooltip(RELOAD_NOTE).setSaveConsumer(save).build());
	}

	private static void strList(ConfigCategory cat, ConfigEntryBuilder e, String label, List<String> value, List<String> def,
								Consumer<List<String>> save) {
		cat.addEntry(e.startStrList(Component.literal(label), new ArrayList<>(value)).setDefaultValue(new ArrayList<>(def))
				.setTooltip(RELOAD_NOTE).setSaveConsumer(v -> save.accept(new ArrayList<>(v))).build());
	}
}
