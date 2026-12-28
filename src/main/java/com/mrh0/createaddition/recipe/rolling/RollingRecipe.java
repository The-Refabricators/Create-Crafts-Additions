package com.mrh0.createaddition.recipe.rolling;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.CARecipeSerializer;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RollingRecipe extends ProcessingRecipe<SingleRecipeInput> {
    public static final MapCodec<RollingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CARecipeSerializer.INGREDIENTS.forGetter(RollingRecipe::getIngredients),
            CARecipeSerializer.RESULTS.forGetter(RollingRecipe::getRollableResults)
    ).apply(instance, (ingredients, results) -> new ProcessingRecipeBuilder<>(RollingRecipe::new, CARecipes.ROLLING.id())
            .withItemIngredients(CARecipeSerializer.mutable(ingredients))
            .withItemOutputs(CARecipeSerializer.mutable(results))
            .build()));

    public RollingRecipe(ProcessingRecipeParams params) {
        super(CARecipes.ROLLING, params);
    }

    public Ingredient getIngredient() {
        return ingredients.get(0);
    }

    @Override
    public boolean matches(SingleRecipeInput input, @NotNull Level level) {
        return getIngredient().test(input.item());
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 1;
    }

    public ItemStack getResultStack() {
        return getRollableResults().getFirst().getStack();
    }
}
