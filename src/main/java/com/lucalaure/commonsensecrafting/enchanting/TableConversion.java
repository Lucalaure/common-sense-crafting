package com.lucalaure.commonsensecrafting.enchanting;

import com.lucalaure.commonsensecrafting.config.ModConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EnchantingTableBlock;
import org.jetbrains.annotations.Nullable;

/**
 * The two non-enchantment options of the enchanting table (Phase 5):
 * glass bottle -> bottle o' enchanting, and golden apple -> enchanted golden apple.
 * The server decides everything; the client only reads the synced values to draw the button.
 */
public final class TableConversion {
	private TableConversion() {}

	// Synced "mode" values.
	public static final int NONE = 0;
	public static final int BOTTLE = 1;
	public static final int APPLE = 2;
	/** Apple in the slot, but too few bookshelves: shown greyed out. */
	public static final int APPLE_NO_SHELVES = 3;

	/** What the item in the slot turns into, and its price. Costs are XP points for the bottle, levels for the apple. */
	public record Offer(int mode, Item input, Item result, int cost, int lapis, int shelvesNeeded) {
		public boolean costsLevels() { return mode == APPLE || mode == APPLE_NO_SHELVES; }
	}

	/** The offer for this item, or null if it isn't one of ours (vanilla enchanting then runs as normal). */
	public static @Nullable Offer offerFor(ItemStack stack, ModConfig.Enchanting cfg) {
		if (stack.is(Items.GLASS_BOTTLE) && cfg.bottle_enabled) {
			return new Offer(BOTTLE, Items.GLASS_BOTTLE, Items.EXPERIENCE_BOTTLE, cfg.bottleXpCost(), cfg.bottleLapisCost(), 0);
		}
		if (stack.is(Items.GOLDEN_APPLE) && cfg.apple_enabled) {
			return new Offer(APPLE, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, cfg.appleLevelCost(), cfg.appleLapisCost(), cfg.appleBookshelves());
		}
		return null;
	}

	/** Every enabled offer, for recipe viewers (EMI/JEI). Uses the local config. */
	public static java.util.List<Offer> allOffers(ModConfig.Enchanting cfg) {
		java.util.List<Offer> list = new java.util.ArrayList<>();
		Offer bottle = offerFor(new ItemStack(Items.GLASS_BOTTLE), cfg);
		Offer apple = offerFor(new ItemStack(Items.GOLDEN_APPLE), cfg);
		if (bottle != null) list.add(bottle);
		if (apple != null) list.add(apple);
		return list;
	}

	/** Vanilla's bookshelf count (same offsets and "nothing in between" check as enchanting). */
	public static int countBookshelves(Level level, BlockPos table) {
		int count = 0;
		for (BlockPos offset : EnchantingTableBlock.BOOKSHELF_OFFSETS) {
			if (EnchantingTableBlock.isValidBookShelf(level, table, offset)) count++;
		}
		return count;
	}

	/** Can the player pay? Creative players always can. Same check on client (for greying out) and server. */
	public static boolean canAfford(Player player, int mode, int cost, int lapisCost, int lapisInSlot) {
		if (mode != BOTTLE && mode != APPLE) return false;
		if (player.hasInfiniteMaterials()) return true;
		if (lapisInSlot < lapisCost) return false;
		return mode == BOTTLE ? totalExperiencePoints(player) >= cost : player.experienceLevel >= cost;
	}

	/**
	 * The player's experience in points, from level and progress. {@code Player.totalExperience}
	 * isn't used because vanilla enchanting removes levels without updating it.
	 */
	public static int totalExperiencePoints(Player player) {
		int points = 0;
		for (int level = 0; level < player.experienceLevel; level++) points += pointsForLevel(level);
		return points + Math.round(player.experienceProgress * pointsForLevel(player.experienceLevel));
	}

	/** Same formula as {@code Player.getXpNeededForNextLevel()}, for any level. */
	static int pointsForLevel(int level) {
		if (level >= 30) return 112 + (level - 30) * 9;
		return level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
	}
}
