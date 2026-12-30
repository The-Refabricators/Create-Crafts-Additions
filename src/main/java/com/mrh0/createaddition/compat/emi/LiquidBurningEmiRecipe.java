package com.mrh0.createaddition.compat.emi;

import java.util.ArrayList;
import java.util.List;

import com.mrh0.createaddition.index.CAItems;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.util.Util;
import com.simibubi.create.compat.emi.CreateEmiAnimations;
import com.simibubi.create.compat.emi.recipes.CreateEmiRecipe;
import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;

import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

public class LiquidBurningEmiRecipe extends CreateEmiRecipe<LiquidBurningRecipe> {
	private final EmiIngredient buckets;

	public LiquidBurningEmiRecipe(RecipeHolder<LiquidBurningRecipe> holder) {
		super(CreateAdditionEmiPlugin.LIQUID_BURNING, holder.value(), 177, 53, r -> {});
		id = holder.id();

		List<EmiIngredient> inputs = new ArrayList<>();
		inputs.add(EmiStack.of(CAItems.STRAW.get()));

		List<ItemStack> bucketStacks = recipe.getFluidInput().getMatchingFluidStacks().stream()
				.map(stack -> new ItemStack(stack.getFluid().getBucket()))
				.filter(stack -> !stack.isEmpty())
				.toList();
		buckets = bucketStacks.isEmpty()
				? EmiStack.EMPTY
				: EmiIngredient.of(bucketStacks.stream().map(EmiStack::of).toList());
		if (!buckets.isEmpty()) {
			inputs.add(buckets);
		}

		EmiIngredient fluids = EmiIngredient.of(recipe.getFluidInput().getMatchingFluidStacks().stream()
				.map(CreateEmiRecipe::fluidStack)
				.map(stack -> (EmiIngredient) stack)
				.toList());
		if (!fluids.isEmpty()) {
			inputs.add(fluids);
		}

		input = inputs;
		output = List.of();
	}

	@Override
	public void addWidgets(WidgetHolder widgets) {
		HeatCondition requiredHeat = recipe.isSuperheated() ? HeatCondition.SUPERHEATED : HeatCondition.HEATED;

		addTexture(widgets, AllGuiTextures.JEI_LIGHT, 81, 38);
		addTexture(widgets, AllGuiTextures.JEI_HEAT_BAR, 4, 30);
		addTexture(widgets, AllGuiTextures.JEI_DOWN_ARROW, 91, 8);

		for (int i = 0; i < input.size(); i++) {
			addSlot(widgets, input.get(i), 32 + i * 20, 3);
		}

		widgets.addText(Component.literal(Util.formatTime(recipe.getBurnTime())), 136, 36, 0xFFFFFF, true);
		widgets.addText(CreateLang.translateDirect(requiredHeat.getTranslationKey()).getVisualOrderText(),
				9, 36, requiredHeat.getColor(), true);

		CreateEmiAnimations.addBlazeBurner(widgets, 91, 5, requiredHeat.visualizeAsBlazeBurner());
	}
}
