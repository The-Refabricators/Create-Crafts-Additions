package com.mrh0.createaddition.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeFactory;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeSerializer;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * Create's serializer only reads JSON of its own recipe types, so the JSON codec is replaced here. Being a subclass
 * keeps the network format, which Create needs to send recipes that are steps of a sequenced assembly.
 */
public class CARecipeSerializer<T extends ProcessingRecipe<?>> extends ProcessingRecipeSerializer<T> {
	/** {@code {"id", "count", "components", "chance"}}, as Create 6.0.10 writes outputs. */
	private static final Codec<ProcessingOutput> FLAT_OUTPUT = RecordCodecBuilder.create(instance -> instance.group(
			ItemStack.ITEM_NON_AIR_CODEC.fieldOf("id").forGetter(output -> output.getStack().getItemHolder()),
			ExtraCodecs.intRange(1, Item.ABSOLUTE_MAX_STACK_SIZE).optionalFieldOf("count", 1).forGetter(output -> output.getStack().getCount()),
			DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(output -> output.getStack().getComponentsPatch()),
			Codec.FLOAT.optionalFieldOf("chance", 1f).forGetter(ProcessingOutput::getChance)
	).apply(instance, (item, count, components, chance) -> new ProcessingOutput(new ItemStack(item, count, components), chance)));

	public static final MapCodec<List<Ingredient>> INGREDIENTS =
			ExtraCodecs.nonEmptyList(Ingredient.CODEC_NONEMPTY.listOf()).fieldOf("ingredients");
	public static final MapCodec<List<ProcessingOutput>> RESULTS =
			ExtraCodecs.nonEmptyList(Codec.withAlternative(FLAT_OUTPUT, ProcessingOutput.CODEC).listOf()).fieldOf("results");

	private final MapCodec<T> jsonCodec;

	public CARecipeSerializer(ProcessingRecipeFactory<T> factory, MapCodec<T> jsonCodec) {
		super(factory, null);
		this.jsonCodec = jsonCodec;
	}

	@Override
	public MapCodec<T> codec() {
		return jsonCodec;
	}

	/** Create sets the first ingredient of assembly steps, so the list has to be mutable. */
	public static <E> NonNullList<E> mutable(List<E> elements) {
		NonNullList<E> list = NonNullList.create();
		list.addAll(elements);
		return list;
	}
}
