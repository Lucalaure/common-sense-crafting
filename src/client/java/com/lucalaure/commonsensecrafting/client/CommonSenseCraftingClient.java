package com.lucalaure.commonsensecrafting.client;

import com.lucalaure.commonsensecrafting.DevAudit;
import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.recipe.MetalSalvage;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractFurnaceScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class CommonSenseCraftingClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Recipe viewers show salvage recipes as "1 nugget" (1.21.1 cooking results are one item),
		// so show the real, durability-scaled amount while a furnace or blast furnace is open.
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (!(Minecraft.getInstance().screen instanceof AbstractFurnaceScreen<?>)) return;
			MetalSalvage.Entry entry = MetalSalvage.cachedEntries(ConfigManager.get().dynamic)
					.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
			if (entry == null) return;
			int count = MetalSalvage.scaled(entry.fullCount(), stack);
			Component nugget = BuiltInRegistries.ITEM.get(ResourceLocation.parse(entry.nugget())).getDescription();
			lines.add(Component.translatable("tooltip.commonsensecrafting.metal_salvage", count, nugget).withStyle(ChatFormatting.GRAY));
		});

		if (DevAudit.requested()) {
			ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
				DevAudit.run("client");
				if (DevAudit.exitAfter()) client.stop();
			});
		}
	}
}
