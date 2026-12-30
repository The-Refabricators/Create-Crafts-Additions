package com.mrh0.createaddition.compat.emi;

import java.util.LinkedHashMap;
import java.util.Map;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.emi.CreateEmiPlugin;

import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiRenderable;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

public class CreateAdditionEmiPlugin implements EmiPlugin {
	public static final Map<ResourceLocation, EmiRecipeCategory> ALL = new LinkedHashMap<>();

	public static final EmiRecipeCategory
			ROLLING = register("rolling", EmiStack.of(CABlocks.ROLLING_MILL.get())),
			CHARGING = register("charging", EmiStack.of(CABlocks.TESLA_COIL.get())),
			LIQUID_BURNING = register("liquid_burning", EmiStack.of(AllBlocks.BLAZE_BURNER.get()));

	@Override
	public void register(EmiRegistry registry) {
		ALL.values().forEach(registry::addCategory);

		registry.addWorkstation(ROLLING, EmiStack.of(CABlocks.ROLLING_MILL.get()));
		registry.addWorkstation(CHARGING, EmiStack.of(CABlocks.TESLA_COIL.get()));
		registry.addWorkstation(LIQUID_BURNING, EmiStack.of(AllBlocks.BLAZE_BURNER.get()));
		registry.addWorkstation(CreateEmiPlugin.SANDPAPER_POLISHING, EmiStack.of(CAItems.DIAMOND_GRIT_SANDPAPER.get()));

		RecipeManager manager = registry.getRecipeManager();
		for (RecipeHolder<RollingRecipe> holder : manager.getAllRecipesFor(CARecipes.ROLLING.type())) {
			registry.addRecipe(new RollingEmiRecipe(holder));
		}
		for (RecipeHolder<ChargingRecipe> holder : manager.getAllRecipesFor(CARecipes.CHARGING.type())) {
			registry.addRecipe(new ChargingEmiRecipe(holder));
		}
		for (RecipeHolder<LiquidBurningRecipe> holder : manager.getAllRecipesFor(CARecipes.LIQUID_BURNING.type())) {
			registry.addRecipe(new LiquidBurningEmiRecipe(holder));
		}
	}

	private static EmiRecipeCategory register(String name, EmiRenderable icon) {
		ResourceLocation id = CreateAddition.asResource(name);
		EmiRecipeCategory category = new EmiRecipeCategory(id, icon);
		ALL.put(id, category);
		return category;
	}
}
