package com.mrh0.createaddition.recipe.charging;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.compat.jei.ChargingAssemblySubCategory;
import com.mrh0.createaddition.compat.jei.ReiChargingAssemblySubCategory;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.util.Util;
import com.simibubi.create.compat.recipeViewerCommon.SequencedAssemblySubCategoryType;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;

public class ChargingRecipe extends ProcessingRecipe<SingleRecipeInput, ChargingRecipeParams> implements IAssemblyRecipe {
    public int energy;
    public int maxChargeRate;

    public ChargingRecipe(ChargingRecipeParams params) {
        super(CARecipes.CHARGING, params);
        energy = params.getEnergy();
        maxChargeRate = params.getMaxChargeRate();
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredients.get(0).test(input.item());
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

    public int getEnergy() {
        return energy;
    }

    public int getMaxChargeRate() {
        return maxChargeRate;
    }

    public ItemStack getResultStack() {
        return getRollableResults().getFirst().getStack();
    }

    @Override
    @Environment(EnvType.CLIENT)
    public Component getDescriptionForAssembly() {
        return Component.translatable(CreateAddition.MODID + ".recipe.charging.sequence", Util.format(energy));
    }

    @Override
    public void addRequiredMachines(Set<ItemLike> list) {
        list.add(CABlocks.TESLA_COIL.get());
    }

    @Override
    public void addAssemblyIngredients(List<Ingredient> list) {}

    @Override
    public SequencedAssemblySubCategoryType getJEISubCategory() {
        return new SequencedAssemblySubCategoryType(
                () -> ChargingAssemblySubCategory::new,
                () -> ReiChargingAssemblySubCategory::new,
                // There is no EMI API to compile against here. The press keeps EMI from crashing, the step text is right.
                SequencedAssemblySubCategoryType.PRESSING.emi()
        );
    }
}
