package com.mrh0.createaddition.compat.jei;

import com.mojang.math.Axis;
import com.mrh0.createaddition.blocks.tesla_coil.TeslaCoilBlock;
import com.mrh0.createaddition.index.CABlocks;
import net.createmod.catnip.gui.element.GuiGameElement;
import com.simibubi.create.foundation.gui.CustomLightingSettings;
import net.createmod.catnip.gui.ILightingSettings;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

/** Shared by the recipe viewers, so it must not use classes of any of them. */
final class ChargingAssemblyDrawing {
    // Same as in Create's AnimatedKinetics, which exists once per recipe viewer.
    private static final ILightingSettings LIGHTING = CustomLightingSettings.builder()
            .firstLightRotation(12.5f, -45.0f)
            .secondLightRotation(-20.0f, -50.0f)
            .build();

    static final int WIDTH = 25;

    private ChargingAssemblyDrawing() {}

    static void draw(GuiGraphics gg) {
        var ms = gg.pose();
        ms.pushPose();
        ms.translate(-5, 50, 0);
        ms.scale(.6f, .6f, .6f);
        ms.translate(WIDTH / 2, 0, 200);
        ms.mulPose(Axis.XP.rotationDegrees(-15.5f));
        ms.mulPose(Axis.YP.rotationDegrees(22.5f));
        GuiGameElement.of(CABlocks.TESLA_COIL.getDefaultState()
                        .setValue(TeslaCoilBlock.FACING, Direction.UP)
                        .setValue(TeslaCoilBlock.POWERED, true))
                .lighting(LIGHTING)
                .scale(24)
                .render(gg);
        ms.popPose();
    }
}
