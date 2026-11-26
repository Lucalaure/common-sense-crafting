package com.lucalaure.commonsensecrafting.recipe;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/**
 * Drops this mod's static recipes (Phases 2-4) wherever another mod or data pack already
 * has a recipe for the same input, so theirs wins and nothing is duplicated or unreachable:
 * - crafting: the same crafting grid could match both recipes;
 * - smelting / blasting / smoking / campfire: the same input item in the same kind of furnace.
 * A yielded backport gets the recipe it replaced (vanilla's 1.21.1 one) back.
 * Generated recipes (Phase 1) don't need this: the generator already skips used grids.
 */
final class YieldToOtherMods {
	private YieldToOtherMods() {}

	private static final Set<String> COOKING = Set.of("minecraft:smelting", "minecraft:blasting",
			"minecraft:smoking", "minecraft:campfire_cooking");

	/** Returns the IDs of the recipes that were dropped. */
	static Set<ResourceLocation> apply(Map<ResourceLocation, JsonElement> recipes, TagResolver tags, BackportRecipes.Result backports) {
		CraftingIndex others = new CraftingIndex();
		Map<String, Map<String, ResourceLocation>> cookingInputs = new HashMap<>(); // type -> item -> recipe
		List<ResourceLocation> ours = new ArrayList<>();

		for (Map.Entry<ResourceLocation, JsonElement> e : recipes.entrySet()) {
			if (isOurs(e.getKey(), backports)) { ours.add(e.getKey()); continue; }
			if (!e.getValue().isJsonObject()) continue;
			JsonObject r = e.getValue().getAsJsonObject();
			try {
				String type = RecipeJson.type(r);
				if (COOKING.contains(type)) {
					Set<String> items = RecipeJson.ingredientItems(r.get("ingredient"), tags);
					if (items != null) for (String item : items) {
						cookingInputs.computeIfAbsent(type, t -> new HashMap<>()).putIfAbsent(item, e.getKey());
					}
				} else {
					others.add(e.getKey(), r, tags);
				}
			} catch (RuntimeException ignored) {
				// Malformed recipes are reported by vanilla.
			}
		}

		Set<ResourceLocation> yielded = new LinkedHashSet<>();
		for (ResourceLocation id : ours) {
			JsonElement element = recipes.get(id);
			if (element == null || !element.isJsonObject()) continue;
			JsonObject r = element.getAsJsonObject();
			ResourceLocation clash;
			String type = RecipeJson.type(r);
			if (COOKING.contains(type)) {
				clash = null;
				Set<String> items = RecipeJson.ingredientItems(r.get("ingredient"), tags);
				Map<String, ResourceLocation> byItem = cookingInputs.getOrDefault(type, Map.of());
				if (items != null) for (String item : items) {
					if (byItem.containsKey(item)) { clash = byItem.get(item); break; }
				}
			} else {
				clash = others.findClash(r, tags);
			}
			if (clash == null) continue;

			recipes.remove(id);
			JsonElement original = backports.displaced().get(id);
			if (original != null) recipes.put(id, original);
			yielded.add(id);
			CommonSenseCrafting.LOGGER.warn("Dropped {} because {} already uses the same {}{}", id, clash,
					COOKING.contains(type) ? "input" : "crafting grid", original != null ? "; restored the 1.21.1 recipe" : "");
		}
		return yielded;
	}

	private static boolean isOurs(ResourceLocation id, BackportRecipes.Result backports) {
		return backports.moved().contains(id)
				|| (id.getNamespace().equals(CommonSenseCrafting.MOD_ID) && !id.getPath().startsWith("generated/"));
	}
}
