package com.lucalaure.commonsensecrafting.config;

import com.lucalaure.commonsensecrafting.CommonSenseCrafting;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.core.HolderLookup;
import org.jetbrains.annotations.Nullable;

/**
 * {@code {"condition": "commonsensecrafting:config", "key": "<recipe key>"}}
 * Passes when that recipe key is enabled in the config.
 */
public record ConfigCondition(String key) implements ResourceCondition {
	public static final MapCodec<ConfigCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.STRING.fieldOf("key").forGetter(ConfigCondition::key)
	).apply(i, ConfigCondition::new));

	public static final ResourceConditionType<ConfigCondition> TYPE =
			ResourceConditionType.create(CommonSenseCrafting.id("config"), CODEC);

	public static void register() {
		ResourceConditions.register(TYPE);
	}

	@Override
	public ResourceConditionType<?> getType() {
		return TYPE;
	}

	@Override
	public boolean test(@Nullable HolderLookup.Provider registryLookup) {
		return ConfigManager.isRecipeEnabled(key);
	}
}
