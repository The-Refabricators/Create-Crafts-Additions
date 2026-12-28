package com.mrh0.createaddition.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.Codec;
import com.mrh0.createaddition.index.CARecipes;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SequencedRecipe.class, remap = false)
public class SequencedRecipeMixin {
	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/Codec;xmap(Ljava/util/function/Function;Ljava/util/function/Function;)Lcom/mojang/serialization/Codec;"))
	private static Codec<SequencedRecipe<?>> createaddition$allowChargingSteps(Codec<SequencedRecipe<?>> original) {
		return CARecipes.withCharging(original);
	}
}
