package com.mrh0.createaddition.compat.emi;

import com.mojang.math.Axis;
import com.mrh0.createaddition.blocks.tesla_coil.TeslaCoilBlock;
import com.mrh0.createaddition.index.CABlocks;
import com.simibubi.create.compat.emi.CreateEmiAnimations;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Direction;

public final class CreateAdditionEmiAnimations {
	private CreateAdditionEmiAnimations() {}

	public static void addRollingMill(WidgetHolder widgets, int x, int y) {
		widgets.addTexture(AllGuiTextures.JEI_SHADOW.location, x - 16, y + 13,
				AllGuiTextures.JEI_SHADOW.getWidth(), AllGuiTextures.JEI_SHADOW.getHeight(),
				AllGuiTextures.JEI_SHADOW.getStartX(), AllGuiTextures.JEI_SHADOW.getStartY());
		widgets.addDrawable(x, y, 0, 0, (graphics, mouseX, mouseY, delta) -> renderRollingMill(graphics));
	}

	public static void renderRollingMill(GuiGraphics graphics) {
		var matrices = graphics.pose();
		matrices.pushPose();
		matrices.translate(-2, 18, 0);
		matrices.mulPose(Axis.XP.rotationDegrees(-22.5f));
		matrices.mulPose(Axis.YP.rotationDegrees(22.5f));
		int scale = 22;

		CreateEmiAnimations.blockElement(CreateEmiAnimations.shaft(Direction.Axis.Z))
				.rotateBlock(0, 0, -CreateEmiAnimations.getCurrentAngle())
				.scale(scale)
				.render(graphics);

		CreateEmiAnimations.blockElement(CreateEmiAnimations.shaft(Direction.Axis.Z))
				.atLocal(0f, -4f / 16f, 0f)
				.rotateBlock(0, 0, CreateEmiAnimations.getCurrentAngle())
				.scale(scale)
				.render(graphics);

		CreateEmiAnimations.blockElement(CABlocks.ROLLING_MILL.getDefaultState())
				.scale(scale)
				.render(graphics);

		matrices.popPose();
	}

	public static void addTeslaCoil(WidgetHolder widgets, int x, int y) {
		widgets.addTexture(AllGuiTextures.JEI_SHADOW.location, x - 16, y + 13,
				AllGuiTextures.JEI_SHADOW.getWidth(), AllGuiTextures.JEI_SHADOW.getHeight(),
				AllGuiTextures.JEI_SHADOW.getStartX(), AllGuiTextures.JEI_SHADOW.getStartY());
		widgets.addDrawable(x, y, 0, 0, (graphics, mouseX, mouseY, delta) -> {
			var matrices = graphics.pose();
			matrices.pushPose();
			matrices.translate(-2, 18, 0);
			CreateEmiAnimations.blockElement(CABlocks.TESLA_COIL.getDefaultState()
							.setValue(TeslaCoilBlock.FACING, Direction.DOWN)
							.setValue(TeslaCoilBlock.POWERED, true))
					.rotateBlock(22.5, 22.5, 0)
					.scale(22)
					.render(graphics);
			matrices.popPose();
		});
	}

	public static void addChargingCoil(GuiGraphics graphics) {
		var matrices = graphics.pose();
		matrices.pushPose();
		matrices.translate(0, 0, 200);
		matrices.mulPose(Axis.XP.rotationDegrees(-15.5f));
		matrices.mulPose(Axis.YP.rotationDegrees(22.5f));
		CreateEmiAnimations.blockElement(CABlocks.TESLA_COIL.getDefaultState()
						.setValue(TeslaCoilBlock.FACING, Direction.UP)
						.setValue(TeslaCoilBlock.POWERED, true))
				.scale(24)
				.render(graphics);
		matrices.popPose();
	}
}
