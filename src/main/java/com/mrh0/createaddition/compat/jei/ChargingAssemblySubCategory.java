package com.mrh0.createaddition.compat.jei;

import com.simibubi.create.compat.jei.category.sequencedAssembly.JeiSequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.client.gui.GuiGraphics;

public class ChargingAssemblySubCategory extends JeiSequencedAssemblySubCategory {

    public ChargingAssemblySubCategory() {
        super(ChargingAssemblyDrawing.WIDTH);
    }

    @Override
    public void draw(SequencedRecipe<?> sequencedRecipe, GuiGraphics gg, double mouseX, double mouseY, int index) {
        ChargingAssemblyDrawing.draw(gg);
    }
}
