package com.lucalaure.commonsensecrafting.recipe;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ModConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Smelting metal equipment back into nuggets, scaled by durability.
 *
 * <p>On 1.21.1 a cooking recipe's result is always a single item, so the recipes generated for this
 * say "1 nugget" and the furnace mixin hands out the real amount: the full amount below for an
 * undamaged item, proportionally less for a worn one, never less than 1.
 */
public final class MetalSalvage {
	private MetalSalvage() {}

	/** What smelting one undamaged {@code item} gives. */
	public record Entry(String item, String nugget, int fullCount) {}

	/** Generated salvage recipe ID -> nuggets for an undamaged item. Replaced on every data reload. */
	private static volatile Map<ResourceLocation, Integer> recipeCounts = Map.of();

	public static void setRecipeCounts(Map<ResourceLocation, Integer> counts) {
		recipeCounts = Map.copyOf(counts);
	}

	/** Nuggets for an undamaged item if {@code recipeId} is a salvage recipe, otherwise 0. */
	public static int fullCountFor(ResourceLocation recipeId) {
		return recipeCounts.getOrDefault(recipeId, 0);
	}

	/** Reads {@code metal_salvage_list}; skips lines it can't use. Keys are item IDs. */
	public static Map<String, Entry> entries(ModConfig.Dynamic cfg, boolean log) {
		if (!cfg.metal_salvage || cfg.metal_salvage_list == null) return Collections.emptyMap();
		Map<String, Entry> out = new LinkedHashMap<>();
		for (String line : cfg.metal_salvage_list) {
			String[] p = line.split(",");
			if (p.length != 3) { warn(log, line); continue; }
			String item = RecipeJson.normalise(p[0].trim()), nugget = RecipeJson.normalise(p[1].trim());
			int nuggets;
			try { nuggets = Integer.parseInt(p[2].trim()); } catch (NumberFormatException e) { warn(log, line); continue; }
			if (nuggets < 1) { warn(log, line); continue; }
			if (!RecipeJson.isItem(item) || !RecipeJson.isItem(nugget)) {
				// The built-in Vanilla Backport lines are expected to be missing without that mod.
				if (!ModConfig.Dynamic.VANILLA_BACKPORT_SALVAGE.contains(line.trim())) warn(log, line);
				continue;
			}
			int full = Math.max(1, Math.round(nuggets * cfg.metalSalvagePercent() / 100f));
			out.put(item, new Entry(item, nugget, Math.min(64, full)));
		}
		return out;
	}

	private static Object cacheKey;
	private static Map<String, Entry> cache = Map.of();

	/** {@link #entries} for the current config, re-read only when the config object changes (for tooltips). */
	public static synchronized Map<String, Entry> cachedEntries(ModConfig.Dynamic cfg) {
		Object key = java.util.List.of(cfg.metal_salvage, cfg.metalSalvagePercent(),
				cfg.metal_salvage_list == null ? java.util.List.of() : java.util.List.copyOf(cfg.metal_salvage_list));
		if (!key.equals(cacheKey)) {
			cache = entries(cfg, false);
			cacheKey = key;
		}
		return cache;
	}

	/** Scales {@code fullCount} by the stack's remaining durability (items without durability give it all). */
	public static int scaled(int fullCount, ItemStack stack) {
		if (fullCount <= 0) return 0;
		if (!stack.isDamageableItem()) return fullCount;
		int max = stack.getMaxDamage();
		if (max <= 0) return fullCount;
		int remaining = Math.max(0, max - stack.getDamageValue());
		return Math.max(1, (int) ((long) fullCount * remaining / max));
	}

	private static void warn(boolean log, String line) {
		if (log) CommonSenseCrafting.LOGGER.warn("Config metal_salvage_list: can't read '{}', expected 'item, nugget, nuggets' with known items", line);
	}
}
