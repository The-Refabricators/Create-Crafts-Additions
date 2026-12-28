package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlockEntity;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static com.mrh0.createaddition.gametest.TestSupport.assertAmount;
import static com.mrh0.createaddition.gametest.TestSupport.charge;
import static com.mrh0.createaddition.gametest.TestSupport.energy;
import static com.mrh0.createaddition.gametest.TestSupport.extract;
import static com.mrh0.createaddition.gametest.TestSupport.insert;
import static com.mrh0.createaddition.gametest.TestSupport.saveAndReload;
import static com.mrh0.createaddition.gametest.TestSupport.script;
import static com.mrh0.createaddition.gametest.TestSupport.stored;

public class EnergyStorageGameTests implements FabricGameTest {
	private static final BlockPos BASE = new BlockPos(2, 1, 2);
	private static final long PER_BLOCK = 2_000_000;

	// Transactions

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void abortedTransfersChangeNothingAndCommittedOnesMoveTheReturnedAmount(GameTestHelper ctx) {
		BlockPos motor = new BlockPos(1, 1, 1);
		BlockPos coil = new BlockPos(3, 1, 1);
		BlockPos accumulator = new BlockPos(5, 1, 1);
		ctx.setBlock(motor, CABlocks.ELECTRIC_MOTOR.get());
		ctx.setBlock(coil, CABlocks.TESLA_COIL.get());
		ctx.setBlock(accumulator, CABlocks.MODULAR_ACCUMULATOR.get());

		assertAbortAndCommit(ctx, motor, true, 1000);
		assertAbortAndCommit(ctx, coil, true, 1000);
		assertAbortAndCommit(ctx, accumulator, true, 1000);
		assertAbortAndCommit(ctx, accumulator, false, 400);
		// More than fits: the returned amount has to be what was really taken.
		assertAbortAndCommit(ctx, motor, true, 1_000_000);
		assertAmount(ctx, 5000, stored(ctx, motor), "FE in a full motor");
		assertAmount(ctx, 0, insert(energy(ctx, motor), 1), "FE taken by a full motor");

		long before = stored(ctx, accumulator);
		EnergyStorage storage = energy(ctx, accumulator);
		try (Transaction outer = Transaction.openOuter()) {
			assertAmount(ctx, 1000, storage.insert(1000, outer), "FE inserted by the outer transaction");
			try (Transaction inner = outer.openNested()) {
				assertAmount(ctx, 500, storage.insert(500, inner), "FE inserted by the nested transaction");
			}
			outer.commit();
		}
		assertAmount(ctx, before + 1000, stored(ctx, accumulator), "FE after only the nested transaction was aborted");
		ctx.succeed();
	}

