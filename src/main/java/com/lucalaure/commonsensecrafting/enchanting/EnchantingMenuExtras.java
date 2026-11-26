package com.lucalaure.commonsensecrafting.enchanting;

/** Added to {@code EnchantmentMenu} by mixin; values are synced from the server via data slots. */
public interface EnchantingMenuExtras {
	/** One of the {@link TableConversion} modes. */
	int commonsensecrafting$mode();

	/** XP points (bottle) or levels (apple). */
	int commonsensecrafting$cost();

	int commonsensecrafting$lapisCost();

	int commonsensecrafting$shelvesNeeded();

	int commonsensecrafting$shelvesFound();
}
