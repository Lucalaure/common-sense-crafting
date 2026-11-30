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

	/**
	 * Logs this mod's integration recipes and every smelting/blasting recipe that turns gear into
	 * nuggets, so the Vanilla Backport integration can be checked on a dev server.
	 */
	public static void recipeReport(net.minecraft.server.MinecraftServer server) {
		var access = server.registryAccess();
		for (var holder : server.getRecipeManager().getRecipes()) {
			String id = holder.id().toString();
			var recipe = holder.value();
			String result = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(recipe.getResultItem(access).getItem()).toString();
			boolean integration = id.startsWith(CommonSenseCrafting.MOD_ID + ":vanillabackport/");
			boolean nugget = (recipe.getType() == net.minecraft.world.item.crafting.RecipeType.SMELTING
					|| recipe.getType() == net.minecraft.world.item.crafting.RecipeType.BLASTING) && result.endsWith("_nugget");
			if (!integration && !nugget) continue;
			java.util.List<String> inputs = new java.util.ArrayList<>();
			for (var ing : recipe.getIngredients()) {
				for (var stack : ing.getItems()) inputs.add(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
			}
			CommonSenseCrafting.LOGGER.info("[audit:recipes] {} -> {} from {}", id, result, inputs);
		}
	}
}
