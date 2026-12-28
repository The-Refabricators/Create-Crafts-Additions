package com.mrh0.createaddition.index;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.recipe.CARecipeSerializer;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeFactory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public class CARecipes {
	public record Info<R extends ProcessingRecipe<?>>(ResourceLocation id, RecipeType<R> type, CARecipeSerializer<R> serializer) implements IRecipeTypeInfo {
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

	public static final Info<RollingRecipe> ROLLING = create("rolling", RollingRecipe::new, RollingRecipe.CODEC);
	public static final Info<ChargingRecipe> CHARGING = create("charging", ChargingRecipe::new, ChargingRecipe.CODEC);
	public static final Info<LiquidBurningRecipe> LIQUID_BURNING = create("liquid_burning", LiquidBurningRecipe::new, LiquidBurningRecipe.CODEC);

	private static <R extends ProcessingRecipe<?>> Info<R> create(String name, ProcessingRecipeFactory<R> factory, MapCodec<R> codec) {
		RecipeType<R> type = new RecipeType<>() {
			@Override
			public String toString() {
				return name;
			}
		};
		return new Info<>(ResourceLocation.fromNamespaceAndPath(CreateAddition.MODID, name), type, new CARecipeSerializer<>(factory, codec));
	}

	public static void register() {
		ROLLING.register();
		CHARGING.register();
		LIQUID_BURNING.register();
	}

	/** Adds charging to the steps of a sequenced assembly, which Create limits to its own recipe types. */
	public static Codec<SequencedRecipe<?>> withCharging(Codec<SequencedRecipe<?>> original) {
		// Create may load SequencedRecipe before this mod is initialized.
		return Codec.lazyInitialized(() -> {
			Codec<ChargingRecipe> charging = ResourceLocation.CODEC.partialDispatch("type",
					recipe -> DataResult.success(CHARGING.id()),
					id -> id.equals(CHARGING.id()) ? DataResult.success(ChargingRecipe.CODEC)
							: DataResult.error(() -> id + " is not " + CHARGING.id()));
			return Codec.either(charging, original).xmap(
					either -> either.map(SequencedRecipe::new, step -> step),
					step -> step.getRecipe() instanceof ChargingRecipe recipe ? Either.left(recipe) : Either.right(step));
		});
	}
}
