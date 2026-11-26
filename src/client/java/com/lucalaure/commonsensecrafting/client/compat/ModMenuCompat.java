package com.lucalaure.commonsensecrafting.client.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;

/** Mod Menu's "Config" button. Opens the Cloth Config screen if Cloth Config is installed. */
public class ModMenuCompat implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		if (!FabricLoader.getInstance().isModLoaded("cloth-config")) return parent -> null; // no screen: edit the JSON
		return ClothConfigScreen::create;
	}
}
