package com.lucalaure.commonsensecrafting;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ModItems {
	private ModItems() {}

	/** Smoked rotten flesh (smoker or campfire); 4 in a 2x2 make 1 leather. Not food. */
	public static final Item CURED_FLESH = Registry.register(BuiltInRegistries.ITEM,
			CommonSenseCrafting.id("cured_flesh"), new Item(new Item.Properties()));

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.INGREDIENTS)
				.register(entries -> entries.addAfter(Items.LEATHER, CURED_FLESH));
	}
}
