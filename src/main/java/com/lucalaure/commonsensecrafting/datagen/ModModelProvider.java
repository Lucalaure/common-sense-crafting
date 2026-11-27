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
		// Texture: Undead Leather's rotten_leather.png (MPL-2.0), see THIRD_PARTY_NOTICES.md.
		generator.generateFlatItem(ModItems.CURED_FLESH, ModelTemplates.FLAT_ITEM);
	}
}
