package com.lucalaure.commonsensecrafting.enchanting;

import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.config.ModConfig;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

/**
 * Sneak + right-click an enchanting table while holding a glass bottle or golden apple to
 * convert one of them without opening the table screen. Same prices and bookshelf rule as the
 * table options, but the lapis comes from the player's inventory. Works even when another mod
 * replaces the table's screen.
 */
public final class TableShortcut {
	private TableShortcut() {}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.isSpectator() || !player.isSecondaryUseActive()) return InteractionResult.PASS;
			ItemStack held = player.getItemInHand(hand);
			if (!held.is(Items.GOLDEN_APPLE) && !held.is(Items.GLASS_BOTTLE)) return InteractionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			if (!level.getBlockState(pos).is(Blocks.ENCHANTING_TABLE)) return InteractionResult.PASS;

			// Client: claim the click so the item isn't used (apple eaten) and the server gets the
			// packet. The server decides everything else.
			if (level.isClientSide) return InteractionResult.SUCCESS;
			return tryConvert(player, level, pos, held, ConfigManager.get().enchanting);
		});
	}

	private static InteractionResult tryConvert(Player player, Level level, BlockPos pos, ItemStack held, ModConfig.Enchanting cfg) {
		boolean apple = held.is(Items.GOLDEN_APPLE);
		boolean enabled = apple ? cfg.apple_enabled && cfg.apple_sneak_use_enabled : cfg.bottle_enabled && cfg.bottle_sneak_use_enabled;
		TableConversion.Offer offer = enabled ? TableConversion.offerFor(held, cfg) : null;
		if (offer == null) {
			tell(player, Component.translatable("message.commonsensecrafting.shortcut_disabled"));
			return InteractionResult.FAIL;
		}

		if (offer.shelvesNeeded() > 0) {
			int shelves = TableConversion.countBookshelves(level, pos);
			if (shelves < offer.shelvesNeeded()) {
				tell(player, Component.translatable("container.commonsensecrafting.bookshelves", offer.shelvesNeeded(), shelves));
				return InteractionResult.FAIL;
			}
		}

		if (!player.hasInfiniteMaterials()) {
			if (offer.costsLevels() ? player.experienceLevel < offer.cost() : TableConversion.totalExperiencePoints(player) < offer.cost()) {
				tell(player, Component.translatable(offer.costsLevels()
						? "message.commonsensecrafting.needs_levels" : "message.commonsensecrafting.needs_points", offer.cost()));
				return InteractionResult.FAIL;
			}
			if (countLapis(player.getInventory()) < offer.lapis()) {
				tell(player, Component.translatable("message.commonsensecrafting.needs_lapis", offer.lapis()));
				return InteractionResult.FAIL;
			}
			if (offer.costsLevels()) player.giveExperienceLevels(-offer.cost());
			else player.giveExperiencePoints(-offer.cost());
			removeLapis(player.getInventory(), offer.lapis());
		}

		held.consume(1, player);
		ItemStack result = new ItemStack(offer.result());
		if (!player.getInventory().add(result)) player.drop(result, false);

		player.awardStat(Stats.ENCHANT_ITEM);
		level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F,
				level.random.nextFloat() * 0.1F + 0.9F);
		return InteractionResult.SUCCESS;
	}

	private static void tell(Player player, Component message) {
		player.displayClientMessage(message, true); // action bar
	}

	private static int countLapis(Inventory inv) {
		int count = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(Items.LAPIS_LAZULI)) count += stack.getCount();
		}
		return count;
	}

	private static void removeLapis(Inventory inv, int amount) {
		for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
			ItemStack stack = inv.getItem(i);
			if (!stack.is(Items.LAPIS_LAZULI)) continue;
			int take = Math.min(amount, stack.getCount());
			stack.shrink(take);
			amount -= take;
		}
		inv.setChanged();
	}
}
