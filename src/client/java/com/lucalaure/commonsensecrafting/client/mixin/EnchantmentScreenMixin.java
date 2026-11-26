package com.lucalaure.commonsensecrafting.client.mixin;

import com.lucalaure.commonsensecrafting.enchanting.EnchantingMenuExtras;
import com.lucalaure.commonsensecrafting.enchanting.TableConversion;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the single "Fill with experience" / "Enchant apple" option over the first offer row.
 * Clicking needs no client hook: vanilla's mouseClicked asks menu.clickMenuButton, which the
 * menu mixin answers from the synced values; the server re-checks everything.
 */
@Mixin(EnchantmentScreen.class)
public abstract class EnchantmentScreenMixin extends AbstractContainerScreen<EnchantmentMenu> {
	@Unique private static final ResourceLocation SLOT = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot");
	@Unique private static final ResourceLocation SLOT_HIGHLIGHTED = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot_highlighted");
	@Unique private static final ResourceLocation SLOT_DISABLED = ResourceLocation.withDefaultNamespace("container/enchanting_table/enchantment_slot_disabled");

	// Vanilla's enchanting text colours.
	@Unique private static final int TEXT = 0x685E4A;
	@Unique private static final int TEXT_HOVER = 0xFFFF80;
	@Unique private static final int TEXT_DISABLED = (0x685E4A & 0xFEFEFE) >> 1;
	@Unique private static final int COST = 0x80FF20;
	@Unique private static final int COST_DISABLED = 0x407F10;

	protected EnchantmentScreenMixin(EnchantmentMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Unique
	private EnchantingMenuExtras commonsensecrafting$extras() {
		return (EnchantingMenuExtras) this.menu;
	}

	@Unique
	private boolean commonsensecrafting$usable() {
		EnchantingMenuExtras ex = commonsensecrafting$extras();
		return this.minecraft != null && this.minecraft.player != null
				&& TableConversion.canAfford(this.minecraft.player, ex.commonsensecrafting$mode(), ex.commonsensecrafting$cost(),
				ex.commonsensecrafting$lapisCost(), this.menu.getGoldCount());
	}

	@Unique
	private boolean commonsensecrafting$hovered(int mouseX, int mouseY) {
		int x = this.leftPos + 60, y = this.topPos + 14;
		return mouseX >= x && mouseX < x + 108 && mouseY >= y && mouseY < y + 19;
	}

	@Inject(method = "renderBg", at = @At("TAIL"))
	private void commonsensecrafting$drawOption(GuiGraphics g, float partialTick, int mouseX, int mouseY, CallbackInfo ci) {
		EnchantingMenuExtras ex = commonsensecrafting$extras();
		int mode = ex.commonsensecrafting$mode();
		if (mode == TableConversion.NONE) return;

		boolean usable = commonsensecrafting$usable();
		boolean hover = usable && commonsensecrafting$hovered(mouseX, mouseY);
		int x = this.leftPos + 60, y = this.topPos + 14;
		g.blitSprite(!usable ? SLOT_DISABLED : hover ? SLOT_HIGHLIGHTED : SLOT, x, y, 108, 19);

		// Lapis icon (vanilla's 1/2/3 lapis sprites).
		int lapis = Math.max(1, Math.min(3, ex.commonsensecrafting$lapisCost()));
		g.blitSprite(ResourceLocation.withDefaultNamespace("container/enchanting_table/level_" + lapis + (usable ? "" : "_disabled")),
				x + 1, y + 1, 16, 16);

		// Label, scaled down so "Fill with experience" fits the 86px text area.
		Component label = Component.translatable(mode == TableConversion.BOTTLE
				? "container.commonsensecrafting.fill_bottle" : "container.commonsensecrafting.enchant_apple");
		g.pose().pushPose();
		g.pose().translate(x + 20, y + 2, 0);
		g.pose().scale(0.75F, 0.75F, 1.0F);
		g.drawString(this.font, label, 0, 0, usable ? (hover ? TEXT_HOVER : TEXT) : TEXT_DISABLED, false);
		g.pose().popPose();

		// Cost, bottom right like vanilla's level number.
		String cost = mode == TableConversion.BOTTLE ? ex.commonsensecrafting$cost() + " XP" : String.valueOf(ex.commonsensecrafting$cost());
		g.drawString(this.font, cost, x + 20 + 86 - this.font.width(cost), y + 9, usable ? COST : COST_DISABLED);
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void commonsensecrafting$tooltip(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		EnchantingMenuExtras ex = commonsensecrafting$extras();
		int mode = ex.commonsensecrafting$mode();
		if (mode == TableConversion.NONE || !commonsensecrafting$hovered(mouseX, mouseY) || this.minecraft == null || this.minecraft.player == null) return;

		boolean creative = this.minecraft.player.hasInfiniteMaterials();
		int cost = ex.commonsensecrafting$cost(), lapisCost = ex.commonsensecrafting$lapisCost();
		List<Component> lines = new ArrayList<>();
		lines.add(Component.translatable(mode == TableConversion.BOTTLE
				? "container.commonsensecrafting.fill_bottle" : "container.commonsensecrafting.enchant_apple").withStyle(ChatFormatting.WHITE));

		if (mode == TableConversion.APPLE_NO_SHELVES) {
			lines.add(Component.translatable("container.commonsensecrafting.bookshelves",
					ex.commonsensecrafting$shelvesNeeded(), ex.commonsensecrafting$shelvesFound()).withStyle(ChatFormatting.RED));
		}
		if (!creative) {
			lines.add(Component.empty());
			if (lapisCost > 0) {
				boolean ok = this.menu.getGoldCount() >= lapisCost;
				lines.add(Component.translatable(lapisCost == 1 ? "container.enchant.lapis.one" : "container.enchant.lapis.many", lapisCost)
						.withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.RED));
			}
			if (mode == TableConversion.BOTTLE) {
				boolean ok = TableConversion.totalExperiencePoints(this.minecraft.player) >= cost;
				lines.add(Component.translatable("container.commonsensecrafting.xp_points", cost)
						.withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.RED));
			} else {
				boolean ok = this.minecraft.player.experienceLevel >= cost;
				lines.add(Component.translatable(cost == 1 ? "container.enchant.level.one" : "container.enchant.level.many", cost)
						.withStyle(ok ? ChatFormatting.GRAY : ChatFormatting.RED));
			}
		}
		g.renderComponentTooltip(this.font, lines, mouseX, mouseY);
	}
}
