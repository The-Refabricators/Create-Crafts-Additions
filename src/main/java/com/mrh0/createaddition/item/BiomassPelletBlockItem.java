package com.mrh0.createaddition.item;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

public class BiomassPelletBlockItem extends BlockItem {

	public BiomassPelletBlockItem(Block pBlock, Properties pProperties) {
		super(pBlock, pProperties);
		FuelRegistry.INSTANCE.add(this, BiomassPelletItem.BURN_TIME * 9);
	}
}
