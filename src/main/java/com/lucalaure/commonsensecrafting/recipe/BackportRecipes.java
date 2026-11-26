package com.lucalaure.commonsensecrafting.recipe;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.*;

/**
 * Moves each backport recipe from {@code commonsensecrafting:backport/<name>} onto
 * {@code minecraft:<name>}.
 *
 * Why not ship {@code data/minecraft/recipe/lead.json} with a load condition directly:
 * when the top-most file for an ID fails its condition, Fabric drops the ID entirely
 * rather than falling back to vanilla's file, so turning the backport off would leave
 * no lead recipe at all. Here, a disabled backport is simply absent and vanilla's
 * 1.21.1 recipe stays. Either way there's one recipe per ID, so no recipe book duplicates.
 */
public final class BackportRecipes {
	private BackportRecipes() {}

	public static final String PREFIX = "backport/";

	/** Packs whose minecraft:* recipes count as vanilla (the bundle experiment ships its own pack). */
	private static final Set<String> VANILLA_PACKS = Set.of("vanilla", "bundle");

	/**
	 * @param moved     vanilla IDs now holding a backport
	 * @param displaced the recipe each backport replaced (to restore if the backport later yields)
	 * @param triggers  item -> recipe IDs, for recipe book unlocks
	 */
	record Result(Set<ResourceLocation> moved, Map<ResourceLocation, JsonElement> displaced,
				  Map<String, List<ResourceLocation>> triggers) {}

	/**
	 * Moves present backports in place. With {@code yieldToOthers}, a backport is dropped when
	 * the vanilla ID is already overridden by another mod or data pack, so that override wins.
	 */
	static Result move(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources, boolean yieldToOthers) {
		Set<ResourceLocation> moved = new LinkedHashSet<>();
		Map<ResourceLocation, JsonElement> displaced = new HashMap<>();
		Map<String, List<ResourceLocation>> triggers = new HashMap<>();
		for (ResourceLocation id : List.copyOf(recipes.keySet())) {
			if (!id.getNamespace().equals(CommonSenseCrafting.MOD_ID) || !id.getPath().startsWith(PREFIX)) continue;
			ResourceLocation target = ResourceLocation.withDefaultNamespace(id.getPath().substring(PREFIX.length()));
			JsonElement recipe = recipes.remove(id);

			if (yieldToOthers && recipes.containsKey(target)) {
				String pack = resources.getResource(ResourceLocation.withDefaultNamespace("recipe/" + target.getPath() + ".json"))
						.map(Resource::sourcePackId).orElse("vanilla");
				if (!VANILLA_PACKS.contains(pack)) {
					CommonSenseCrafting.LOGGER.info("Not backporting {}: pack '{}' already overrides it, keeping theirs", target, pack);
					continue;
				}
			}

			JsonElement previous = recipes.put(target, recipe);
			if (previous != null) displaced.put(target, previous);
			moved.add(target);
			if (recipe.isJsonObject() && recipe.getAsJsonObject().has("key")) {
				JsonObject key = recipe.getAsJsonObject().getAsJsonObject("key");
				for (String k : key.keySet()) {
					JsonElement ing = key.get(k);
					// Unlock on plain item ingredients (tags resolve later).
					if (ing.isJsonObject() && ing.getAsJsonObject().has("item")) {
						triggers.computeIfAbsent(RecipeJson.normalise(ing.getAsJsonObject().get("item").getAsString()),
								x -> new ArrayList<>()).add(target);
					}
				}
			}
		}
		if (!moved.isEmpty()) CommonSenseCrafting.LOGGER.info("Backported recipes active: {}", moved);
		return new Result(moved, displaced, triggers);
	}
}
