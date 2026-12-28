package com.mrh0.createaddition.recipe.charging;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.compat.jei.ChargingAssemblySubCategory;
import com.mrh0.createaddition.compat.jei.ReiChargingAssemblySubCategory;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.CARecipeSerializer;
import com.mrh0.createaddition.util.Util;
import com.simibubi.create.compat.recipeViewerCommon.SequencedAssemblySubCategoryType;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Set;

public class ChargingRecipe extends ProcessingRecipe<SingleRecipeInput> implements IAssemblyRecipe {
    public static final MapCodec<ChargingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CARecipeSerializer.INGREDIENTS.forGetter(ChargingRecipe::getIngredients),
            CARecipeSerializer.RESULTS.forGetter(ChargingRecipe::getRollableResults),
            Codec.INT.fieldOf("energy").forGetter(ChargingRecipe::getEnergy),
            Codec.INT.fieldOf("max_charge_rate").forGetter(ChargingRecipe::getMaxChargeRate)
    ).apply(instance, (ingredients, results, energy, maxChargeRate) -> {
        ChargingRecipe recipe = new ProcessingRecipeBuilder<>(ChargingRecipe::new, CARecipes.CHARGING.id())
                .withItemIngredients(CARecipeSerializer.mutable(ingredients))
                .withItemOutputs(CARecipeSerializer.mutable(results))
                .build();
        recipe.energy = energy;
        recipe.maxChargeRate = maxChargeRate;
        return recipe;
    }));

    // Not known to the constructor, they are set by the codec and readAdditional.
    public int energy;
    public int maxChargeRate;

    public ChargingRecipe(ProcessingRecipeParams params) {
        super(CARecipes.CHARGING, params);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredients.get(0).test(input.item());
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
    public void writeAdditional(FriendlyByteBuf buffer) {
        super.writeAdditional(buffer);
        buffer.writeInt(energy);
        buffer.writeInt(maxChargeRate);
    }

    @Override
    public void readAdditional(FriendlyByteBuf buffer) {
        super.readAdditional(buffer);
        energy = buffer.readInt();
        maxChargeRate = buffer.readInt();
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
