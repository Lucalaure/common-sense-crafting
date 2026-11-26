package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.ModItems;
import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigCondition;
import com.lucalaure.commonsensecrafting.config.RecipeKeys;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.concurrent.CompletableFuture;

/** Phase 4: uses for items that are otherwise useless. */
public class UselessRecipeProvider extends FabricRecipeProvider {
	public UselessRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void buildRecipes(RecipeOutput exporter) {
		Ingredient rottenFlesh = Ingredient.of(Items.ROTTEN_FLESH);

		// Rotten flesh -> Cured Flesh. 0.1 xp (not food's 0.35), since zombie farms make flesh in bulk.
		SimpleCookingRecipeBuilder.smelting(rottenFlesh, RecipeCategory.MISC, ModItems.CURED_FLESH, 0.1f, 200)
				.unlockedBy("has_rotten_flesh", has(Items.ROTTEN_FLESH))
				.save(when(exporter, RecipeKeys.CURED_FLESH_SMELTING), CommonSenseCrafting.id("cured_flesh_from_smelting"));
		SimpleCookingRecipeBuilder.smoking(rottenFlesh, RecipeCategory.MISC, ModItems.CURED_FLESH, 0.1f, 100)
				.unlockedBy("has_rotten_flesh", has(Items.ROTTEN_FLESH))
				.save(when(exporter, RecipeKeys.CURED_FLESH_SMOKING), CommonSenseCrafting.id("cured_flesh_from_smoking"));

		SimpleCookingRecipeBuilder.campfireCooking(rottenFlesh, RecipeCategory.MISC, ModItems.CURED_FLESH, 0.1f, 600)
				.unlockedBy("has_rotten_flesh", has(Items.ROTTEN_FLESH))
				.save(when(exporter, RecipeKeys.CURED_FLESH_CAMPFIRE), CommonSenseCrafting.id("cured_flesh_from_campfire_cooking"));

		ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.LEATHER)
				.pattern("##").pattern("##")
				.define('#', ModItems.CURED_FLESH)
				.unlockedBy("has_cured_flesh", has(ModItems.CURED_FLESH))
				.save(when(exporter, RecipeKeys.CURED_FLESH_TO_LEATHER), CommonSenseCrafting.id("leather_from_cured_flesh"));

		ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.STICK, 2)
				.requires(Items.DEAD_BUSH)
				.unlockedBy("has_dead_bush", has(Items.DEAD_BUSH))
				.save(when(exporter, RecipeKeys.DEAD_BUSH_TO_STICKS), CommonSenseCrafting.id("sticks_from_dead_bush"));

		Ingredient deadCoralBlocks = Ingredient.of(Items.DEAD_TUBE_CORAL_BLOCK, Items.DEAD_BRAIN_CORAL_BLOCK,
				Items.DEAD_BUBBLE_CORAL_BLOCK, Items.DEAD_FIRE_CORAL_BLOCK, Items.DEAD_HORN_CORAL_BLOCK);
		ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, 3)
				.requires(deadCoralBlocks)
				.unlockedBy("has_dead_coral_block", inventoryTrigger(net.minecraft.advancements.critereon.ItemPredicate.Builder.item()
						.of(Items.DEAD_TUBE_CORAL_BLOCK, Items.DEAD_BRAIN_CORAL_BLOCK, Items.DEAD_BUBBLE_CORAL_BLOCK,
								Items.DEAD_FIRE_CORAL_BLOCK, Items.DEAD_HORN_CORAL_BLOCK)))
				.save(when(exporter, RecipeKeys.DEAD_CORAL_BLOCK_TO_BONE_MEAL), CommonSenseCrafting.id("bone_meal_from_dead_coral_block"));

		Ingredient deadCoralFans = Ingredient.of(Items.DEAD_TUBE_CORAL_FAN, Items.DEAD_BRAIN_CORAL_FAN,
				Items.DEAD_BUBBLE_CORAL_FAN, Items.DEAD_FIRE_CORAL_FAN, Items.DEAD_HORN_CORAL_FAN);
		ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, 1)
				.requires(deadCoralFans)
				.unlockedBy("has_dead_coral_fan", inventoryTrigger(net.minecraft.advancements.critereon.ItemPredicate.Builder.item()
						.of(Items.DEAD_TUBE_CORAL_FAN, Items.DEAD_BRAIN_CORAL_FAN, Items.DEAD_BUBBLE_CORAL_FAN,
								Items.DEAD_FIRE_CORAL_FAN, Items.DEAD_HORN_CORAL_FAN)))
				.save(when(exporter, RecipeKeys.DEAD_CORAL_FAN_TO_BONE_MEAL), CommonSenseCrafting.id("bone_meal_from_dead_coral_fan"));

		ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, 1)
				.requires(Ingredient.of(Items.DEAD_TUBE_CORAL, Items.DEAD_BRAIN_CORAL, Items.DEAD_BUBBLE_CORAL,
						Items.DEAD_FIRE_CORAL, Items.DEAD_HORN_CORAL))
				.unlockedBy("has_dead_coral", inventoryTrigger(net.minecraft.advancements.critereon.ItemPredicate.Builder.item()
						.of(Items.DEAD_TUBE_CORAL, Items.DEAD_BRAIN_CORAL, Items.DEAD_BUBBLE_CORAL,
								Items.DEAD_FIRE_CORAL, Items.DEAD_HORN_CORAL)))
				.save(when(exporter, RecipeKeys.DEAD_CORAL_TO_BONE_MEAL), CommonSenseCrafting.id("bone_meal_from_dead_coral"));

		// Crossbow -> iron nugget, like vanilla's iron gear (0.1 xp, 200 / 100 ticks).
		Ingredient crossbow = Ingredient.of(Items.CROSSBOW);
		SimpleCookingRecipeBuilder.smelting(crossbow, RecipeCategory.MISC, Items.IRON_NUGGET, 0.1f, 200)
				.unlockedBy("has_crossbow", has(Items.CROSSBOW))
				.save(when(exporter, RecipeKeys.CROSSBOW_SMELTING), CommonSenseCrafting.id("iron_nugget_from_smelting_crossbow"));
		SimpleCookingRecipeBuilder.blasting(crossbow, RecipeCategory.MISC, Items.IRON_NUGGET, 0.1f, 100)
				.unlockedBy("has_crossbow", has(Items.CROSSBOW))
				.save(when(exporter, RecipeKeys.CROSSBOW_BLASTING), CommonSenseCrafting.id("iron_nugget_from_blasting_crossbow"));
	}

	private RecipeOutput when(RecipeOutput exporter, String key) {
		return withConditions(exporter, new ConfigCondition(key));
	}

	@Override
	public String getName() {
		return "Useless item recipes";
	}
}
