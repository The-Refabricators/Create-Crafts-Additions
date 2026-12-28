package com.mrh0.createaddition.energy;

import net.minecraft.nbt.CompoundTag;
import dev.xhyrom.graft.energy.EnergyStorage;
import dev.xhyrom.graft.energy.IEnergyStorage;

public class InternalEnergyStorage extends EnergyStorage {
	public InternalEnergyStorage(int capacity) {
        super(capacity, capacity, capacity, 0);
    }

    public InternalEnergyStorage(int capacity, int maxTransfer) {
        super(capacity, maxTransfer, maxTransfer, 0);
    }

    public InternalEnergyStorage(int capacity, int maxReceive, int maxExtract) {
        super(capacity, maxReceive, maxExtract, 0);
    }

    public InternalEnergyStorage(int capacity, int maxReceive, int maxExtract, int energy) {
        super(capacity, maxReceive, maxExtract, energy);
    }
    
    public CompoundTag write(CompoundTag nbt) {
    	nbt.putInt("energy", energy);
    	return nbt;
    }
    
    public void read(CompoundTag nbt) {
    	setEnergy(nbt.getInt("energy"));
    }
    
    public CompoundTag write(CompoundTag nbt, String name) {
    	nbt.putInt("energy_"+name, energy);
    	return nbt;
    }
    
    public void read(CompoundTag nbt, String name) {
    	setEnergy(nbt.getInt("energy_"+name));
    }
    
    public int getSpace() {
    	return Math.max(getMaxEnergyStored() - getEnergyStored(), 0);
    }
    
    @Override
    public boolean canExtract() {
    	return maxExtract > 0;
    }
    
    @Override
    public boolean canReceive() {
    	return maxReceive > 0;
    }
    
    public int internalConsumeEnergy(int consume) {
    	int oenergy = energy;
        energy = Math.max(0, energy - consume);
        return oenergy - energy;
    }
    
    public int internalProduceEnergy(int produce) {
    	int oenergy = energy;
        energy = Math.min(capacity, energy + produce);
        return oenergy - energy;
    }
    
    public void setEnergy(int energy) {
    	this.energy = energy;
    }
    
    public void setCapacity(int capacity) {
    	this.capacity = capacity;
    }
    
    /** Moves up to {@code max} into the target and returns how much it took. What it refuses stays here. */
    public int transferTo(IEnergyStorage target, int max) {
    	int offered = extractEnergy(max, true);
    	if (offered <= 0) return 0;
    	int accepted = target.receiveEnergy(offered, false);
    	energy -= accepted;
    	return accepted;
    }
    
    @Override
    public String toString() {
    	return getEnergyStored() + "/" + getMaxEnergyStored() + " <-" + maxExtract + " ->" + maxReceive;
    }
}