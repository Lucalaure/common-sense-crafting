package com.lucalaure.commonsensecrafting.recipe;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.config.ModConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;

import java.util.*;

/**
 * Generates recipes from the recipes that are already loaded (the approach of
 * Wishful Recipes by MarsThePlanet, MIT; re-implemented here, see THIRD_PARTY_NOTICES.md),
 * so modded blocks are covered too. Runs on every data reload.
 */
public final class DynamicRecipes {
	private DynamicRecipes() {}

	public static Map<ResourceLocation, JsonElement> generate(Map<ResourceLocation, JsonElement> recipes, ResourceManager resourceManager) {
		Map<ResourceLocation, JsonElement> working = new LinkedHashMap<>(recipes);
		ModConfig config = ConfigManager.get();
		TagResolver tags;
		Map<String, List<ResourceLocation>> backportTriggers = new HashMap<>();
		try {
			tags = new TagResolver(resourceManager);
			BackportRecipes.Result backports = BackportRecipes.move(working, resourceManager, config.yield_to_other_mods);
			Set<ResourceLocation> yielded = config.yield_to_other_mods
					? YieldToOtherMods.apply(working, tags, backports) : Set.of();
			backports.triggers().forEach((item, ids) -> {
				List<ResourceLocation> kept = ids.stream().filter(id -> !yielded.contains(id)).toList();
				if (!kept.isEmpty()) backportTriggers.put(item, kept);
			});
		} catch (Exception e) {
			CommonSenseCrafting.LOGGER.error("Preparing backport recipes failed; continuing with the unmodified recipe set", e);
			RecipeUnlocks.setTriggers(Map.of());
			return recipes;
		}
		try {
			return new Generator(working, tags, config, backportTriggers).run();
		} catch (Exception e) {
			CommonSenseCrafting.LOGGER.error("Recipe generation failed; continuing with the unmodified recipe set", e);
			RecipeUnlocks.setTriggers(backportTriggers);
			return working;
		}
	}

	private static final class Generator {
		private static final String COBBLESTONE = "minecraft:cobblestone";
		private static final String STONE_TAG = "minecraft:stone_crafting_materials";

		private final Map<ResourceLocation, JsonElement> input;
		private final Map<ResourceLocation, JsonElement> out;
		private final ModConfig.Dynamic cfg;
		private final TagResolver tags;
		private final CraftingIndex crafting = new CraftingIndex();

		// Facts collected by the scan.
		private final Map<String, List<String>> slabCandidates = new LinkedHashMap<>();
		private final Map<String, List<String>> stairCandidates = new LinkedHashMap<>();
		private final Map<String, List<String>> wallCandidates = new LinkedHashMap<>();
		private final Map<String, String> slabs = new LinkedHashMap<>();   // slab -> block
		private final Map<String, String> stairs = new LinkedHashMap<>();  // stair -> block
		private final Map<String, String> walls = new LinkedHashMap<>();   // wall -> block
		private final Map<String, String> blockOf = new HashMap<>();       // item -> its 3x3 storage block
		private final Set<String> stonecutterInputs = new HashSet<>();
		private final Map<String, Integer> stonecutterYield = new HashMap<>(); // "in|out" -> count
		private final Set<String> blastingInputs = new HashSet<>();
		private final Set<String> smeltingInputs = new HashSet<>();
		private final List<JsonObject> smelting = new ArrayList<>();
		private final List<JsonObject> blasting = new ArrayList<>();

		// Output bookkeeping.
		private final Map<String, List<ResourceLocation>> triggers = new HashMap<>();
		private final Map<String, Integer> counts = new TreeMap<>();
		private int clashes, disabled;

		Generator(Map<ResourceLocation, JsonElement> input, TagResolver tags, ModConfig config,
				Map<String, List<ResourceLocation>> initialTriggers) {
			this.input = input;
			initialTriggers.forEach((k, v) -> triggers.computeIfAbsent(k, x -> new ArrayList<>()).addAll(v));
			this.out = new LinkedHashMap<>(input);
			this.cfg = config.dynamic;
			this.tags = tags;
		}

