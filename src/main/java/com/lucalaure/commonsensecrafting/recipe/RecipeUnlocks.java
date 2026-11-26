package com.lucalaure.commonsensecrafting.recipe;

import com.lucalaure.commonsensecrafting.config.ConfigManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.*;

/** Recipe book unlocks for generated recipes, plus the optional "unlock everything". */
public final class RecipeUnlocks {
	private RecipeUnlocks() {}

	/** Item ID -> generated recipes that use it. Replaced wholesale on every reload. */
	private static volatile Map<String, List<ResourceLocation>> triggers = Map.of();

	static void setTriggers(Map<String, List<ResourceLocation>> map) {
		Map<String, List<ResourceLocation>> copy = new HashMap<>();
		map.forEach((k, v) -> copy.put(k, List.copyOf(v)));
		triggers = Map.copyOf(copy);
	}

	public static void onItemObtained(ServerPlayer player, ItemStack stack) {
		if (stack.isEmpty() || triggers.isEmpty()) return;
		List<ResourceLocation> ids = triggers.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
		if (ids != null) award(player, ids);
	}

	/** On join and after /reload: unlock everything if configured, else whatever the inventory already qualifies for. */
	public static void onJoin(ServerPlayer player) {
		RecipeManager manager = player.server.getRecipeManager();
		if (ConfigManager.get().unlock_all_recipes) {
			player.awardRecipes(manager.getRecipes());
			return;
		}
		Set<ResourceLocation> ids = new LinkedHashSet<>();
		for (ItemStack stack : player.getInventory().items) {
			if (stack.isEmpty()) continue;
			List<ResourceLocation> forItem = triggers.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
			if (forItem != null) ids.addAll(forItem);
		}
		if (!ids.isEmpty()) award(player, ids);
	}

	private static void award(ServerPlayer player, Collection<ResourceLocation> ids) {
		RecipeManager manager = player.server.getRecipeManager();
		List<RecipeHolder<?>> toAward = new ArrayList<>();
		for (ResourceLocation id : ids) {
			if (player.getRecipeBook().contains(id)) continue;
			manager.byKey(id).ifPresent(toAward::add);
		}
		if (!toAward.isEmpty()) player.awardRecipes(toAward);
	}
}
