package com.lucalaure.commonsensecrafting.datagen;

import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;

/** Static recipes, their unlock advancements and tags. Output goes to src/main/generated. */
public class CommonSenseCraftingDataGen implements DataGeneratorEntrypoint {
	@Override
	public void onInitializeDataGenerator(FabricDataGenerator generator) {
		FabricDataGenerator.Pack pack = generator.createPack();
		pack.addProvider(ModItemTagProvider::new);
		pack.addProvider(BackportRecipeProvider::new);
		pack.addProvider(UncraftableRecipeProvider::new);
		pack.addProvider(UselessRecipeProvider::new);
		pack.addProvider(ModModelProvider::new);
		pack.addProvider(ModLanguageProvider::new);
	}
}
