package com.mrh0.createaddition.blocks.rolling_mill;

import dev.xhyrom.graft.item.ItemStackHandler;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RollingMillOutputTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@Test
	void resultHasToFitCompletely() {
		var output = new ItemStackHandler(1);
		output.setStackInSlot(0, new ItemStack(Items.STICK, 63));
		assertTrue(RollingMillBlockEntity.fits(output, new ItemStack(Items.STICK, 1)));
		assertFalse(RollingMillBlockEntity.fits(output, new ItemStack(Items.STICK, 2)));
		assertFalse(RollingMillBlockEntity.fits(output, new ItemStack(Items.IRON_INGOT, 1)));
		assertEquals(63, output.getStackInSlot(0).getCount());
	}
}
