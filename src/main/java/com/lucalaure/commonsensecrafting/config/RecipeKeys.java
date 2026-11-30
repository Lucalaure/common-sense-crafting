package com.lucalaure.commonsensecrafting.config;

import java.util.Set;

/**
 * Single source of truth for the per-recipe config keys used by static JSON recipes.
 * Datagen reads the same constants, so a key can't drift between the JSON and the config.
 */
public final class RecipeKeys {
	private RecipeKeys() {}

	// Phase 2: backports. Each lands on the vanilla recipe ID (minecraft:<name>).
	public static final String BUNDLE = "backport.bundle";
	public static final String LODESTONE = "backport.lodestone";
	public static final String SADDLE = "backport.saddle";
	public static final String LEAD = "backport.lead";
	public static final String COPPER_TRAPDOOR = "backport.copper_trapdoor";
	public static final String NAME_TAG = "backport.name_tag";

	/** Backports that replace a recipe 1.21.1 already has; {@code restore_1_21_1_recipes} turns these off. */
	public static final Set<String> REPLACES_1_21_1 = Set.of(BUNDLE, LODESTONE, LEAD, COPPER_TRAPDOOR);

	// Phase 3: recipes for uncraftable items. Key = "uncraftable.<result item path>".
	public static final String[] UNCRAFTABLE = {
			"iron_horse_armor", "golden_horse_armor", "diamond_horse_armor",
			"chainmail_helmet", "chainmail_chestplate", "chainmail_leggings", "chainmail_boots",
			"trident", "bell", "totem_of_undying",
			"glow_ink_sac", "cobweb", "gilded_blackstone", "red_sand",
			"calcite", "tuff", "grass_block", "mycelium", "podzol", "budding_amethyst"};
	/** Off by default: makes amethyst infinitely renewable. */
	public static final Set<String> UNCRAFTABLE_OFF_BY_DEFAULT = Set.of("budding_amethyst");

	// Phase 4: recipes for useless items.
	public static final String CURED_FLESH_SMOKING = "useless.cured_flesh_smoking";
	public static final String CURED_FLESH_CAMPFIRE = "useless.cured_flesh_campfire";
	public static final String CURED_FLESH_TO_LEATHER = "useless.cured_flesh_to_leather";
	public static final String DEAD_CORAL_TO_BONE_MEAL = "useless.dead_coral_to_bone_meal";
	public static final String DEAD_BUSH_TO_STICKS = "useless.dead_bush_to_sticks";
	public static final String DEAD_CORAL_BLOCK_TO_BONE_MEAL = "useless.dead_coral_block_to_bone_meal";
	public static final String DEAD_CORAL_FAN_TO_BONE_MEAL = "useless.dead_coral_fan_to_bone_meal";
	private static final String[] USELESS = {CURED_FLESH_SMOKING, CURED_FLESH_CAMPFIRE, CURED_FLESH_TO_LEATHER,
			DEAD_BUSH_TO_STICKS, DEAD_CORAL_BLOCK_TO_BONE_MEAL, DEAD_CORAL_TO_BONE_MEAL, DEAD_CORAL_FAN_TO_BONE_MEAL};

	// Vanilla Backport integration: only loaded when that mod is installed. Key = "vanillabackport.<name>".
	public static final String[] VANILLA_BACKPORT = {
			"blue_egg_to_egg", "brown_egg_to_egg", "copper_horse_armor",
			"copper_nautilus_armor", "iron_nautilus_armor", "golden_nautilus_armor", "diamond_nautilus_armor"};

	public static String uncraftable(String item) {
		return "uncraftable." + item;
	}

	public static void registerDefaults() {
		for (String key : new String[]{BUNDLE, LODESTONE, SADDLE, LEAD, COPPER_TRAPDOOR, NAME_TAG}) {
			ConfigManager.registerDefault(key, true);
		}
		for (String item : UNCRAFTABLE) {
			ConfigManager.registerDefault(uncraftable(item), !UNCRAFTABLE_OFF_BY_DEFAULT.contains(item));
		}
		for (String key : USELESS) ConfigManager.registerDefault(key, true);
		for (String name : VANILLA_BACKPORT) ConfigManager.registerDefault("vanillabackport." + name, true);
	}
}