		Map<ResourceLocation, JsonElement> run() {
			Map<String, MetalSalvage.Entry> salvage = MetalSalvage.entries(cfg, true);
			if (!salvage.isEmpty()) stripFlatSalvage(salvage);
			scan();
			slabCandidates.forEach((r, c) -> slabs.put(r, baseBlock(r, c, "_slab")));
			stairCandidates.forEach((r, c) -> stairs.put(r, baseBlock(r, c, "_stairs")));
			wallCandidates.forEach((r, c) -> walls.put(r, baseBlock(r, c, "_wall")));

			if (cfg.slabs_to_blocks) slabsToBlocks();
			if (cfg.stairs_to_blocks) stairs();
			if (cfg.walls_to_blocks) wallsToBlocks();
			if (cfg.unpacking) unpacking();
			if (cfg.blasting_glass) blastingGlass();
			if (cfg.blasting_stonecutter_blocks) blastingStonecutterBlocks();
			if (cfg.blasting_raw_metal_blocks || cfg.smelting_raw_metal_blocks) rawMetalBlocks();
			if (cfg.extra_blasting) extraBlasting();
			if (cfg.stone_crafting_materials) stoneCraftingMaterials();
			metalSalvage(salvage);

			RecipeUnlocks.setTriggers(triggers);
			int total = counts.values().stream().mapToInt(Integer::intValue).sum();
			CommonSenseCrafting.LOGGER.info("Generated {} recipes {}; skipped {} that would clash with existing recipes, {} disabled in config",
					total, counts, clashes, disabled);
			return out;
		}

		// ---- scan ------------------------------------------------------------------------

		private void scan() {
			for (JsonElement element : input.values()) {
				if (!element.isJsonObject()) continue;
				JsonObject r = element.getAsJsonObject();
				try {
					switch (RecipeJson.type(r)) {
						case "minecraft:crafting_shaped" -> { crafting.addShaped(r, tags); scanShaped(r); }
						case "minecraft:crafting_shapeless" -> crafting.addShapeless(r, tags);
						case "minecraft:stonecutting" -> scanStonecutting(r);
						case "minecraft:smelting" -> { smelting.add(r); addAll(smeltingInputs, r.get("ingredient")); }
						case "minecraft:blasting" -> { blasting.add(r); addAll(blastingInputs, r.get("ingredient")); }
						default -> {}
					}
				} catch (RuntimeException e) {
					// A malformed recipe is reported by vanilla when it parses it; just don't learn from it.
				}
			}
		}

		private void addAll(Set<String> target, JsonElement ingredient) {
			Set<String> items = RecipeJson.ingredientItems(ingredient, tags);
			if (items != null) target.addAll(items);
		}

		private void scanShaped(JsonObject r) {
			String result = RecipeJson.resultId(r);
			List<String> pattern = RecipeJson.trimmedPattern(r);
			if (result == null || pattern == null || pattern.isEmpty() || !r.has("key")) return;

			// Only single-ingredient patterns matter here.
			Character keyChar = null;
			StringBuilder mask = new StringBuilder();
			for (String row : pattern) {
				for (char c : row.toCharArray()) {
					if (c == ' ') { mask.append(' '); continue; }
					if (keyChar == null) keyChar = c;
					else if (keyChar != c) return;
					mask.append('#');
				}
				mask.append('/');
			}
			if (keyChar == null) return;
			JsonElement keyIngredient = r.getAsJsonObject("key").get(String.valueOf(keyChar));
			Set<String> items = RecipeJson.ingredientItems(keyIngredient, tags);
			if (items == null || items.isEmpty()) return;
			int count = RecipeJson.resultCount(r);
			// Candidates for the block a slab/stair/wall turns back into: the only item, or every item of an
			// explicit list (sandstone or chiseled sandstone). Tags with several items are too vague.
			List<String> single = items.size() == 1 || RecipeJson.firstListedItem(keyIngredient) != null
					? List.copyOf(items) : null;

			switch (mask.toString()) {
				case "###/" -> { if (count == 6 && single != null && isBlock(result, SlabBlock.class)) slabCandidates.putIfAbsent(result, single); }
				case "###/###/" -> { if (count == 6 && single != null && isBlock(result, WallBlock.class)) wallCandidates.putIfAbsent(result, single); }
				case "#  /## /###/", "  #/ ##/###/" -> { if (single != null && isBlock(result, StairBlock.class)) stairCandidates.putIfAbsent(result, single); }
				case "###/###/###/" -> { if (count == 1) for (String item : items) blockOf.putIfAbsent(item, result); }
				default -> {}
			}
		}

