package com.mrh0.createaddition.recipe.liquid_burning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.foundation.fluid.FluidIngredient;
import dev.xhyrom.graft.fluid.FluidBridge;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.material.Fluid;

import java.util.List;
import java.util.Optional;

public class LiquidBurningRecipeParams extends ProcessingRecipeParams {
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

    public static MapCodec<LiquidBurningRecipeParams> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.nonEmptyList(Codec.withAlternative(FluidIngredient.CODEC, MillibucketFluid.CODEC).listOf())
                    .fieldOf("ingredients").forGetter(params -> params.fluidIngredients),
            Codec.INT.fieldOf("burn_time").forGetter(LiquidBurningRecipeParams::getBurnTime),
            Codec.BOOL.optionalFieldOf("superheated", false).forGetter(LiquidBurningRecipeParams::isSuperheated)
    ).apply(instance, (List<FluidIngredient> ingredients, Integer burnTime, Boolean superheated) -> {
        LiquidBurningRecipeParams params = new LiquidBurningRecipeParams();
        params.fluidIngredients = NonNullList.create();
        params.fluidIngredients.addAll(ingredients);
        params.burnTime = burnTime;
        params.superheated = superheated;
        return params;
    }));
    public static StreamCodec<RegistryFriendlyByteBuf, LiquidBurningRecipeParams> STREAM_CODEC = streamCodec(LiquidBurningRecipeParams::new);

    int burnTime;
    boolean superheated;

    public int getBurnTime() {
        return burnTime;
    }

    public boolean isSuperheated() {
        return superheated;
    }

    @Override
    protected void encode(RegistryFriendlyByteBuf buffer) {
        super.encode(buffer);
        ByteBufCodecs.INT.encode(buffer, burnTime);
        ByteBufCodecs.BOOL.encode(buffer, superheated);
    }

    @Override
    protected void decode(RegistryFriendlyByteBuf buffer) {
        super.decode(buffer);
        burnTime = ByteBufCodecs.INT.decode(buffer);
        superheated = ByteBufCodecs.BOOL.decode(buffer);
    }
}
