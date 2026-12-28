package com.mrh0.createaddition.item;

import net.fabricmc.fabric.api.registry.FuelRegistry;
import net.minecraft.world.item.Item;

public class BiomassPelletItem extends Item {
	public static final int BURN_TIME = 6400;

	public BiomassPelletItem(Properties props) {
		super(props);
		FuelRegistry.INSTANCE.add(this, BURN_TIME);
	}
}