		/**
		 * Picks which of several accepted blocks a slab/stair/wall converts back into: the one that
		 * stonecuts into it, then a name match (quartz_slab -> quartz_block), then the first listed.
		 */
		private String baseBlock(String result, List<String> candidates, String suffix) {
			if (candidates.size() == 1) return candidates.get(0);
			for (String c : candidates) if (stonecutterYield.containsKey(c + "|" + result)) return c;
			if (result.endsWith(suffix)) {
				String stem = result.substring(0, result.length() - suffix.length());
				for (String name : List.of(stem, stem + "s", stem + "_block", stem + "_planks")) {
					if (candidates.contains(name)) return name;
				}
			}
			return candidates.get(0);
		}

		private void scanStonecutting(JsonObject r) {
			Set<String> items = RecipeJson.ingredientItems(r.get("ingredient"), tags);
			String result = RecipeJson.resultId(r);
			if (items == null || result == null) return;
			stonecutterInputs.addAll(items);
			int count = RecipeJson.resultCount(r);
			for (String item : items) stonecutterYield.merge(item + "|" + result, count, Math::max);
		}

		private static boolean isBlock(String itemId, Class<? extends Block> type) {
			Item item = BuiltInRegistries.ITEM.get(ResourceLocation.parse(itemId));
			return item instanceof BlockItem bi && type.isInstance(bi.getBlock());
		}

		// ---- generators ------------------------------------------------------------------

		/** 2 slabs -> 1 block. Shapeless; falls back to side-by-side when 2 stacked slabs already craft something (e.g. chiseled stone bricks). */
		private void slabsToBlocks() {
			slabs.forEach((slab, block) -> {
				List<String> two = List.of(slab, slab);
				if (!crafting.conflictsShapeless(two)) {
					if (emit("slab_to_block", slab, RecipeJson.shapeless("building", two, block, 1), List.of(slab)))
						crafting.addGeneratedShapeless(two);
				} else if (!crafting.conflictsShaped(List.of("##"), slab)) {
					if (emit("slab_to_block", slab, RecipeJson.shaped("building", List.of("##"), slab, block, 1), List.of(slab)))
						crafting.addGeneratedShaped(List.of("##"), slab);
				} else {
					clash("slab_to_block", slab);
				}
			});
		}

		private void stairs() {
			stairs.forEach((stair, block) -> {
				int perBlock = stonecutterYield.getOrDefault(block + "|" + stair, 1);

				// N stairs -> 1 block, where N is how many stairs one block makes, so nothing can be duplicated.
				if (perBlock <= 9) {
					List<String> ings = Collections.nCopies(perBlock, stair);
					if (crafting.conflictsShapeless(ings)) clash("stairs_to_block", stair);
					else if (emit("stairs_to_block", stair, RecipeJson.shapeless("building", ings, block, 1), List.of(stair)))
						crafting.addGeneratedShapeless(ings);
				}
			});
		}

		private void wallsToBlocks() {
			walls.forEach((wall, block) -> {
				List<String> one = List.of(wall);
				if (crafting.conflictsShapeless(one)) clash("wall_to_block", wall);
				else if (emit("wall_to_block", wall, RecipeJson.shapeless("building", one, block, 1), one))
					crafting.addGeneratedShapeless(one);
			});
		}

		private void unpacking() {
			for (String line : cfg.unpacking_list) {
				String[] p = split(line, 3, "unpacking_list");
				if (p == null) continue;
				int count;
				try { count = Integer.parseInt(p[2]); } catch (NumberFormatException e) { badLine("unpacking_list", line); continue; }
				if (count < 1 || count > 64) { badLine("unpacking_list", line); continue; }
				List<String> one = List.of(p[0]);
				if (crafting.conflictsShapeless(one)) clash("unpacking", p[0]);
				else if (emit("unpacking", p[0], RecipeJson.shapeless("misc", one, p[1], count), one))
					crafting.addGeneratedShapeless(one);
			}
		}

