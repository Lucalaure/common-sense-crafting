package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.ModTags;
import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigCondition;
import com.lucalaure.commonsensecrafting.config.RecipeKeys;
import com.lucalaure.commonsensecrafting.recipe.BackportRecipes;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

/**
 * Phase 2: recipes from later versions, copied from that version's vanilla data
 * (misode/mcmeta {@code <version>-data} tags). Written to
 * {@code commonsensecrafting:backport/<name>}; {@link BackportRecipes} moves each one onto
 * {@code minecraft:<name>} at load, so the 1.21.1 recipe is replaced rather than duplicated.
 * Unlocks come from {@link com.lucalaure.commonsensecrafting.recipe.RecipeUnlocks}, so no
 * advancement is written for them (it would point at the pre-move ID).
 */
public class BackportRecipeProvider extends FabricRecipeProvider {
	public BackportRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void buildRecipes(RecipeOutput exporter) {
		RecipeOutput out = withoutAdvancements(exporter);

		// 1.21.2 bundle.json: "-" over "#", - = string, # = leather. Only while the bundle experiment is on.
		ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.BUNDLE)
				.pattern("-").pattern("#")
				.define('-', Items.STRING).define('#', Items.LEATHER)
				.unlockedBy("has_leather", has(Items.LEATHER))
				.save(when(out, RecipeKeys.BUNDLE, ResourceConditions.featuresEnabled(FeatureFlags.BUNDLE)), id("bundle"));

		// 1.21.5 lodestone.json
		ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.LODESTONE)
				.pattern("SSS").pattern("S#S").pattern("SSS")
				.define('S', Items.CHISELED_STONE_BRICKS).define('#', Items.IRON_INGOT)
				.unlockedBy("has_iron_ingot", has(Items.IRON_INGOT))
				.save(when(out, RecipeKeys.LODESTONE), id("lodestone"));

		// 1.21.6 saddle.json
		ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.SADDLE)
				.pattern(" X ").pattern("X#X")
				.define('X', Items.LEATHER).define('#', Items.IRON_INGOT)
				.unlockedBy("has_leather", has(Items.LEATHER))
				.save(when(out, RecipeKeys.SADDLE), id("saddle"));

		// 1.21.6 lead.json: 5 string, makes 2
		ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.LEAD, 2)
				.pattern("~~ ").pattern("~~ ").pattern("  ~")
				.define('~', Items.STRING)
				.unlockedBy("has_string", has(Items.STRING))
				.save(when(out, RecipeKeys.LEAD), id("lead"));

		// 1.21.9 copper_trapdoor.json: 4 ingots, makes 1
		ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, Items.COPPER_TRAPDOOR)
				.pattern("##").pattern("##")
				.define('#', Items.COPPER_INGOT)
				.unlockedBy("has_copper_ingot", has(Items.COPPER_INGOT))
				.save(when(out, RecipeKeys.COPPER_TRAPDOOR), id("copper_trapdoor"));

		// 26.1 name_tag.json: nugget top-right, paper bottom-left. Vanilla's key is #minecraft:metal_nuggets.
		ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.NAME_TAG)
				.pattern(" X").pattern("# ")
				.define('X', ModTags.METAL_NUGGETS).define('#', Items.PAPER)
				.unlockedBy("has_paper", has(Items.PAPER))
				.save(when(out, RecipeKeys.NAME_TAG), id("name_tag"));
	}

	private static ResourceLocation id(String name) {
		return CommonSenseCrafting.id(BackportRecipes.PREFIX + name);
	}

	private RecipeOutput when(RecipeOutput out, String key, ResourceCondition... extra) {
		ResourceCondition[] all = new ResourceCondition[extra.length + 1];
		all[0] = new ConfigCondition(key);
		System.arraycopy(extra, 0, all, 1, extra.length);
		return withConditions(out, all);
	}

	private static RecipeOutput withoutAdvancements(RecipeOutput base) {
		return new RecipeOutput() {
			@Override
			public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement) {
				base.accept(id, recipe, null);
			}

			@Override
			public Advancement.Builder advancement() {
				return base.advancement();
			}
		};
	}

	@Override
	public String getName() {
		return "Backport recipes";
	}
}
