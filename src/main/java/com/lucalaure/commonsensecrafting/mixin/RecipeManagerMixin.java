package com.lucalaure.commonsensecrafting.mixin;

import com.lucalaure.commonsensecrafting.recipe.DynamicRecipes;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Runs before vanilla parses the recipe JSON. By this point Fabric resource
 * conditions have already removed disabled recipes, so the scan only sees
 * recipes that will actually load. Vanilla then parses the map, which now also
 * holds the generated recipes, so they go through the normal codec checks.
 *
 * <p>Injected at HEAD with a late priority (and the map edited in place) so that
 * mods which add recipes from code at HEAD, such as Vanilla Backport's Platform
 * library, have already done so and their recipes are part of the scan.
 */
@Mixin(value = RecipeManager.class, priority = 2000)
public abstract class RecipeManagerMixin {
	@Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
			at = @At("HEAD"))
	private void commonsensecrafting$addGenerated(Map<ResourceLocation, JsonElement> recipes, ResourceManager resourceManager,
			ProfilerFiller profiler, CallbackInfo ci) {
		Map<ResourceLocation, JsonElement> result = DynamicRecipes.generate(recipes, resourceManager);
		if (result == recipes) return;
		Map<ResourceLocation, JsonElement> copy = new java.util.LinkedHashMap<>(result);
		recipes.clear();
		recipes.putAll(copy);
	}
}
