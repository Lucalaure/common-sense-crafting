package com.lucalaure.commonsensecrafting.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** Reading and writing recipe JSON in the 1.21.1 format. */
final class RecipeJson {
	private RecipeJson() {}

	// ---- reading -------------------------------------------------------------------------

	static String type(JsonObject recipe) {
		JsonElement t = recipe.get("type");
		return t != null && t.isJsonPrimitive() ? normalise(t.getAsString()) : "";
	}

	/** Result item ID, or null if missing or not a registered item. */
	static String resultId(JsonObject recipe) {
		JsonElement r = recipe.get("result");
		if (r == null) return null;
		String id = null;
		if (r.isJsonPrimitive()) id = r.getAsString();
		else if (r.isJsonObject()) {
			JsonObject o = r.getAsJsonObject();
			if (o.has("id")) id = o.get("id").getAsString();
			else if (o.has("item")) id = o.get("item").getAsString();
		}
		return id != null && isItem(id) ? normalise(id) : null;
	}

	static int resultCount(JsonObject recipe) {
		JsonElement r = recipe.get("result");
		if (r != null && r.isJsonObject() && r.getAsJsonObject().has("count")) {
			return r.getAsJsonObject().get("count").getAsInt();
		}
		return 1;
	}

	/**
	 * Items an ingredient accepts (tags resolved), or null for something we can't read
	 * (custom ingredient types). Never empty unless the tag itself is empty.
	 */
	static Set<String> ingredientItems(JsonElement ingredient, TagResolver tags) {
		if (ingredient == null || ingredient.isJsonNull()) return null;
		Set<String> out = new LinkedHashSet<>();
		if (ingredient.isJsonArray()) {
			for (JsonElement e : ingredient.getAsJsonArray()) {
				Set<String> part = ingredientItems(e, tags);
				if (part == null) return null;
				out.addAll(part);
			}
			return out;
		}
		if (ingredient.isJsonPrimitive()) { // 1.21.2+ string form, tolerated
			String s = ingredient.getAsString();
			if (s.startsWith("#")) return tagItems(s.substring(1), tags);
			if (isItem(s)) out.add(normalise(s));
			return out;
		}
		JsonObject o = ingredient.getAsJsonObject();
		if (o.has("item")) {
			String id = o.get("item").getAsString();
			if (isItem(id)) out.add(normalise(id));
			return out;
		}
		if (o.has("tag")) return tagItems(o.get("tag").getAsString(), tags);
		return null;
	}

	/** First entry of an ingredient written as an explicit item list, or null (tags, single items, unknown). */
	static String firstListedItem(JsonElement ingredient) {
		if (ingredient == null || !ingredient.isJsonArray() || ingredient.getAsJsonArray().isEmpty()) return null;
		JsonElement first = ingredient.getAsJsonArray().get(0);
		String id = null;
		if (first.isJsonObject() && first.getAsJsonObject().has("item")) id = first.getAsJsonObject().get("item").getAsString();
		else if (first.isJsonPrimitive() && !first.getAsString().startsWith("#")) id = first.getAsString();
		return id != null && isItem(id) ? normalise(id) : null;
	}

	private static Set<String> tagItems(String tag, TagResolver tags) {
		ResourceLocation id = ResourceLocation.tryParse(tag);
		return id == null ? null : tags.items(id);
	}

	static boolean isItem(String id) {
		ResourceLocation rl = ResourceLocation.tryParse(id);
		return rl != null && BuiltInRegistries.ITEM.containsKey(rl);
	}

	static String normalise(String id) {
		ResourceLocation rl = ResourceLocation.tryParse(id);
		return rl == null ? id : rl.toString();
	}

	/** A shaped recipe's pattern trimmed to its bounding box, like vanilla does. */
	static List<String> trimmedPattern(JsonObject recipe) {
		if (!recipe.has("pattern")) return null;
		List<String> rows = new ArrayList<>();
		for (JsonElement e : recipe.getAsJsonArray("pattern")) rows.add(e.getAsString());
		int top = Integer.MAX_VALUE, bottom = -1, left = Integer.MAX_VALUE, right = -1;
		for (int y = 0; y < rows.size(); y++) {
			String row = rows.get(y);
			for (int x = 0; x < row.length(); x++) {
				if (row.charAt(x) != ' ') {
					top = Math.min(top, y); bottom = Math.max(bottom, y);
					left = Math.min(left, x); right = Math.max(right, x);
				}
			}
		}
		if (bottom < 0) return List.of();
		List<String> out = new ArrayList<>();
		for (int y = top; y <= bottom; y++) {
			StringBuilder sb = new StringBuilder();
			String row = rows.get(y);
			for (int x = left; x <= right; x++) sb.append(x < row.length() ? row.charAt(x) : ' ');
			out.add(sb.toString());
		}
		return out;
	}

	// ---- writing -------------------------------------------------------------------------

	static JsonObject item(String id) {
		JsonObject o = new JsonObject();
		o.addProperty("item", id);
		return o;
	}

	static JsonObject result(String id, int count) {
		JsonObject o = new JsonObject();
		o.addProperty("id", id);
		if (count != 1) o.addProperty("count", count);
		return o;
	}

	static JsonObject shapeless(String category, List<String> ingredients, String result, int count) {
		JsonObject r = new JsonObject();
		r.addProperty("type", "minecraft:crafting_shapeless");
		r.addProperty("category", category);
		JsonArray ings = new JsonArray();
		ingredients.forEach(i -> ings.add(item(i)));
		r.add("ingredients", ings);
		r.add("result", result(result, count));
		return r;
	}

	/** Shaped recipe with a single key {@code #}. */
	static JsonObject shaped(String category, List<String> pattern, String input, String result, int count) {
		JsonObject r = new JsonObject();
		r.addProperty("type", "minecraft:crafting_shaped");
		r.addProperty("category", category);
		JsonArray p = new JsonArray();
		pattern.forEach(p::add);
		r.add("pattern", p);
		JsonObject key = new JsonObject();
		key.add("#", item(input));
		r.add("key", key);
		r.add("result", result(result, count));
		return r;
	}

	static JsonObject cooking(String type, String category, JsonElement ingredient, String result, float xp, int time) {
		JsonObject r = new JsonObject();
		r.addProperty("type", type);
		r.addProperty("category", category);
		r.add("ingredient", ingredient.deepCopy());
		r.add("result", result(result, 1));
		r.addProperty("experience", xp);
		r.addProperty("cookingtime", time);
		return r;
	}
}
