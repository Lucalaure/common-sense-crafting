package com.lucalaure.commonsensecrafting.client.compat;

import com.lucalaure.commonsensecrafting.enchanting.TableConversion;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Text shown under an enchanting table conversion in EMI and JEI. */
final class ViewerText {
	private ViewerText() {}

	static final int WIDTH = 120;
	static final int HEIGHT = 46;
	static final int COLOR = 0x404040;

	static List<Component> lines(TableConversion.Offer offer) {
		List<Component> lines = new ArrayList<>();
		lines.add(offer.costsLevels()
				? Component.translatable(offer.cost() == 1 ? "container.enchant.level.one" : "container.enchant.level.many", offer.cost())
				: Component.translatable("container.commonsensecrafting.xp_points", offer.cost()));
		if (offer.shelvesNeeded() > 0) {
			lines.add(Component.translatable("gui.commonsensecrafting.bookshelves_needed", offer.shelvesNeeded()));
		}
		return lines;
	}
}
