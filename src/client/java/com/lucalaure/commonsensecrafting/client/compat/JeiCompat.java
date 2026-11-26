package com.lucalaure.commonsensecrafting.client.compat;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.enchanting.TableConversion;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** JEI page for the enchanting table's bottle and apple options. Loaded only if JEI is installed. */
@JeiPlugin
public class JeiCompat implements IModPlugin {
	public static final RecipeType<TableConversion.Offer> TYPE =
			RecipeType.create(CommonSenseCrafting.MOD_ID, "enchanting_table", TableConversion.Offer.class);

	@Override
	public ResourceLocation getPluginUid() {
		return CommonSenseCrafting.id("jei_plugin");
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addRecipes(TYPE, TableConversion.allOffers(ConfigManager.get().enchanting));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(Items.ENCHANTING_TABLE), TYPE);
	}

	private static final class Category implements IRecipeCategory<TableConversion.Offer> {
		private final IDrawable icon;
		private final IDrawable arrow;

		Category(IGuiHelper gui) {
			this.icon = gui.createDrawableItemStack(new ItemStack(Items.ENCHANTING_TABLE));
			this.arrow = gui.getRecipeArrow();
		}

		@Override public RecipeType<TableConversion.Offer> getRecipeType() { return TYPE; }
		@Override public Component getTitle() { return Component.translatable("gui.commonsensecrafting.enchanting_table"); }
		@Override public IDrawable getIcon() { return icon; }
		@Override public int getWidth() { return ViewerText.WIDTH; }
		@Override public int getHeight() { return ViewerText.HEIGHT; }

		@Override
		public void setRecipe(IRecipeLayoutBuilder builder, TableConversion.Offer offer, IFocusGroup focuses) {
			builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStack(new ItemStack(offer.input()));
			if (offer.lapis() > 0) {
				builder.addSlot(RecipeIngredientRole.INPUT, 21, 1).addItemStack(new ItemStack(Items.LAPIS_LAZULI, offer.lapis()));
			}
			builder.addSlot(RecipeIngredientRole.OUTPUT, 77, 1).addItemStack(new ItemStack(offer.result()));
		}

		@Override
		public void draw(TableConversion.Offer offer, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
			arrow.draw(g, 46, 1);
			int y = 22;
			for (Component line : ViewerText.lines(offer)) {
				g.drawString(Minecraft.getInstance().font, line, 0, y, ViewerText.COLOR, false);
				y += 11;
			}
		}
	}
}
