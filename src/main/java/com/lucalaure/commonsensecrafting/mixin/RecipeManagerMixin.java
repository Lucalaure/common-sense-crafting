package com.lucalaure.commonsensecrafting.mixin;

import com.lucalaure.commonsensecrafting.recipe.DynamicRecipes;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Map;

/**
 * Runs before vanilla parses the recipe JSON. By this point Fabric resource
 * conditions have already removed disabled recipes, so the scan only sees
 * recipes that will actually load. Vanilla then parses a new map that also
 * holds the generated recipes, so they go through the normal codec checks.
 */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
	@WrapMethod(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V")
	private void commonsensecrafting$addGenerated(Map<ResourceLocation, JsonElement> recipes, ResourceManager resourceManager,
			ProfilerFiller profiler, Operation<Void> original) {
		original.call(DynamicRecipes.generate(recipes, resourceManager), resourceManager, profiler);
	}
}
