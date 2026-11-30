package com.lucalaure.commonsensecrafting;

import com.lucalaure.commonsensecrafting.config.ConfigCondition;
import com.lucalaure.commonsensecrafting.config.ConfigManager;
import com.lucalaure.commonsensecrafting.config.RecipeKeys;
import com.lucalaure.commonsensecrafting.enchanting.TableShortcut;
import com.lucalaure.commonsensecrafting.recipe.RecipeUnlocks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CommonSenseCrafting implements ModInitializer {
	public static final String MOD_ID = "commonsensecrafting";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModItems.register();
		RecipeKeys.registerDefaults();
		ConfigManager.load();
		ConfigCondition.register();
		TableShortcut.register();

		// Re-read the config before /reload so toggles apply without a restart.
		ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, resourceManager) -> ConfigManager.load());

		if (DevAudit.requested()) {
			ServerLifecycleEvents.SERVER_STARTED.register(server -> {
				if (server.isDedicatedServer()) { DevAudit.run("server"); DevAudit.recipeReport(server); }
			});
		}

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> RecipeUnlocks.onJoin(handler.getPlayer()));
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resourceManager, success) -> {
			if (success) server.getPlayerList().getPlayers().forEach(RecipeUnlocks::onJoin);
		});
	}
}
