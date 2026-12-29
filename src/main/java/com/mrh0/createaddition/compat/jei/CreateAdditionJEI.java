package com.mrh0.createaddition.compat.jei;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.compat.jei.CreateJEI;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.ItemIcon;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IIngredientManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class CreateAdditionJEI implements IModPlugin {

	private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(CreateAddition.MODID, "jei_plugin");

	@Override
	@Nonnull
	public ResourceLocation getPluginUid() {
		return ID;
	}

	public IIngredientManager ingredientManager;
	static final List<CreateRecipeCategory<?>> ALL = new ArrayList<>();

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		ALL.clear();

		addCategory(CARecipes.CHARGING, ChargingRecipe.class, CABlocks.TESLA_COIL.get(), ChargingCategory::new);
		addCategory(CARecipes.ROLLING, RollingRecipe.class, CABlocks.ROLLING_MILL.get(), RollingMillCategory::new);
		addCategory(CARecipes.LIQUID_BURNING, LiquidBurningRecipe.class, AllBlocks.BLAZE_BURNER.get(), LiquidBurningCategory::new);

		ALL.forEach(registration::addRecipeCategories);
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		ingredientManager = registration.getIngredientManager();
		ALL.forEach(c -> c.registerRecipes(registration));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		ALL.forEach(c -> c.registerCatalysts(registration));

		registration.getJeiHelpers().getRecipeType(ResourceLocation.fromNamespaceAndPath("create", "sandpaper_polishing")).ifPresent(type -> {
			registration.addRecipeCatalyst(new ItemStack(CAItems.DIAMOND_GRIT_SANDPAPER.get()), type);
		});
		//registration.addRecipeCatalyst(new ItemStack(CAItems.DIAMOND_GRIT_SANDPAPER.get()), new ResourceLocation(Create.ID, "deploying"));
	}

	private static <T extends ProcessingRecipe<?, ?>> void addCategory(CARecipes.Info<T> info, Class<T> recipeClass, ItemLike machine, CreateRecipeCategory.Factory<T> factory) {
		RecipeType<RecipeHolder<T>> recipeType = RecipeType.createRecipeHolderType(info.id());
		ALL.add(factory.create(new CreateRecipeCategory.Info<>(
				recipeType,
				Component.translatable(info.id().getNamespace() + ".recipe." + info.id().getPath()),
				new EmptyBackground(177, 53),
				new ItemIcon(() -> new ItemStack(machine)),
				() -> recipes(info.type()),
				List.of(() -> new ItemStack(machine)))));
	}

	@SuppressWarnings("unchecked")
	private static <T extends ProcessingRecipe<?, ?>> List<RecipeHolder<T>> recipes(net.minecraft.world.item.crafting.RecipeType<T> type) {
		List<RecipeHolder<T>> recipes = new ArrayList<>();
		CreateJEI.consumeTypedRecipes(recipe -> recipes.add((RecipeHolder<T>) recipe), type);
		return recipes;
	}
}
