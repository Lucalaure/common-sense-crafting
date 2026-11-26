package com.lucalaure.commonsensecrafting.client.compat;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.enchanting.TableConversion;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/** EMI page for the enchanting table's bottle and apple options. Loaded only if EMI is installed. */
public class EmiCompat implements EmiPlugin {
	public static final EmiRecipeCategory CATEGORY =
			new EmiRecipeCategory(CommonSenseCrafting.id("enchanting_table"), EmiStack.of(Items.ENCHANTING_TABLE));

	@Override
	public void register(EmiRegistry registry) {
		registry.addCategory(CATEGORY);
		registry.addWorkstation(CATEGORY, EmiStack.of(Items.ENCHANTING_TABLE));
		for (TableConversion.Offer offer : TableConversion.allOffers(ConfigManager.get().enchanting)) {
			registry.addRecipe(new TableRecipe(offer));
		}
	}

	private record TableRecipe(TableConversion.Offer offer) implements EmiRecipe {
		@Override public EmiRecipeCategory getCategory() { return CATEGORY; }

		@Override
		public ResourceLocation getId() {
			// EMI convention: synthetic (non-data) recipe IDs start with "/".
			return CommonSenseCrafting.id("/enchanting_table/" + (offer.costsLevels() ? "apple" : "bottle"));
		}

		@Override
		public List<EmiIngredient> getInputs() {
			List<EmiIngredient> in = new ArrayList<>();
			in.add(EmiStack.of(offer.input()));
			if (offer.lapis() > 0) in.add(EmiStack.of(new ItemStack(Items.LAPIS_LAZULI, offer.lapis())));
			return in;
		}

		@Override public List<EmiStack> getOutputs() { return List.of(EmiStack.of(offer.result())); }
		@Override public int getDisplayWidth() { return ViewerText.WIDTH; }
		@Override public int getDisplayHeight() { return ViewerText.HEIGHT; }

		@Override
		public void addWidgets(WidgetHolder widgets) {
			widgets.addSlot(EmiStack.of(offer.input()), 0, 0);
			if (offer.lapis() > 0) widgets.addSlot(EmiStack.of(new ItemStack(Items.LAPIS_LAZULI, offer.lapis())), 20, 0);
			widgets.addTexture(EmiTexture.EMPTY_ARROW, 46, 1);
			widgets.addSlot(EmiStack.of(offer.result()), 76, 0).recipeContext(this);
			int y = 22;
			for (Component line : ViewerText.lines(offer)) {
				widgets.addText(line, 0, y, ViewerText.COLOR, false);
				y += 11;
			}
		}
	}
}
