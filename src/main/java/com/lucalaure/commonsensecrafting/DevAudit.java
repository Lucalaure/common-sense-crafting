package com.lucalaure.commonsensecrafting;

import net.fabricmc.loader.api.FabricLoader;

import java.util.List;

/**
 * Dev-only: with {@code -Dcommonsensecrafting.audit=true}, load this mod's mixin target
 * classes at start-up (mixins normally apply when the target first loads) so a broken
 * injection shows up in the log immediately. With {@code ...audit=exit}, quit afterwards.
 * Only this mod's targets are loaded: a global Mixin audit also loads other mods' optional
 * mixin targets (e.g. EMI's JEI hooks) and fails when those mods aren't installed.
 * Never runs in a normal game.
 */
public final class DevAudit {
	private DevAudit() {}

	private static final List<String> COMMON_TARGETS = List.of(
			"net.minecraft.world.item.crafting.RecipeManager",
			"net.minecraft.advancements.critereon.InventoryChangeTrigger",
			"net.minecraft.world.inventory.EnchantmentMenu",
			"net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity");
	private static final List<String> CLIENT_TARGETS = List.of(
			"net.minecraft.client.gui.screens.inventory.EnchantmentScreen");

	public static boolean requested() {
		return FabricLoader.getInstance().isDevelopmentEnvironment() && System.getProperty("commonsensecrafting.audit") != null;
	}

	public static boolean exitAfter() {
		return "exit".equals(System.getProperty("commonsensecrafting.audit"));
	}

	/** Returns true if every target loaded with its mixins applied. */
	public static boolean run(String side) {
		List<String> targets = new java.util.ArrayList<>(COMMON_TARGETS);
		if (side.equals("client")) targets.addAll(CLIENT_TARGETS);
		try {
			for (String target : targets) Class.forName(target, true, DevAudit.class.getClassLoader());
			CommonSenseCrafting.LOGGER.info("[audit:{}] all mixins applied ({} targets)", side, targets.size());
			return true;
		} catch (Throwable t) {
			CommonSenseCrafting.LOGGER.error("[audit:{}] mixin audit failed", side, t);
			return false;
		}
	}
}
