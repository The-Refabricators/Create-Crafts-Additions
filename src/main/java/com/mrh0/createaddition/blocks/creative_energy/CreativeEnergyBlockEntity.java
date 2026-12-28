package com.mrh0.createaddition.blocks.creative_energy;

import com.mrh0.createaddition.energy.CreativeEnergyStorage;
import com.mrh0.createaddition.energy.EnergyAccess;

import com.mrh0.createaddition.index.CABlockEntities;
import com.simibubi.create.content.logistics.crate.CrateBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import dev.xhyrom.graft.capability.Capabilities;
import dev.xhyrom.graft.capability.RegisterCapabilitiesEvent;
import dev.xhyrom.graft.energy.IEnergyStorage;


public class CreativeEnergyBlockEntity extends CrateBlockEntity {

	protected final CreativeEnergyStorage capability;

	public CreativeEnergyBlockEntity(BlockEntityType<?> tileEntityTypeIn, BlockPos pos, BlockState state) {
		super(tileEntityTypeIn, pos, state);
		capability = new CreativeEnergyStorage();
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(
				Capabilities.EnergyStorage.BLOCK,
				CABlockEntities.CREATIVE_ENERGY.get(),
				(be, context) -> be.capability
		);
	}
	
	@Override
	public void tick() {
		super.tick();
		if (level == null) return;
		if (level.isClientSide()) return;
		
		for (Direction d : Direction.values()) {
			IEnergyStorage ies = EnergyAccess.neighbour(level, worldPosition, d);
			if (ies == null) continue;
			ies.receiveEnergy(Integer.MAX_VALUE, false);
		}
	}
	
}
