package com.lucalaure.commonsensecrafting.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.Reader;
import java.util.*;

/**
 * Item tags are not bound yet while recipes load on 1.21.1 (the tag manager is a
 * sibling reload listener), so this reads {@code data/<ns>/tags/item/*.json}
 * itself. It is only used to analyse recipes; the generated JSON keeps the tag.
 */
final class TagResolver {
	private static final String DIR = "tags/item";

	private final Map<ResourceLocation, List<JsonElement>> rawEntries = new HashMap<>();
	private final Map<ResourceLocation, Set<String>> resolved = new HashMap<>();

	TagResolver(ResourceManager resourceManager) {
		Map<ResourceLocation, List<Resource>> stacks =
				resourceManager.listResourceStacks(DIR, path -> path.getPath().endsWith(".json"));
		stacks.forEach((file, resources) -> {
			String path = file.getPath();
			ResourceLocation tagId = ResourceLocation.fromNamespaceAndPath(file.getNamespace(),
					path.substring(DIR.length() + 1, path.length() - ".json".length()));
			List<JsonElement> entries = new ArrayList<>();
			for (Resource resource : resources) { // lowest priority first
				try (Reader reader = resource.openAsReader()) {
					JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
					if (json.has("replace") && json.get("replace").getAsBoolean()) entries.clear();
					if (json.has("values")) json.getAsJsonArray("values").forEach(entries::add);
				} catch (Exception ignored) {
					// A broken tag file is reported by vanilla's own tag loader.
				}
			}
			rawEntries.put(tagId, entries);
		});
	}

	/** Every item in the tag, or an empty set if it doesn't exist. */
	Set<String> items(ResourceLocation tag) {
		return resolve(tag, new HashSet<>());
	}

	private Set<String> resolve(ResourceLocation tag, Set<ResourceLocation> visiting) {
		Set<String> cached = resolved.get(tag);
		if (cached != null) return cached;
		if (!visiting.add(tag)) return Set.of(); // cycle

		Set<String> out = new LinkedHashSet<>();
		for (JsonElement entry : rawEntries.getOrDefault(tag, List.of())) {
			String id = entry.isJsonObject() ? entry.getAsJsonObject().get("id").getAsString() : entry.getAsString();
			if (id.startsWith("#")) {
				ResourceLocation child = ResourceLocation.tryParse(id.substring(1));
				if (child != null) out.addAll(resolve(child, visiting));
			} else {
				ResourceLocation item = ResourceLocation.tryParse(id);
				if (item != null && BuiltInRegistries.ITEM.containsKey(item)) out.add(item.toString());
			}
		}
		visiting.remove(tag);
		Set<String> result = Collections.unmodifiableSet(out);
		resolved.put(tag, result);
		return result;
	}
}
