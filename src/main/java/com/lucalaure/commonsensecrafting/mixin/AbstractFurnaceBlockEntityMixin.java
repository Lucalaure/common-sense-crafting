package com.lucalaure.commonsensecrafting.mixin;

import com.lucalaure.commonsensecrafting.recipe.MetalSalvage;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hands out the durability-scaled nugget count for metal salvage recipes (see {@link MetalSalvage}).
 * 1.21.1 cooking results are always one item, and vanilla only checks for room for one and adds one
 * to a non-empty output slot, so both checks are replaced for those recipes. Every other recipe runs
 * vanilla's code untouched. Applies to furnaces and blast furnaces (and smokers, which have no such recipes).
 */
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
	private static final int INPUT = 0, OUTPUT = 2;

	@Shadow
	private static boolean canBurn(RegistryAccess registryAccess, @Nullable RecipeHolder<?> recipe,
			NonNullList<ItemStack> inventory, int maxStackSize) {
		throw new AssertionError();
	}

	@Inject(method = "canBurn", at = @At("HEAD"), cancellable = true)
	private static void commonsensecrafting$salvageRoom(RegistryAccess registryAccess, @Nullable RecipeHolder<?> recipe,
			NonNullList<ItemStack> inventory, int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
		int count = salvageCount(recipe, inventory);
		if (count <= 0) return;
		ItemStack result = recipe.value().getResultItem(registryAccess);
		ItemStack output = inventory.get(OUTPUT);
		if (result.isEmpty()) cir.setReturnValue(false);
		else if (output.isEmpty()) cir.setReturnValue(true);
		else if (!ItemStack.isSameItemSameComponents(output, result)) cir.setReturnValue(false);
		else cir.setReturnValue(output.getCount() + count <= Math.min(maxStackSize, output.getMaxStackSize()));
	}

	@Inject(method = "burn", at = @At("HEAD"), cancellable = true)
	private static void commonsensecrafting$salvageBurn(RegistryAccess registryAccess, @Nullable RecipeHolder<?> recipe,
			NonNullList<ItemStack> inventory, int maxStackSize, CallbackInfoReturnable<Boolean> cir) {
		int count = salvageCount(recipe, inventory);
		if (count <= 0) return;
		if (!canBurn(registryAccess, recipe, inventory, maxStackSize)) {
			cir.setReturnValue(false);
			return;
		}
		ItemStack result = recipe.value().getResultItem(registryAccess);
		ItemStack output = inventory.get(OUTPUT);
		if (output.isEmpty()) inventory.set(OUTPUT, result.copyWithCount(count));
		else output.grow(count);
		inventory.get(INPUT).shrink(1);
		cir.setReturnValue(true);
	}

	/** Nuggets this input gives if {@code recipe} is a salvage recipe, otherwise 0. */
	private static int salvageCount(@Nullable RecipeHolder<?> recipe, NonNullList<ItemStack> inventory) {
		if (recipe == null) return 0;
		int full = MetalSalvage.fullCountFor(recipe.id());
		if (full <= 0) return 0;
		ItemStack input = inventory.get(INPUT);
		return input.isEmpty() ? 0 : MetalSalvage.scaled(full, input);
	}
}