		/** Blasting for whatever smelts into glass (sand, red sand and modded sands via #smelts_to_glass). */
		private void blastingGlass() {
			for (JsonObject r : smelting) {
				if ("minecraft:glass".equals(RecipeJson.resultId(r))) blastingCopyOf(r, "blasting_glass");
			}
		}

		/** Blasting for every smelting recipe that takes or makes a stonecutter-compatible block. */
		private void blastingStonecutterBlocks() {
			for (JsonObject r : smelting) {
				Set<String> items = RecipeJson.ingredientItems(r.get("ingredient"), tags);
				String result = RecipeJson.resultId(r);
				if (items == null || result == null) continue;
				boolean stone = stonecutterInputs.contains(result) || items.stream().anyMatch(stonecutterInputs::contains);
				if (stone) blastingCopyOf(r, "blasting_stone");
			}
		}

		private void blastingCopyOf(JsonObject smeltingRecipe, String kind) {
			Set<String> items = RecipeJson.ingredientItems(smeltingRecipe.get("ingredient"), tags);
			String result = RecipeJson.resultId(smeltingRecipe);
			if (items == null || items.isEmpty() || result == null) return;
			if (items.stream().anyMatch(blastingInputs::contains)) return; // already blastable
			float xp = smeltingRecipe.has("experience") ? smeltingRecipe.get("experience").getAsFloat() : 0f;
			int time = smeltingRecipe.has("cookingtime") ? smeltingRecipe.get("cookingtime").getAsInt() : 200;
			JsonObject recipe = RecipeJson.cooking("minecraft:blasting", "blocks", smeltingRecipe.get("ingredient"), result, xp, Math.max(1, time / 2));
			if (emit(kind, items.iterator().next(), recipe, items)) blastingInputs.addAll(items);
		}

		/** Raw metal block -> metal block, found from "raw item blasts into ingot" plus both 3x3 storage recipes. */
		private void rawMetalBlocks() {
			for (JsonObject r : List.copyOf(blasting)) {
				Set<String> items = RecipeJson.ingredientItems(r.get("ingredient"), tags);
				String result = RecipeJson.resultId(r);
				if (items == null || result == null) continue;
				String metalBlock = blockOf.get(result);
				if (metalBlock == null) continue;
				float xp = r.has("experience") ? r.get("experience").getAsFloat() : 0f;
				for (String raw : items) {
					String rawBlock = blockOf.get(raw);
					if (rawBlock == null || rawBlock.equals(metalBlock)) continue;
					JsonObject ing = RecipeJson.item(rawBlock);
					int time = Math.max(1, cfg.raw_metal_blocks_blasting_time);
					if (cfg.blasting_raw_metal_blocks && !blastingInputs.contains(rawBlock)
							&& emit("blasting_raw_block", rawBlock, RecipeJson.cooking("minecraft:blasting", "blocks", ing, metalBlock, xp * 9, time), List.of(rawBlock))) {
						blastingInputs.add(rawBlock);
					}
					if (cfg.smelting_raw_metal_blocks && !smeltingInputs.contains(rawBlock)
							&& emit("smelting_raw_block", rawBlock, RecipeJson.cooking("minecraft:smelting", "blocks", ing, metalBlock, xp * 9, time * 2), List.of(rawBlock))) {
						smeltingInputs.add(rawBlock);
					}
				}
			}
		}

		private void extraBlasting() {
			for (String line : cfg.extra_blasting_list) {
				String[] p = split(line, 3, "extra_blasting_list");
				if (p == null) continue;
				float xp;
				try { xp = Float.parseFloat(p[2]); } catch (NumberFormatException e) { badLine("extra_blasting_list", line); continue; }
				if (blastingInputs.contains(p[0])) continue; // something already blasts it
				JsonObject recipe = RecipeJson.cooking("minecraft:blasting", "blocks", RecipeJson.item(p[0]), p[1], xp, 100);
				if (emit("extra_blasting", p[0], recipe, List.of(p[0]))) blastingInputs.add(p[0]);
			}
		}

