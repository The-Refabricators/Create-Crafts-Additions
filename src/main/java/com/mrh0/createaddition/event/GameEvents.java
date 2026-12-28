package com.mrh0.createaddition.event;

import com.mrh0.createaddition.blocks.liquid_blaze_burner.LiquidBlazeBurnerBlock;
import com.mrh0.createaddition.blocks.portable_energy_interface.PortableEnergyManager;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.network.WireGraph;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class GameEvents {
	public static void register() {
		ServerTickEvents.START_WORLD_TICK.register(WireGraph::tick);
		// Ticked with the server instead of a level because some contraptions can switch levels.
		ServerTickEvents.START_SERVER_TICK.register(server -> PortableEnergyManager.tick());
		ServerChunkEvents.CHUNK_LOAD.register(WireGraph::chunkLoaded);
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((be, level) -> {
			if (be instanceof IWireNode node) WireGraph.nodeLoaded(level, node);
		});
		ServerWorldEvents.UNLOAD.register((server, level) -> WireGraph.levelUnloaded(level));
		UseBlockCallback.EVENT.register(GameEvents::convertBlazeBurner);
	}

	private static InteractionResult convertBlazeBurner(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
		if (level.isClientSide() || player.isSpectator()) return InteractionResult.PASS;

		ItemStack stack = player.getItemInHand(hand);
		BlockPos pos = hit.getBlockPos();
		BlockState state = level.getBlockState(pos);
		if (!stack.is(CAItems.STRAW.get()) || !state.is(AllBlocks.BLAZE_BURNER.get())) return InteractionResult.PASS;
		if (!(level.getBlockEntity(pos) instanceof BlazeBurnerBlockEntity)) return InteractionResult.PASS;

		level.setBlockAndUpdate(pos, CABlocks.LIQUID_BLAZE_BURNER.getDefaultState()
				.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING)
				.setValue(LiquidBlazeBurnerBlock.FACING, state.getValue(BlazeBurnerBlock.FACING)));
		if (!player.isCreative()) stack.shrink(1);
		return InteractionResult.SUCCESS;
	}
}
