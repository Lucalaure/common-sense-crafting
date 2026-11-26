package com.lucalaure.commonsensecrafting.mixin;

import com.lucalaure.commonsensecrafting.recipe.RecipeUnlocks;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Generated recipes have no advancement of their own, so unlock them the way
 * vanilla's "has the item" advancements do: when the item enters the inventory.
 */
@Mixin(InventoryChangeTrigger.class)
public abstract class InventoryChangeTriggerMixin {
	@Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V",
			at = @At("HEAD"))
	private void commonsensecrafting$unlockGenerated(ServerPlayer player, Inventory inventory, ItemStack stack, CallbackInfo ci) {
		RecipeUnlocks.onItemObtained(player, stack);
	}
}
