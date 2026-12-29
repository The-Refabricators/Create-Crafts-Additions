package com.mrh0.createaddition.recipe.liquid_burning;

import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.FluidRecipeWrapper;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class LiquidBurningRecipe extends ProcessingRecipe<FluidRecipeWrapper, LiquidBurningRecipeParams> {
    protected int burnTime;
    protected boolean superheated;

    public LiquidBurningRecipe(LiquidBurningRecipeParams params) {
        super(CARecipes.LIQUID_BURNING, params);
        burnTime = params.getBurnTime();
        superheated = params.isSuperheated();
    }

    /** Ticks that one bucket burns. */
    public int getBurnTime() {
        return burnTime;
    }

    public boolean isSuperheated() {
        return superheated;
    }

    @Override
    public boolean matches(@NotNull FluidRecipeWrapper wrapper, @NotNull Level level) {
        FluidIngredient input = getFluidInput();
        return input.test(wrapper.fluid()) && wrapper.fluid().getAmount() >= input.getRequiredAmount();
    }

    public FluidIngredient getFluidInput() {
        return fluidIngredients.get(0);
    }

    @Override
    protected int getMaxInputCount() {
        return 0;
    }

    @Override
    protected int getMaxOutputCount() {
        return 0;
    }

    @Override
    protected int getMaxFluidInputCount() {
        return 1;
    }
}
