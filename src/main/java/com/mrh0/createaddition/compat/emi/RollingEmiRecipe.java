package com.mrh0.createaddition.compat.emi;

import java.util.List;

import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.compat.emi.recipes.CreateEmiRecipe;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.world.item.crafting.RecipeHolder;

public class RollingEmiRecipe extends CreateEmiRecipe<RollingRecipe> {
	public RollingEmiRecipe(RecipeHolder<RollingRecipe> holder) {
		super(CreateAdditionEmiPlugin.ROLLING, holder.value(), 177, 61, r -> {});
		id = holder.id();
		input = List.of(firstIngredientOrEmpty(recipe.getIngredients()));
		output = List.of(EmiStack.of(recipe.getResultStack()));
	}

	@Override
	public void addWidgets(WidgetHolder widgets) {
		addTexture(widgets, AllGuiTextures.JEI_DOWN_ARROW, 43, 4);
		addTexture(widgets, AllGuiTextures.JEI_ARROW, 85, 32);

		addSlot(widgets, input.get(0), 15, 9);
		addSlot(widgets, output.get(0), 140, 28).recipeContext(this);

		CreateAdditionEmiAnimations.addRollingMill(widgets, 48, 27);
	}
}
