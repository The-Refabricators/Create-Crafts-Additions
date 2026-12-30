package com.mrh0.createaddition.compat.emi;

import com.simibubi.create.compat.emi.EmiSequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import dev.emi.emi.api.widget.WidgetHolder;

public class ChargingAssemblyEmiSubCategory extends EmiSequencedAssemblySubCategory {
	public ChargingAssemblyEmiSubCategory() {
		super(25);
	}

	@Override
	public void addWidgets(WidgetHolder widgets, int x, int y, SequencedRecipe<?> recipe, int index) {
		widgets.addDrawable(x, y, getWidth(), 96, (graphics, mouseX, mouseY, delta) -> {
			var matrices = graphics.pose();
			matrices.pushPose();
			matrices.translate(3, 54, 0);
			matrices.scale(0.6f, 0.6f, 0.6f);
			CreateAdditionEmiAnimations.addChargingCoil(graphics);
			matrices.popPose();
		}).tooltip(getTooltip(recipe, index));
	}
}