		/** Rewrites the listed recipes in place so any stone crafting material works where cobblestone did. */
		private void stoneCraftingMaterials() {
			Set<String> targets = new HashSet<>();
			for (String s : cfg.stone_crafting_materials_list) targets.add(RecipeJson.normalise(s.trim()));
			int changed = 0;
			for (Map.Entry<ResourceLocation, JsonElement> e : input.entrySet()) {
				if (!e.getValue().isJsonObject()) continue;
				JsonObject r = e.getValue().getAsJsonObject();
				String type = RecipeJson.type(r);
				if (!type.startsWith("minecraft:crafting_shape")) continue;
				String result = RecipeJson.resultId(r);
				if (result == null || !targets.contains(result)) continue;
				JsonObject copy = r.deepCopy();
				boolean replaced = false;
				if (copy.has("key")) {
					JsonObject key = copy.getAsJsonObject("key");
					for (String k : List.copyOf(key.keySet())) {
						JsonElement v = key.get(k);
						if (isCobblestone(v)) { key.add(k, stoneTag()); replaced = true; }
						else if (v.isJsonArray()) replaced |= replaceInArray(v.getAsJsonArray());
					}
				}
				if (copy.has("ingredients")) replaced |= replaceInArray(copy.getAsJsonArray("ingredients"));
				if (replaced) { out.put(e.getKey(), copy); changed++; }
			}
			if (changed > 0) counts.merge("stone_crafting_materials", changed, Integer::sum);
		}

		private boolean replaceInArray(JsonArray array) {
			boolean replaced = false;
			for (int i = 0; i < array.size(); i++) {
				if (isCobblestone(array.get(i))) { array.set(i, stoneTag()); replaced = true; }
			}
			return replaced;
		}

		private static boolean isCobblestone(JsonElement e) {
			if (e.isJsonPrimitive()) return COBBLESTONE.equals(RecipeJson.normalise(e.getAsString()));
			return e.isJsonObject() && e.getAsJsonObject().size() == 1 && e.getAsJsonObject().has("item")
					&& COBBLESTONE.equals(RecipeJson.normalise(e.getAsJsonObject().get("item").getAsString()));
		}

		private static JsonObject stoneTag() {
			JsonObject o = new JsonObject();
			o.addProperty("tag", STONE_TAG);
			return o;
		}

		/**
		 * Takes the listed items out of existing smelting/blasting recipes that turn them into the same
		 * nugget (vanilla's flat "any iron tool -> 1 nugget"), so the scaled salvage recipes replace them.
		 * Recipes that list items through a tag are left alone; the item then keeps that recipe.
		 */
		private void stripFlatSalvage(Map<String, MetalSalvage.Entry> salvage) {
			int stripped = 0;
			for (Map.Entry<ResourceLocation, JsonElement> e : List.copyOf(input.entrySet())) {
				if (!e.getValue().isJsonObject()) continue;
				JsonObject r = e.getValue().getAsJsonObject();
				String type = RecipeJson.type(r);
				if (!type.equals("minecraft:smelting") && !type.equals("minecraft:blasting")) continue;
				String result = RecipeJson.resultId(r);
				JsonElement ing = r.get("ingredient");
				if (result == null || ing == null) continue;

				List<JsonElement> parts = new ArrayList<>();
				if (ing.isJsonArray()) ing.getAsJsonArray().forEach(parts::add);
				else parts.add(ing);
				JsonArray kept = new JsonArray();
				boolean removed = false;
				for (JsonElement part : parts) {
					String item = plainItem(part);
					MetalSalvage.Entry entry = item == null ? null : salvage.get(item);
					if (entry != null && entry.nugget().equals(result)) { removed = true; stripped++; }
					else kept.add(part);
				}
				if (!removed) continue;
				if (kept.isEmpty()) {
					input.remove(e.getKey());
					out.remove(e.getKey());
				} else {
					JsonObject copy = r.deepCopy();
					copy.add("ingredient", kept.size() == 1 ? kept.get(0) : kept);
					input.put(e.getKey(), copy);
					out.put(e.getKey(), copy);
				}
			}
			CommonSenseCrafting.LOGGER.debug("Metal salvage replaced {} flat nugget smelting entries", stripped);
		}

