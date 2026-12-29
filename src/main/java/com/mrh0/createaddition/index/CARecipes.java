package com.mrh0.createaddition.index;

import com.mojang.serialization.MapCodec;
import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.recipe.CARecipeSerializer;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.mrh0.createaddition.recipe.charging.ChargingRecipeParams;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipeParams;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class CARecipes {
	public record Info<R extends ProcessingRecipe<?, ?>>(ResourceLocation id, RecipeType<R> type, RecipeSerializer<R> serializer) implements IRecipeTypeInfo {
		@Override
		public ResourceLocation getId() {
			return id;
		}

		@SuppressWarnings("unchecked")
		@Override
		public <T extends RecipeSerializer<?>> T getSerializer() {
			return (T) serializer;
		}

		@SuppressWarnings("unchecked")
		@Override
		public <I extends RecipeInput, T extends Recipe<I>> RecipeType<T> getType() {
			return (RecipeType<T>) type;
		}

		private void register() {
			Registry.register(BuiltInRegistries.RECIPE_TYPE, id, type);
			Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, serializer);
		}
	}

	public static final Info<RollingRecipe> ROLLING = create("rolling", RollingRecipe::new,
			ProcessingRecipeParams.CODEC, ProcessingRecipeParams.STREAM_CODEC);
	public static final Info<ChargingRecipe> CHARGING = create("charging", ChargingRecipe::new,
			ChargingRecipeParams.CODEC, ChargingRecipeParams.STREAM_CODEC);
	public static final Info<LiquidBurningRecipe> LIQUID_BURNING = create("liquid_burning", LiquidBurningRecipe::new,
			LiquidBurningRecipeParams.CODEC, LiquidBurningRecipeParams.STREAM_CODEC);

	private static <P extends ProcessingRecipeParams, R extends ProcessingRecipe<?, P>> Info<R> create(String name,
			ProcessingRecipe.Factory<P, R> factory, MapCodec<P> codec, StreamCodec<RegistryFriendlyByteBuf, P> streamCodec) {
		RecipeType<R> type = new RecipeType<>() {
			@Override
			public String toString() {
				return name;
			}
		};
		return new Info<>(CreateAddition.asResource(name), type, new CARecipeSerializer<>(factory, codec, streamCodec));
	}

	public static void register() {
		ROLLING.register();
		CHARGING.register();
		LIQUID_BURNING.register();
	}
}
