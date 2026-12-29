package com.mrh0.createaddition.recipe.rolling;

import com.mrh0.createaddition.index.CARecipes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class RollingRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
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
    public java.util.List<String> validate() {
        java.util.List<String> errors = new java.util.ArrayList<>(super.validate());
        if (ingredients.isEmpty()) errors.add("Recipe has no ingredients");
        if (results.isEmpty()) errors.add("Recipe has no results");
        return errors;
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
