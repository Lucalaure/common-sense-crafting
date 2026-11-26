package com.lucalaure.commonsensecrafting.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Crafting-grid recipes that are already loaded, used to avoid adding a recipe that
 * would match the same grid as an existing one (which would make the result depend on
 * load order, or show up twice in the recipe book).
 */
final class CraftingIndex {
	/** One crafting recipe. {@code cells} is row-major, null for an empty cell; shapeless recipes have no cells. */
	private record Entry(@Nullable ResourceLocation id, boolean shaped, int width, int height,
						 List<Set<String>> cells, List<Set<String>> slots) {}

	private final Map<Integer, List<Entry>> bySlotCount = new HashMap<>();

	// ---- building ------------------------------------------------------------------------

	void addShaped(JsonObject recipe, TagResolver tags) {
		add(parse(null, recipe, tags));
	}

	void addShapeless(JsonObject recipe, TagResolver tags) {
		add(parse(null, recipe, tags));
	}

	/** Adds any crafting recipe (shaped or shapeless), remembering its ID for clash reports. */
	void add(ResourceLocation id, JsonObject recipe, TagResolver tags) {
		add(parse(id, recipe, tags));
	}

	private void add(@Nullable Entry entry) {
		if (entry != null) bySlotCount.computeIfAbsent(entry.slots.size(), k -> new ArrayList<>()).add(entry);
	}

	/** Shaped or shapeless crafting recipe -> entry, or null for anything else. */
	private static @Nullable Entry parse(@Nullable ResourceLocation id, JsonObject recipe, TagResolver tags) {
		String type = RecipeJson.type(recipe);
		if (type.equals("minecraft:crafting_shaped")) {
			List<String> pattern = RecipeJson.trimmedPattern(recipe);
			if (pattern == null || pattern.isEmpty() || !recipe.has("key")) return null;
			JsonObject key = recipe.getAsJsonObject("key");
			int h = pattern.size(), w = pattern.get(0).length();
			List<Set<String>> cells = new ArrayList<>(w * h);
			List<Set<String>> slots = new ArrayList<>();
			for (String row : pattern) {
				for (char c : row.toCharArray()) {
					if (c == ' ') { cells.add(null); continue; }
					Set<String> items = RecipeJson.ingredientItems(key.get(String.valueOf(c)), tags);
					if (items == null) items = Set.of(); // unreadable (custom) ingredient: matches nothing we know
					cells.add(items);
					slots.add(items);
				}
			}
			return new Entry(id, true, w, h, cells, slots);
		}
		if (type.equals("minecraft:crafting_shapeless") && recipe.has("ingredients")) {
			List<Set<String>> slots = new ArrayList<>();
			for (JsonElement e : recipe.getAsJsonArray("ingredients")) {
				Set<String> items = RecipeJson.ingredientItems(e, tags);
				slots.add(items == null ? Set.of() : items);
			}
			return new Entry(id, false, 0, 0, null, slots);
		}
		return null;
	}

	/** Registers a recipe we just generated, so later generators don't collide with it. */
	void addGeneratedShapeless(List<String> items) {
		add(new Entry(null, false, 0, 0, null, items.stream().map(Set::of).toList()));
	}

	void addGeneratedShaped(List<String> pattern, String item) {
		int h = pattern.size(), w = pattern.get(0).length();
		List<Set<String>> cells = new ArrayList<>();
		List<Set<String>> slots = new ArrayList<>();
		for (String row : pattern) for (char c : row.toCharArray()) {
			Set<String> s = c == ' ' ? null : Set.of(item);
			cells.add(s);
			if (s != null) slots.add(s);
		}
		add(new Entry(null, true, w, h, cells, slots));
	}

	// ---- queries -------------------------------------------------------------------------

	/** Would a shapeless recipe of exactly these items clash with an indexed recipe? */
	boolean conflictsShapeless(List<String> items) {
		return findClash(new Entry(null, false, 0, 0, null, items.stream().map(Set::of).toList())) != null;
	}

	/** Would a shaped recipe (pattern using {@code #} for {@code item}) clash with an indexed recipe? */
	boolean conflictsShaped(List<String> pattern, String item) {
		int h = pattern.size(), w = pattern.get(0).length();
		List<Set<String>> cells = new ArrayList<>();
		List<Set<String>> slots = new ArrayList<>();
		for (String row : pattern) for (char c : row.toCharArray()) {
			Set<String> s = c == ' ' ? null : Set.of(item);
			cells.add(s);
			if (s != null) slots.add(s);
		}
		return findClash(new Entry(null, true, w, h, cells, slots)) != null;
	}

	/**
	 * The ID of an indexed recipe that can be matched by the same crafting grid as {@code recipe}
	 * (some arrangement of items satisfies both), or null. Indexed entries without an ID report
	 * as {@code minecraft:unknown}.
	 */
	@Nullable ResourceLocation findClash(JsonObject recipe, TagResolver tags) {
		Entry mine = parse(null, recipe, tags);
		return mine == null ? null : findClash(mine);
	}

	private @Nullable ResourceLocation findClash(Entry mine) {
		for (Entry other : bySlotCount.getOrDefault(mine.slots.size(), List.of())) {
			if (clash(mine, other)) return other.id != null ? other.id : ResourceLocation.withDefaultNamespace("unknown");
		}
		return null;
	}

	private static boolean clash(Entry a, Entry b) {
		if (a.shaped && b.shaped) {
			return a.width == b.width && a.height == b.height && (gridOverlap(a, b, false) || gridOverlap(a, b, true));
		}
		return slotsOverlap(a.slots, b.slots); // shapeless on either side: any arrangement
	}

	/** Every cell empty in both, or sharing at least one item (b optionally mirrored). */
	private static boolean gridOverlap(Entry a, Entry b, boolean mirrored) {
		int w = a.width;
		for (int y = 0; y < a.height; y++) for (int x = 0; x < w; x++) {
			Set<String> ca = a.cells.get(y * w + x);
			Set<String> cb = b.cells.get(y * w + (mirrored ? w - 1 - x : x));
			if (ca == null || cb == null) { if (ca != cb) return false; continue; }
			if (Collections.disjoint(ca, cb)) return false;
		}
		return true;
	}

	/** Can each slot of a be paired with a distinct slot of b that shares an item? (tiny bipartite match) */
	private static boolean slotsOverlap(List<Set<String>> a, List<Set<String>> b) {
		return a.size() == b.size() && assign(a, 0, b, new boolean[b.size()]);
	}

	private static boolean assign(List<Set<String>> a, int i, List<Set<String>> b, boolean[] used) {
		if (i == a.size()) return true;
		for (int s = 0; s < b.size(); s++) {
			if (!used[s] && !Collections.disjoint(a.get(i), b.get(s))) {
				used[s] = true;
				if (assign(a, i + 1, b, used)) return true;
				used[s] = false;
			}
		}
		return false;
	}
}
