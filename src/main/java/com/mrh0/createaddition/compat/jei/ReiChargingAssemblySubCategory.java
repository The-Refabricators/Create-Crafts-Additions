package com.mrh0.createaddition.compat.jei;

import com.simibubi.create.compat.rei.category.sequencedAssembly.ReiSequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.client.gui.GuiGraphics;

public class ReiChargingAssemblySubCategory extends ReiSequencedAssemblySubCategory {

    public ReiChargingAssemblySubCategory() {
        super(ChargingAssemblyDrawing.WIDTH);
    }

    @Override
    public void draw(SequencedRecipe<?> sequencedRecipe, GuiGraphics gg, double mouseX, double mouseY, int index) {
        ChargingAssemblyDrawing.draw(gg);
    }
}
