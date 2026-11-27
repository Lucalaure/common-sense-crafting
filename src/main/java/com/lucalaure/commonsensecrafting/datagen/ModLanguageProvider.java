package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.ModItems;
import com.lucalaure.commonsensecrafting.ModTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.core.HolderLookup;

import java.util.concurrent.CompletableFuture;

/** en_us.json */
public class ModLanguageProvider extends FabricLanguageProvider {
	public ModLanguageProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, "en_us", registries);
	}

	@Override
	public void generateTranslations(HolderLookup.Provider registries, TranslationBuilder builder) {
		builder.add(ModItems.CURED_FLESH, "Cured Flesh");
		builder.add(ModTags.METAL_NUGGETS, "Metal Nuggets");
		builder.add("container.commonsensecrafting.fill_bottle", "Fill with experience");
		builder.add("container.commonsensecrafting.enchant_apple", "Enchant apple");
		builder.add("container.commonsensecrafting.xp_points", "%s Experience Points");
		builder.add("container.commonsensecrafting.bookshelves", "Needs %s bookshelves (found %s)");
		builder.add("message.commonsensecrafting.needs_levels", "Needs %s levels");
		builder.add("message.commonsensecrafting.needs_lapis", "Needs %s lapis lazuli in your inventory");
		builder.add("message.commonsensecrafting.needs_points", "Needs %s experience points");
		builder.add("message.commonsensecrafting.shortcut_disabled", "This shortcut is turned off");
		// Recipe viewers (EMI / JEI)
		builder.add("gui.commonsensecrafting.enchanting_table", "Enchanting Table");
		builder.add("emi.category.commonsensecrafting.enchanting_table", "Enchanting Table");
		builder.add("gui.commonsensecrafting.bookshelves_needed", "Needs %s bookshelves");
		builder.add("tooltip.commonsensecrafting.metal_salvage", "Smelts into %s × %s");
	}
}
