package com.mrh0.createaddition.recipe.liquid_burning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.CARecipeSerializer;
import com.mrh0.createaddition.recipe.FluidRecipeWrapper;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import dev.xhyrom.graft.fluid.FluidBridge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class LiquidBurningRecipe extends ProcessingRecipe<FluidRecipeWrapper> {
    /** The original JSON: a fluid or a fluid tag with an amount in millibuckets. */
    private record MillibucketFluid(String type, Optional<TagKey<Fluid>> tag, Optional<Fluid> fluid, int amount) {
        private static final Codec<FluidIngredient> CODEC = RecordCodecBuilder.<MillibucketFluid>create(instance -> instance.group(
                Codec.STRING.optionalFieldOf("type", "").forGetter(MillibucketFluid::type),
                TagKey.codec(Registries.FLUID).optionalFieldOf("tag").forGetter(MillibucketFluid::tag),
                BuiltInRegistries.FLUID.byNameCodec().optionalFieldOf("fluid").forGetter(MillibucketFluid::fluid),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("amount", 1000).forGetter(MillibucketFluid::amount)
        ).apply(instance, MillibucketFluid::new)).flatXmap(MillibucketFluid::toIngredient,
                ingredient -> DataResult.error(() -> "Fluid ingredients are only written in Create's format"));

        private DataResult<FluidIngredient> toIngredient() {
            // Create's own types count in droplets, so they must not be read as millibuckets when they are malformed.
            if (!type.isEmpty() && !type.equals("neoforge:tag") && !type.equals("neoforge:single"))
                return DataResult.error(() -> "Unknown fluid ingredient type " + type);
            if (tag.isPresent() == fluid.isPresent())
                return DataResult.error(() -> "Expected either a fluid or a tag");
            long droplets = amount * FluidBridge.DROPLETS_PER_MB;
            return DataResult.success(tag.map(t -> FluidIngredient.fromTag(t, droplets))
                    .orElseGet(() -> FluidIngredient.fromFluid(fluid.get(), droplets)));
        }
    }

    public static final MapCodec<LiquidBurningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.nonEmptyList(Codec.withAlternative(FluidIngredient.CODEC, MillibucketFluid.CODEC).listOf())
                    .fieldOf("ingredients").forGetter(LiquidBurningRecipe::getFluidIngredientList),
            Codec.INT.fieldOf("burn_time").forGetter(LiquidBurningRecipe::getBurnTime),
            Codec.BOOL.optionalFieldOf("superheated", false).forGetter(LiquidBurningRecipe::isSuperheated)
    ).apply(instance, (ingredients, burnTime, superheated) -> {
        LiquidBurningRecipe recipe = new ProcessingRecipeBuilder<>(LiquidBurningRecipe::new, CARecipes.LIQUID_BURNING.id())
                .withFluidIngredients(CARecipeSerializer.mutable(ingredients))
                .build();
        recipe.burnTime = burnTime;
        recipe.superheated = superheated;
        return recipe;
    }));

    // Not known to the constructor, they are set by the codec and readAdditional.
    protected int burnTime;
    protected boolean superheated;

    public LiquidBurningRecipe(ProcessingRecipeParams params) {
        super(CARecipes.LIQUID_BURNING, params);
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

    private List<FluidIngredient> getFluidIngredientList() {
        return fluidIngredients;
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

    @Override
    public void writeAdditional(FriendlyByteBuf buffer) {
        super.writeAdditional(buffer);
        buffer.writeInt(burnTime);
        buffer.writeBoolean(superheated);
    }

    @Override
    public void readAdditional(FriendlyByteBuf buffer) {
        super.readAdditional(buffer);
        burnTime = buffer.readInt();
        superheated = buffer.readBoolean();
    }
}
