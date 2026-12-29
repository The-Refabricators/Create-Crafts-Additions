package com.mrh0.createaddition.recipe;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Combines Create's recipe validation with one of this mod's parameter codecs. Create's own
 * {@code StandardProcessingRecipe.Serializer} does the same for its recipe types.
 */
public class CARecipeSerializer<P extends ProcessingRecipeParams, R extends ProcessingRecipe<?, P>> implements RecipeSerializer<R> {
	private final MapCodec<R> codec;
	private final StreamCodec<RegistryFriendlyByteBuf, R> streamCodec;

	public CARecipeSerializer(ProcessingRecipe.Factory<P, R> factory, MapCodec<P> paramsCodec,
			StreamCodec<RegistryFriendlyByteBuf, P> paramsStreamCodec) {
		this.codec = ProcessingRecipe.codec(factory, paramsCodec);
		this.streamCodec = ProcessingRecipe.streamCodec(factory, paramsStreamCodec);
	}

	@Override
	public MapCodec<R> codec() {
		return codec;
	}

	@Override
	public StreamCodec<RegistryFriendlyByteBuf, R> streamCodec() {
		return streamCodec;
	}
}