	/** Moves energy once in an aborted and once in a committed transaction. */
	static void assertAbortAndCommit(GameTestHelper ctx, BlockPos pos, boolean insert, long amount) {
		String block = ctx.getBlockState(pos).getBlock().getName().getString();
		long before = stored(ctx, pos);
		long moved;
		try (Transaction transaction = Transaction.openOuter()) {
			EnergyStorage storage = energy(ctx, pos);
			moved = insert ? storage.insert(amount, transaction) : storage.extract(amount, transaction);
			ctx.assertTrue(moved > 0 && moved <= amount, block + " moved " + moved + " of " + amount + " FE");
		}
		assertAmount(ctx, before, stored(ctx, pos), block + " after an aborted transfer");

		long committed = insert ? insert(energy(ctx, pos), amount) : extract(energy(ctx, pos), amount);
		assertAmount(ctx, moved, committed, block + " committed a different amount than it offered");
		assertAmount(ctx, insert ? before + committed : before - committed, stored(ctx, pos), block + " after a committed transfer");
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void capacitorItemUsesTheSameTransactions(GameTestHelper ctx) {
		SimpleContainer container = new SimpleContainer(CAItems.CAPACITOR.asStack());
		ContainerItemContext slot = ContainerItemContext.ofSingleSlot(InventoryStorage.of(container, null).getSlot(0));
		EnergyStorage capacitor = slot.find(EnergyStorage.ITEM);
		ctx.assertTrue(capacitor != null, "The capacitor offers no energy storage");
		assertAmount(ctx, 5000, capacitor.getCapacity(), "Capacitor capacity");
		try (Transaction transaction = Transaction.openOuter()) {
			ctx.assertTrue(capacitor.insert(300, transaction) == 300, "The capacitor did not take 300 FE");
		}
		assertAmount(ctx, 0, capacitor.getAmount(), "Capacitor after an aborted transfer");
		assertAmount(ctx, 300, insert(capacitor, 300), "FE put into the capacitor");
		assertAmount(ctx, 300, capacitor.getAmount(), "Capacitor after a committed transfer");
		assertAmount(ctx, 100, extract(capacitor, 100), "FE taken from the capacitor");
		assertAmount(ctx, 200, capacitor.getAmount(), "Capacitor after taking some out");
		ctx.succeed();
	}

	/** The mod restricts what a block does with energy rather than which side it does it on, so check every side. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void everySideAllowsOnlyWhatTheBlockDoes(GameTestHelper ctx) {
		BlockPos motor = new BlockPos(1, 1, 1);
		BlockPos coil = new BlockPos(3, 1, 1);
		BlockPos alternator = new BlockPos(5, 1, 1);
		BlockPos creative = new BlockPos(1, 1, 4);
		BlockPos accumulator = new BlockPos(3, 1, 4);
		ctx.setBlock(motor, CABlocks.ELECTRIC_MOTOR.get());
		ctx.setBlock(coil, CABlocks.TESLA_COIL.get());
		ctx.setBlock(alternator, CABlocks.ALTERNATOR.get());
		ctx.setBlock(creative, CABlocks.CREATIVE_ENERGY.get());
		ctx.setBlock(accumulator, CABlocks.MODULAR_ACCUMULATOR.get());

		List<Direction> sides = new ArrayList<>(Arrays.asList(Direction.values()));
		sides.add(null);
		for (Direction side : sides) {
			assertDirections(ctx, motor, side, true, false);
			assertDirections(ctx, coil, side, true, false);
			assertDirections(ctx, alternator, side, false, true);
			assertDirections(ctx, creative, side, false, true);
			assertDirections(ctx, accumulator, side, true, true);
		}
		// All sides share one buffer.
		assertAmount(ctx, 700, insert(energy(ctx, motor, Direction.NORTH), 700), "FE inserted from the north");
		for (Direction side : sides) assertAmount(ctx, 700, energy(ctx, motor, side).getAmount(), "FE seen from side " + side);
		ctx.succeed();
	}

	private static void assertDirections(GameTestHelper ctx, BlockPos pos, Direction side, boolean inserts, boolean extracts) {
		EnergyStorage storage = energy(ctx, pos, side);
		String where = ctx.getBlockState(pos).getBlock().getName().getString() + " on side " + side;
		ctx.assertTrue(storage.supportsInsertion() == inserts, where + (inserts ? " refuses" : " allows") + " insertion");
		ctx.assertTrue(storage.supportsExtraction() == extracts, where + (extracts ? " refuses" : " allows") + " extraction");
		if (!inserts) assertAmount(ctx, 0, insert(storage, 100), "FE inserted into " + where);
		if (!extracts) {
			insert(storage, 100);
			assertAmount(ctx, 0, extract(storage, 100), "FE extracted from " + where);
			// Leave nothing behind for the shared buffer check.
			BlockPos absolute = ctx.absolutePos(pos);
			var be = ctx.getLevel().getBlockEntity(absolute);
			var tag = be.saveWithoutMetadata(ctx.getLevel().registryAccess());
			tag.putInt("energy", 0);
			be.loadWithComponents(tag, ctx.getLevel().registryAccess());
			assertAmount(ctx, 0, storage.getAmount(), "FE left in " + where);
		}
	}

	// Modular accumulator

	private static void placeAccumulator(GameTestHelper ctx, BlockPos pos) {
		ctx.setBlock(pos, CABlocks.MODULAR_ACCUMULATOR.get());
	}

	private static ModularAccumulatorBlockEntity accumulator(GameTestHelper ctx, BlockPos pos) {
		return ctx.getBlockEntity(pos);
	}

	/** Adds up the multiblocks these blocks belong to, counting each multiblock once. */
	private static long totalEnergy(GameTestHelper ctx, BlockPos... blocks) {
		// Controllers are world positions; the storage is looked up there directly.
		Set<BlockPos> controllers = new LinkedHashSet<>();
		for (BlockPos pos : blocks) {
			BlockPos controller = accumulator(ctx, pos).getController();
			ctx.assertTrue(EnergyStorage.SIDED.find(ctx.getLevel(), controller, Direction.UP) != null,
					"The accumulator at " + pos + " points at " + controller + ", which is " + ctx.getLevel().getBlockState(controller).getBlock());
			controllers.add(controller);
		}
		long total = 0;
		for (BlockPos controller : controllers) total += EnergyStorage.SIDED.find(ctx.getLevel(), controller, Direction.UP).getAmount();
		return total;
	}

	private static void assertFormed(GameTestHelper ctx, long energy, BlockPos... blocks) {
		for (BlockPos pos : blocks) {
			assertAmount(ctx, PER_BLOCK * blocks.length, energy(ctx, pos).getCapacity(), "Capacity seen at " + pos);
			assertAmount(ctx, energy, stored(ctx, pos), "FE seen at " + pos);
		}
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void accumulatorKeepsItsEnergyWhenItGrows(GameTestHelper ctx) {
		BlockPos upper = BASE.above();
		placeAccumulator(ctx, BASE);
		charge(ctx, BASE, 1_500_000);
		script(ctx)
				.idle(5)
				.then(() -> placeAccumulator(ctx, upper))
				.until(() -> assertFormed(ctx, 1_500_000, BASE, upper))
				.idle(20)
				.then(() -> {
					assertFormed(ctx, 1_500_000, BASE, upper);
					// The new half really is usable storage.
					charge(ctx, upper, 1_500_000);
					assertFormed(ctx, 3_000_000, BASE, upper);
				})
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void joiningChargedAccumulatorsAddsTheirEnergy(GameTestHelper ctx) {
		BlockPos[] square = {BASE, BASE.east(), BASE.south(), BASE.east().south()};
		for (int i = 0; i < 3; i++) {
			placeAccumulator(ctx, square[i]);
			charge(ctx, square[i], 100_000L * (i + 1));
		}
		script(ctx)
				.idle(5)
				.then(() -> {
					// Two or three blocks in a row are not a valid shape, so they are still separate.
					assertAmount(ctx, 600_000, stored(ctx, square[0]) + stored(ctx, square[1]) + stored(ctx, square[2]), "FE in three single accumulators");
					placeAccumulator(ctx, square[3]);
				})
				.until(() -> assertFormed(ctx, 600_000, square))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void breakingTheMiddleOfAnAccumulatorKeepsTheEnergy(GameTestHelper ctx) {
		assertSplitConserves(ctx, new BlockPos[] {BASE, BASE.above(), BASE.above(2)}, 1, 3_000_000);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void breakingTheControllerOfAnAccumulatorKeepsTheEnergy(GameTestHelper ctx) {
		assertSplitConserves(ctx, new BlockPos[] {BASE, BASE.above(), BASE.above(2)}, 0, 3_000_000);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void breakingTheCornerOfAWideAccumulatorKeepsTheEnergy(GameTestHelper ctx) {
		assertSplitConserves(ctx, new BlockPos[] {BASE, BASE.east(), BASE.south(), BASE.east().south()}, 3, 4_321_000);
	}

	/** {@code energy} has to fit into the blocks that stay; a full accumulator is a separate test. */
	private static void assertSplitConserves(GameTestHelper ctx, BlockPos[] blocks, int broken, long energy) {
		for (BlockPos pos : blocks) placeAccumulator(ctx, pos);
		List<BlockPos> remaining = new ArrayList<>(Arrays.asList(blocks));
		remaining.remove(broken);
		BlockPos[] survivors = remaining.toArray(BlockPos[]::new);
		script(ctx)
				.until(() -> assertFormed(ctx, 0, blocks))
				.then(() -> charge(ctx, blocks[0], energy))
				.idle(5)
				.then(() -> {
					assertFormed(ctx, energy, blocks);
					ModularAccumulatorBlockEntity removed = accumulator(ctx, blocks[broken]);
					ctx.destroyBlock(blocks[broken]);
					long retained = removed.getEnergy().getEnergyStored();
					long after = totalEnergy(ctx, survivors);
					assertAmount(ctx, energy, after + retained, "FE after the split (" + after + ") and in the broken block (" + retained + ")");
				})
				// The rest forms new multiblocks on the next ticks.
				.idle(20)
				.then(() -> assertAmount(ctx, energy, totalEnergy(ctx, survivors), "FE in the remaining blocks"))
				.succeed();
	}

	/** Breaking a block of a full accumulator can only lose what no longer fits. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void breakingAFullAccumulatorLeavesTheRestFull(GameTestHelper ctx) {
		BlockPos middle = BASE.above();
		BlockPos top = BASE.above(2);
		for (BlockPos pos : new BlockPos[] {BASE, middle, top}) placeAccumulator(ctx, pos);
		script(ctx)
				.until(() -> assertFormed(ctx, 0, BASE, middle, top))
				.then(() -> {
					charge(ctx, BASE, 3 * PER_BLOCK);
					ctx.destroyBlock(top);
					assertAmount(ctx, 2 * PER_BLOCK, totalEnergy(ctx, BASE, middle), "FE right after breaking one of three full blocks");
				})
				.until(() -> assertFormed(ctx, 2 * PER_BLOCK, BASE, middle))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void accumulatorSurvivesSavingAndLoading(GameTestHelper ctx) {
		BlockPos upper = BASE.above();
		placeAccumulator(ctx, BASE);
		placeAccumulator(ctx, upper);
		script(ctx)
				.until(() -> assertFormed(ctx, 0, BASE, upper))
				.then(() -> {
					charge(ctx, upper, 2_345_000);
					saveAndReload(ctx, BASE, upper);
				})
				.idle(20)
				.then(() -> {
					assertFormed(ctx, 2_345_000, BASE, upper);
					// Both blocks still work on the same buffer.
					extract(energy(ctx, upper), 5000);
					assertFormed(ctx, 2_340_000, BASE, upper);
				})
				.succeed();
	}
}
