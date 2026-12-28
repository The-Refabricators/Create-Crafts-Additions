package com.mrh0.createaddition;

import com.mrh0.createaddition.energy.InternalEnergyStorage;
import dev.xhyrom.graft.energy.EnergyStorage;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EnergyTest {
	@Test
	void simulationAndPersistenceRespectTransferLimits() {
		var store = new InternalEnergyStorage(5000, 3000, 1000);
		assertEquals(3000, store.receiveEnergy(6000, true));
		assertEquals(0, store.getEnergyStored());
		assertEquals(3000, store.receiveEnergy(6000, false));
		assertEquals(2000, store.receiveEnergy(6000, false));
		assertEquals(0, store.receiveEnergy(1, false));
		assertEquals(1000, store.extractEnergy(2000, true));
		assertEquals(5000, store.getEnergyStored());

		CompoundTag tag = store.write(new CompoundTag());
		assertEquals(1000, store.extractEnergy(2000, false));
		store.read(tag);
		assertEquals(5000, store.getEnergyStored());
	}

	@Test
	void outputOnlySourceKeepsRejectedEnergy() {
		var source = new InternalEnergyStorage(5000, 0, 1000, 5000);
		var target = new EnergyStorage(5000) {
			@Override
			public int receiveEnergy(int offered, boolean simulate) {
				return super.receiveEnergy(simulate ? offered : Math.min(offered, 200), simulate);
			}
		};
		assertEquals(200, source.transferTo(target, 3000));
		assertEquals(4800, source.getEnergyStored());
		assertEquals(200, target.getEnergyStored());
		assertEquals(0, source.transferTo(new EnergyStorage(0), 3000));
		assertEquals(4800, source.getEnergyStored());
	}
}
