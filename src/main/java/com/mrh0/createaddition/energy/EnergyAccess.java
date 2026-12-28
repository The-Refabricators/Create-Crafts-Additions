package com.mrh0.createaddition.energy;

import dev.xhyrom.graft.capability.Capabilities;
import dev.xhyrom.graft.energy.IEnergyStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class EnergyAccess {
	private EnergyAccess() {}

	/**
	 * The energy storage the block on the given side offers to the block at {@code pos}.
	 * Looked up on every call, so there is no cache to invalidate. Never loads a chunk.
	 */
	@Nullable
	public static IEnergyStorage neighbour(@Nullable Level level, BlockPos pos, Direction side) {
		if (level == null || level.isClientSide()) return null;
		return Capabilities.EnergyStorage.BLOCK.getCapability(level, pos.relative(side), side.getOpposite());
	}
}
