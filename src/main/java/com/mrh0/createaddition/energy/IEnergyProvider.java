package com.mrh0.createaddition.energy;

import net.minecraft.core.Direction;
import dev.xhyrom.graft.energy.IEnergyStorage;

import javax.annotation.Nullable;

public interface IEnergyProvider {
    IEnergyStorage getEnergyStorage(@Nullable Direction direction);
}