		/** An ingredient that is exactly one item ({"item": ...} or a bare ID), else null. */
		private static String plainItem(JsonElement part) {
			if (part.isJsonPrimitive()) return RecipeJson.normalise(part.getAsString());
			if (part.isJsonObject() && part.getAsJsonObject().size() == 1 && part.getAsJsonObject().has("item"))
				return RecipeJson.normalise(part.getAsJsonObject().get("item").getAsString());
			return null;
		}

		/** Smelting (200 ticks) and blasting (100 ticks) for each listed item, unless something else already cooks it. */
		private void metalSalvage(Map<String, MetalSalvage.Entry> salvage) {
			Map<ResourceLocation, Integer> fullCounts = new HashMap<>();
			for (MetalSalvage.Entry entry : salvage.values()) {
				JsonObject ing = RecipeJson.item(entry.item());
				if (!smeltingInputs.contains(entry.item())) {
					ResourceLocation id = emitId("metal_salvage_smelting", entry.item(),
							RecipeJson.cooking("minecraft:smelting", "misc", ing, entry.nugget(), 0.1f, 200), List.of(entry.item()));
					if (id != null) { smeltingInputs.add(entry.item()); fullCounts.put(id, entry.fullCount()); }
				}
				if (!blastingInputs.contains(entry.item())) {
					ResourceLocation id = emitId("metal_salvage_blasting", entry.item(),
							RecipeJson.cooking("minecraft:blasting", "misc", ing, entry.nugget(), 0.1f, 100), List.of(entry.item()));
					if (id != null) { blastingInputs.add(entry.item()); fullCounts.put(id, entry.fullCount()); }
				}
			}
			MetalSalvage.setRecipeCounts(fullCounts);
		}

		// ---- helpers ---------------------------------------------------------------------

		/** Adds a generated recipe with ID {@code commonsensecrafting:generated/<kind>/<ns>/<path>}. */
		private boolean emit(String kind, String keyItem, JsonObject recipe, Collection<String> triggerItems) {
			return emitId(kind, keyItem, recipe, triggerItems) != null;
		}

		/** Like {@link #emit}, returning the new recipe's ID, or null if it wasn't added. */
		private ResourceLocation emitId(String kind, String keyItem, JsonObject recipe, Collection<String> triggerItems) {
			ResourceLocation key = ResourceLocation.parse(keyItem);
			ResourceLocation id = CommonSenseCrafting.id("generated/" + kind + "/" + key.getNamespace() + "/" + key.getPath());
			if (out.containsKey(id)) return null;
			if (ConfigManager.isGeneratedDisabled(id.toString())) { disabled++; return null; }
			out.put(id, recipe);
			for (String item : triggerItems) triggers.computeIfAbsent(item, k -> new ArrayList<>()).add(id);
			counts.merge(kind, 1, Integer::sum);
			return id;
		}

		private void clash(String kind, String item) {
			clashes++;
			CommonSenseCrafting.LOGGER.debug("Skipped {} for {}: an existing recipe already uses that grid", kind, item);
		}

		private String[] split(String line, int parts, String list) {
			String[] p = line.split(",");
			if (p.length != parts) { badLine(list, line); return null; }
			for (int i = 0; i < parts; i++) p[i] = p[i].trim();
			for (int i = 0; i < 2; i++) {
				if (!RecipeJson.isItem(p[i])) {
					CommonSenseCrafting.LOGGER.warn("Config {}: unknown item '{}' in '{}', skipping", list, p[i], line);
					return null;
				}
				p[i] = RecipeJson.normalise(p[i]);
			}
			return p;
		}

		private static void badLine(String list, String line) {
			CommonSenseCrafting.LOGGER.warn("Config {}: can't read '{}', expected 'input, output, number'", list, line);
		}
	}
}
