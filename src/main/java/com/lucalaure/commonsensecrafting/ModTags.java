package com.lucalaure.commonsensecrafting;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class ModTags {
	private ModTags() {}

	/**
	 * Stand-in for 26.1's {@code #minecraft:metal_nuggets}, which 1.21.1 doesn't have:
	 * iron and gold nuggets, plus {@code #c:nuggets/copper} if a mod adds copper nuggets.
	 */
	public static final TagKey<Item> METAL_NUGGETS = TagKey.create(Registries.ITEM, CommonSenseCrafting.id("metal_nuggets"));

	public static final TagKey<Item> C_COPPER_NUGGETS =
			TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "nuggets/copper"));
}
