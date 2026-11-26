package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

public class ModItemTagProvider extends FabricTagProvider.ItemTagProvider {
	public ModItemTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	protected void addTags(HolderLookup.Provider registries) {
		getOrCreateTagBuilder(ModTags.METAL_NUGGETS)
				.add(Items.IRON_NUGGET, Items.GOLD_NUGGET)
				.addOptionalTag(ModTags.C_COPPER_NUGGETS);
	}
}
