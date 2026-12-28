package com.mrh0.createaddition.recipe;

import com.simibubi.create.infrastructure.fabric.transfer.fluid.FluidStack;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import org.jetbrains.annotations.NotNull;

/** Looks up recipes by fluid. The amount is in droplets, like everywhere in Create's recipes. */
public record FluidRecipeWrapper(FluidStack fluid) implements RecipeInput {
	@Override
	public @NotNull ItemStack getItem(int slot) {
		return ItemStack.EMPTY;
	}

	@Override
	public int size() {
		return 0;
	}

	// The default looks at the item slots, and the recipe manager skips empty inputs.
	@Override
	public boolean isEmpty() {
		return fluid.isEmpty();
	}
}
