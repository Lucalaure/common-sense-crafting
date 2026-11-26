package com.lucalaure.commonsensecrafting.mixin;

import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.enchanting.EnchantingMenuExtras;
import com.lucalaure.commonsensecrafting.enchanting.TableConversion;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Server side of the enchanting table's "Fill with experience" / "Enchant apple" option.
 *
 * Anti-exploit notes:
 * - The server never trusts the client: on click it re-reads the slot, the config, the
 *   bookshelves, the lapis and the player's XP, and only then pays and converts.
 * - The item slot holds at most one item in vanilla (and shift-click inserts one), so one
 *   click converts exactly one item, in place.
 * - Prices and mode are synced through extra data slots, so a client with a different
 *   config still shows the server's prices.
 */
@Mixin(EnchantmentMenu.class)
public abstract class EnchantmentMenuMixin extends AbstractContainerMenu implements EnchantingMenuExtras {
	@Shadow @Final private Container enchantSlots;
	@Shadow @Final private ContainerLevelAccess access;

	@Unique private DataSlot commonsensecrafting$mode;
	@Unique private DataSlot commonsensecrafting$cost;
	@Unique private DataSlot commonsensecrafting$lapis;
	@Unique private DataSlot commonsensecrafting$shelvesNeeded;
	@Unique private DataSlot commonsensecrafting$shelvesFound;

	protected EnchantmentMenuMixin(@Nullable MenuType<?> type, int id) {
		super(type, id);
	}

	/** Both sides build the menu through this constructor, so the extra slots line up. */
	@Inject(method = "<init>(ILnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/inventory/ContainerLevelAccess;)V",
			at = @At("TAIL"))
	private void commonsensecrafting$addSlots(int id, Inventory inventory, ContainerLevelAccess access, CallbackInfo ci) {
		commonsensecrafting$mode = addDataSlot(DataSlot.standalone());
		commonsensecrafting$cost = addDataSlot(DataSlot.standalone());
		commonsensecrafting$lapis = addDataSlot(DataSlot.standalone());
		commonsensecrafting$shelvesNeeded = addDataSlot(DataSlot.standalone());
		commonsensecrafting$shelvesFound = addDataSlot(DataSlot.standalone());
	}

	/** Server only (access is NULL on the client): work out which option, if any, to show. */
	@Inject(method = "slotsChanged", at = @At("RETURN"))
	private void commonsensecrafting$updateOffer(Container container, CallbackInfo ci) {
		if (container != enchantSlots || commonsensecrafting$mode == null) return;
		access.execute((level, pos) -> {
			TableConversion.Offer offer = TableConversion.offerFor(enchantSlots.getItem(0), ConfigManager.get().enchanting);
			if (offer == null) {
				commonsensecrafting$mode.set(TableConversion.NONE);
			} else {
				int shelves = offer.shelvesNeeded() > 0 ? TableConversion.countBookshelves(level, pos) : 0;
				boolean shelvesOk = shelves >= offer.shelvesNeeded();
				commonsensecrafting$mode.set(offer.mode() == TableConversion.APPLE && !shelvesOk
						? TableConversion.APPLE_NO_SHELVES : offer.mode());
				commonsensecrafting$cost.set(offer.cost());
				commonsensecrafting$lapis.set(offer.lapis());
				commonsensecrafting$shelvesNeeded.set(offer.shelvesNeeded());
				commonsensecrafting$shelvesFound.set(shelves);
			}
			broadcastChanges();
		});
	}

	@Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
	private void commonsensecrafting$click(Player player, int button, CallbackInfoReturnable<Boolean> cir) {
		if (commonsensecrafting$mode == null || commonsensecrafting$mode.get() == TableConversion.NONE) return; // vanilla enchanting
		if (button != 0) { cir.setReturnValue(false); return; } // only the first row is shown

		if (player.level().isClientSide) {
			// Client: only decides whether to send the click. Uses the server's synced values.
			cir.setReturnValue(TableConversion.canAfford(player, commonsensecrafting$mode.get(), commonsensecrafting$cost.get(),
					commonsensecrafting$lapis.get(), enchantSlots.getItem(1).getCount()));
			return;
		}

		boolean[] done = {false};
		access.execute((level, pos) -> {
			// Re-derive everything from the current server state.
			ItemStack item = enchantSlots.getItem(0);
			ItemStack lapis = enchantSlots.getItem(1);
			TableConversion.Offer offer = TableConversion.offerFor(item, ConfigManager.get().enchanting);
			if (offer == null) return;
			if (offer.shelvesNeeded() > 0 && TableConversion.countBookshelves(level, pos) < offer.shelvesNeeded()) return;
			if (!TableConversion.canAfford(player, offer.mode(), offer.cost(), offer.lapis(), lapis.getCount())) return;

			if (!player.hasInfiniteMaterials()) {
				if (offer.costsLevels()) player.giveExperienceLevels(-offer.cost());
				else player.giveExperiencePoints(-offer.cost());
				lapis.shrink(offer.lapis());
				if (lapis.isEmpty()) enchantSlots.setItem(1, ItemStack.EMPTY);
			}
			enchantSlots.setItem(0, new ItemStack(offer.result()));
			player.awardStat(Stats.ENCHANT_ITEM);
			level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1.0F,
					level.random.nextFloat() * 0.1F + 0.9F);
			enchantSlots.setChanged(); // re-runs slotsChanged, which hides the option for the new item
			done[0] = true;
		});
		cir.setReturnValue(done[0]);
	}

	@Override public int commonsensecrafting$mode() { return commonsensecrafting$mode == null ? 0 : commonsensecrafting$mode.get(); }
	@Override public int commonsensecrafting$cost() { return commonsensecrafting$cost.get(); }
	@Override public int commonsensecrafting$lapisCost() { return commonsensecrafting$lapis.get(); }
	@Override public int commonsensecrafting$shelvesNeeded() { return commonsensecrafting$shelvesNeeded.get(); }
	@Override public int commonsensecrafting$shelvesFound() { return commonsensecrafting$shelvesFound.get(); }
}
