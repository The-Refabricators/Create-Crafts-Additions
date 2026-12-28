package com.mrh0.createaddition.item;

import com.mrh0.createaddition.config.CommonConfig;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;

public class DiamondGritSandpaperItem extends SandPaperItem {
	public DiamondGritSandpaperItem(Properties properties) {
		super(properties);
		// Create's constructor always sets a durability of 8.
		DefaultItemComponentEvents.MODIFY.register(context -> context.modify(this,
				components -> components.set(DataComponents.MAX_DAMAGE, CommonConfig.DIAMOND_GRIT_SANDPAPER_USES.get())));
	}
}
