package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricModelProvider;
import net.minecraft.data.models.BlockModelGenerators;
import net.minecraft.data.models.ItemModelGenerators;
import net.minecraft.data.models.model.ModelTemplates;

public class ModModelProvider extends FabricModelProvider {
	public ModModelProvider(FabricDataOutput output) {
		super(output);
	}

	@Override
	public void generateBlockStateModels(BlockModelGenerators generator) {}

	@Override
	public void generateItemModels(ItemModelGenerators generator) {
		// Texture: Zombie Leather's smoked rotten flesh (Unlicense), see THIRD_PARTY_NOTICES.md.
		generator.generateFlatItem(ModItems.CURED_FLESH, ModelTemplates.FLAT_ITEM);
	}
}
