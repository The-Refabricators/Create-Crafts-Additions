package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.CreateAddition;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;

/**
 * Fabric creates the test classes while mods are still initializing, so neither they nor this class may refer to
 * Create or Create Crafts & Additions content from a static field.
 */
final class TestSupport {
	private TestSupport() {}

	// Fixtures

	static BlockState shaft(Direction.Axis axis) {
		return AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, axis);
	}

	static BlockState creativeMotor(Direction facing) {
		return AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, facing);
	}

	/** Sets a motor's speed the way its value box on the block does. */
	static void setMotorSpeed(GameTestHelper ctx, BlockPos pos, int rpm) {
		SmartBlockEntity motor = ctx.getBlockEntity(pos);
		ScrollValueBehaviour speed = motor.getBehaviour(ScrollValueBehaviour.TYPE);
		ctx.assertTrue(speed != null, "The motor at " + pos + " has no speed setting");
		speed.setValue(rpm);
	}

	// Observations

	static float speed(GameTestHelper ctx, BlockPos pos) {
		KineticBlockEntity kinetic = ctx.getBlockEntity(pos);
		return kinetic.getSpeed();
	}

	static void assertSpeed(GameTestHelper ctx, BlockPos pos, float rpm) {
		float speed = Math.abs(speed(ctx, pos));
		ctx.assertTrue(speed == rpm, "Expected " + rpm + " RPM at " + pos + " but it turns at " + speed);
	}

	static void assertAmount(GameTestHelper ctx, long expected, long actual, String what) {
		ctx.assertTrue(expected == actual, what + ": expected " + expected + " but got " + actual);
	}

	// Energy, always through the lookup other mods use

	static EnergyStorage energy(GameTestHelper ctx, BlockPos pos, @Nullable Direction side) {
		EnergyStorage storage = EnergyStorage.SIDED.find(ctx.getLevel(), ctx.absolutePos(pos), side);
		ctx.assertTrue(storage != null, ctx.getBlockState(pos).getBlock() + " offers no energy storage on side " + side);
		return storage;
	}

	static EnergyStorage energy(GameTestHelper ctx, BlockPos pos) {
		return energy(ctx, pos, Direction.UP);
	}

	static long stored(GameTestHelper ctx, BlockPos pos) {
		return energy(ctx, pos).getAmount();
	}

	static long insert(EnergyStorage storage, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage.insert(amount, transaction);
			transaction.commit();
			return inserted;
		}
	}

	static long extract(EnergyStorage storage, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long extracted = storage.extract(amount, transaction);
			transaction.commit();
			return extracted;
		}
	}

	/** Inserts exactly this much, in as many transactions as the block's transfer limit needs. */
	static void charge(GameTestHelper ctx, BlockPos pos, long amount) {
		EnergyStorage storage = energy(ctx, pos);
		long left = amount;
		while (left > 0) {
			long inserted = insert(storage, left);
			ctx.assertTrue(inserted > 0, ctx.getBlockState(pos).getBlock() + " took " + (amount - left) + " of " + amount + " FE");
			left -= inserted;
		}
	}

	static void drain(GameTestHelper ctx, BlockPos pos) {
		EnergyStorage storage = energy(ctx, pos);
		while (extract(storage, Long.MAX_VALUE) > 0) {}
		assertAmount(ctx, 0, storage.getAmount(), "Energy left after draining");
	}

	/** Compares a block's energy between two moments. Counts real level ticks, not the ticks a step was asked to wait. */
	static final class Meter {
		private final GameTestHelper ctx;
		private final BlockPos pos;
		private long amount;
		private long time;

		Meter(GameTestHelper ctx, BlockPos pos) {
			this.ctx = ctx;
			this.pos = pos;
		}

		void start() {
			amount = stored(ctx, pos);
			time = ctx.getLevel().getGameTime();
		}

		long gained() {
			return stored(ctx, pos) - amount;
		}

		long ticks() {
			return ctx.getLevel().getGameTime() - time;
		}
	}

	// Items

	static Storage<ItemVariant> items(GameTestHelper ctx, BlockPos pos, @Nullable Direction side) {
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(ctx.getLevel(), ctx.absolutePos(pos), side);
		ctx.assertTrue(storage != null, ctx.getBlockState(pos).getBlock() + " offers no item storage on side " + side);
		return storage;
	}

	static long insert(Storage<ItemVariant> storage, Item item, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage.insert(ItemVariant.of(item), amount, transaction);
			transaction.commit();
			return inserted;
		}
	}

	static long extract(Storage<ItemVariant> storage, Item item, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long extracted = storage.extract(ItemVariant.of(item), amount, transaction);
			transaction.commit();
			return extracted;
		}
	}

	static long count(Storage<ItemVariant> storage, Item item) {
		long count = 0;
		for (StorageView<ItemVariant> view : storage)
			if (!view.isResourceBlank() && view.getResource().isOf(item)) count += view.getAmount();
		return count;
	}

	// Saving and loading

	/**
	 * Saves the block entities, unloads all of them as a chunk unload does, and loads new ones from the saved data.
	 * All of them unload before the first one loads, so none can copy its state from a neighbour that stayed.
	 */
	static void saveAndReload(GameTestHelper ctx, BlockPos... positions) {
		ServerLevel level = ctx.getLevel();
		HolderLookup.Provider registries = level.registryAccess();
		List<CompoundTag> saved = new ArrayList<>();
		List<BlockEntity> old = new ArrayList<>();
		for (BlockPos pos : positions) {
			SmartBlockEntity be = ctx.getBlockEntity(pos);
			saved.add(be.saveWithFullMetadata(registries));
			old.add(be);
		}
		for (BlockEntity be : old) {
			((SmartBlockEntity) be).onChunkUnloaded();
			level.removeBlockEntity(be.getBlockPos());
		}
		for (int i = 0; i < positions.length; i++) {
			BlockPos pos = ctx.absolutePos(positions[i]);
			BlockEntity loaded = BlockEntity.loadStatic(pos, level.getBlockState(pos), saved.get(i), registries);
			ctx.assertTrue(loaded != null, "The block entity at " + positions[i] + " did not load from its saved data");
			level.setBlockEntity(loaded);
			ctx.assertTrue(level.getBlockEntity(pos) == loaded && loaded != old.get(i), "The block entity at " + positions[i] + " was not replaced");
		}
	}

	// Steps

	static Script script(GameTestHelper ctx) {
		return new Script(ctx.startSequence());
	}

	/** A test sequence in which any exception fails the test. A plain sequence lets most of them crash the server. */
	static final class Script {
		private final GameTestSequence sequence;

		private Script(GameTestSequence sequence) {
			this.sequence = sequence;
		}

		Script idle(int ticks) {
			sequence.thenIdle(ticks);
			return this;
		}

		Script then(Runnable step) {
			sequence.thenExecute(guard(step));
			return this;
		}

		/** Retries every tick; if the test times out it fails with the last failed assertion. */
		Script until(Runnable assertion) {
			sequence.thenWaitUntil(guard(assertion));
			return this;
		}

		void succeed() {
			sequence.thenSucceed();
		}

		private static Runnable guard(Runnable step) {
			return () -> {
				try {
					step.run();
				} catch (GameTestAssertException e) {
					throw e;
				} catch (RuntimeException | LinkageError e) {
					CreateAddition.LOGGER.error("GameTest step threw", e);
					throw new GameTestAssertException("Step threw " + e);
				}
			};
		}
	}
}
