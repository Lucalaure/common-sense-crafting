package com.lucalaure.commonsensecrafting.datagen;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigCondition;
import com.lucalaure.commonsensecrafting.config.RecipeKeys;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.concurrent.CompletableFuture;

/**
 * Phase 3: recipes for items vanilla can't craft, only where an obvious recipe from
 * existing items exists. IDs are {@code commonsensecrafting:<item>}, each with a
 * "has the main ingredient" unlock advancement and the {@code uncraftable.<item>} toggle.
 */
public class UncraftableRecipeProvider extends FabricRecipeProvider {
	public UncraftableRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registries) {
		super(output, registries);
	}

	@Override
	public void buildRecipes(RecipeOutput exporter) {
		// Horse armour: the vanilla leather horse armour shape (X X / XXX / X X).
		horseArmor(exporter, Items.IRON_HORSE_ARMOR, Items.IRON_INGOT);
		horseArmor(exporter, Items.GOLDEN_HORSE_ARMOR, Items.GOLD_INGOT);
		horseArmor(exporter, Items.DIAMOND_HORSE_ARMOR, Items.DIAMOND);

		// Chainmail: the armour shapes in chains and iron nuggets. Chainmail is weaker than iron (12 armour
		// points a set against 15), so it must also be cheaper: a set is 164 nuggets of iron, 76% of iron's 216.
		// (All-chain shapes would cost 264, more than iron.) One chain = 1 ingot + 2 nuggets = 11 nuggets.
		shaped(RecipeCategory.COMBAT, Items.CHAINMAIL_HELMET, 1, Items.CHAIN, "NCN", "C C")       // 3 chains + 2 nuggets = 35
				.define('C', Items.CHAIN).define('N', Items.IRON_NUGGET)
				.save(when(exporter, Items.CHAINMAIL_HELMET), id(Items.CHAINMAIL_HELMET));
		shaped(RecipeCategory.COMBAT, Items.CHAINMAIL_CHESTPLATE, 1, Items.CHAIN, "C C", "NCN", "CNC") // 5 chains + 3 nuggets = 58
				.define('C', Items.CHAIN).define('N', Items.IRON_NUGGET)
				.save(when(exporter, Items.CHAINMAIL_CHESTPLATE), id(Items.CHAINMAIL_CHESTPLATE));
		shaped(RecipeCategory.COMBAT, Items.CHAINMAIL_LEGGINGS, 1, Items.CHAIN, "CNC", "N N", "C C")  // 4 chains + 3 nuggets = 47
				.define('C', Items.CHAIN).define('N', Items.IRON_NUGGET)
				.save(when(exporter, Items.CHAINMAIL_LEGGINGS), id(Items.CHAINMAIL_LEGGINGS));
		shaped(RecipeCategory.COMBAT, Items.CHAINMAIL_BOOTS, 1, Items.CHAIN, "C C", "N N")         // 2 chains + 2 nuggets = 24
				.define('C', Items.CHAIN).define('N', Items.IRON_NUGGET)
				.save(when(exporter, Items.CHAINMAIL_BOOTS), id(Items.CHAINMAIL_BOOTS));

		// Trident: prismarine shard prongs on an iron shaft.
		shaped(RecipeCategory.COMBAT, Items.TRIDENT, 1, Items.PRISMARINE_SHARD, "SSS", " I ", " I ")
				.define('S', Items.PRISMARINE_SHARD).define('I', Items.IRON_INGOT)
				.save(when(exporter, Items.TRIDENT), id(Items.TRIDENT));

		// Bell: a stick beam on top, a gold bell between two wall posts (any #minecraft:walls).
		shaped(RecipeCategory.DECORATIONS, Items.BELL, 1, Items.GOLD_INGOT, "SSS", "WGW")
				.define('S', Items.STICK).define('W', ItemTags.WALLS).define('G', Items.GOLD_INGOT)
				.save(when(exporter, Items.BELL), id(Items.BELL));

		// Totem: emerald eyes, echo shard heart, gold ingot body. Gold and emeralds are farmable, so the echo
		// shard (ancient cities only, not renewable) is the real cost. A nether star made the recipe pointless.
		shaped(RecipeCategory.COMBAT, Items.TOTEM_OF_UNDYING, 1, Items.ECHO_SHARD, "EGE", "GSG", "GGG")
				.define('E', Items.EMERALD).define('G', Items.GOLD_INGOT).define('S', Items.ECHO_SHARD)
				.save(when(exporter, Items.TOTEM_OF_UNDYING), id(Items.TOTEM_OF_UNDYING));

		// Enchanted golden apple: no crafting recipe; made at the enchanting table (Phase 5).

		shapeless(exporter, RecipeCategory.MISC, Items.GLOW_INK_SAC, 1, Items.INK_SAC, Items.GLOWSTONE_DUST);

		shaped(RecipeCategory.DECORATIONS, Items.COBWEB, 1, Items.STRING, "S S", " S ", "S S")
				.define('S', Items.STRING).save(when(exporter, Items.COBWEB), id(Items.COBWEB));

		surround(exporter, Items.GILDED_BLACKSTONE, 1, Items.BLACKSTONE, Items.GOLD_NUGGET, Items.BLACKSTONE);
		surround(exporter, Items.RED_SAND, 8, Items.RED_DYE, Items.SAND, Items.SAND);

		// Stone mixing, in the style of vanilla's diorite (CQ / QC -> 2).
		shaped(RecipeCategory.BUILDING_BLOCKS, Items.CALCITE, 2, Items.DIORITE, "DB", "BD")
				.define('D', Items.DIORITE).define('B', Items.BONE_MEAL)
				.save(when(exporter, Items.CALCITE), id(Items.CALCITE));
		shaped(RecipeCategory.BUILDING_BLOCKS, Items.TUFF, 2, Items.ANDESITE, "AC", "CA")
				.define('A', Items.ANDESITE).define('C', Items.COBBLED_DEEPSLATE)
				.save(when(exporter, Items.TUFF), id(Items.TUFF));

		shapeless(exporter, RecipeCategory.BUILDING_BLOCKS, Items.GRASS_BLOCK, 1, Items.DIRT, Items.SHORT_GRASS);
		shapeless(exporter, RecipeCategory.BUILDING_BLOCKS, Items.MYCELIUM, 1, Items.DIRT, Items.RED_MUSHROOM, Items.BROWN_MUSHROOM);
		shapeless(exporter, RecipeCategory.BUILDING_BLOCKS, Items.PODZOL, 1, Items.DIRT, Items.SPRUCE_LEAVES);

		// Disabled by default (makes amethyst infinitely renewable).
		surround(exporter, Items.BUDDING_AMETHYST, 1, Items.AMETHYST_BLOCK, Items.AMETHYST_SHARD, Items.AMETHYST_BLOCK);
	}

	// ---- helpers ---------------------------------------------------------------------------

	private void horseArmor(RecipeOutput exporter, Item armor, Item material) {
		shaped(RecipeCategory.COMBAT, armor, 1, material, "X X", "XXX", "X X")
				.define('X', material).save(when(exporter, armor), id(armor));
	}

	/** Shaped builder with the pattern and a "has <unlock>" criterion already set. */
	private static ShapedRecipeBuilder shaped(RecipeCategory category, ItemLike result, int count, ItemLike unlock, String... rows) {
		ShapedRecipeBuilder b = ShapedRecipeBuilder.shaped(category, result, count);
		for (String row : rows) b.pattern(row);
		return b.unlockedBy("has_" + path(unlock.asItem()), has(unlock));
	}

	/** 8 {@code ring} around 1 {@code centre}. */
	private void surround(RecipeOutput exporter, Item result, int count, ItemLike centre, ItemLike ring, ItemLike unlock) {
		shaped(RecipeCategory.BUILDING_BLOCKS, result, count, unlock, "###", "#C#", "###")
				.define('#', ring).define('C', centre).save(when(exporter, result), id(result));
	}

	/** Shapeless; unlocks on the first ingredient. */
	private void shapeless(RecipeOutput exporter, RecipeCategory category, Item result, int count, ItemLike... ingredients) {
		ShapelessRecipeBuilder b = ShapelessRecipeBuilder.shapeless(category, result, count);
		for (ItemLike i : ingredients) b.requires(i);
		b.unlockedBy("has_" + path(ingredients[0].asItem()), has(ingredients[0]))
				.save(when(exporter, result), id(result));
	}

	private RecipeOutput when(RecipeOutput exporter, Item result) {
		return withConditions(exporter, new ConfigCondition(RecipeKeys.uncraftable(path(result))));
	}

	private static net.minecraft.resources.ResourceLocation id(Item item) {
		return CommonSenseCrafting.id(path(item));
	}

	private static String path(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).getPath();
	}

	@Override
	public String getName() {
		return "Uncraftable item recipes";
	}
}
