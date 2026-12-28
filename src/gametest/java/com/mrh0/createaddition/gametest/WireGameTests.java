package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.blocks.connector.base.AbstractConnectorBlock;
import com.mrh0.createaddition.blocks.connector.base.ConnectorMode;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.WireConnectResult;
import com.mrh0.createaddition.energy.WireType;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.mrh0.createaddition.gametest.TestSupport.assertAmount;
import static com.mrh0.createaddition.gametest.TestSupport.assertSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.charge;
import static com.mrh0.createaddition.gametest.TestSupport.saveAndReload;
import static com.mrh0.createaddition.gametest.TestSupport.script;
import static com.mrh0.createaddition.gametest.TestSupport.shaft;
import static com.mrh0.createaddition.gametest.TestSupport.stored;

public class WireGameTests implements FabricGameTest {
	// Accumulators only push energy up and down, so all energy between these two has to go through the connectors.
	private static final BlockPos SOURCE = new BlockPos(1, 1, 2);
	private static final BlockPos FROM = new BlockPos(2, 1, 2);
	private static final BlockPos TO = new BlockPos(5, 1, 2);
	private static final BlockPos TARGET = new BlockPos(6, 1, 2);

	static void placeConnectors(GameTestHelper ctx) {
		ctx.setBlock(FROM, CABlocks.SMALL_CONNECTOR.getDefaultState()
				.setValue(AbstractConnectorBlock.FACING, Direction.WEST).setValue(AbstractConnectorBlock.MODE, ConnectorMode.Pull));
		ctx.setBlock(TO, CABlocks.SMALL_CONNECTOR.getDefaultState()
				.setValue(AbstractConnectorBlock.FACING, Direction.EAST).setValue(AbstractConnectorBlock.MODE, ConnectorMode.Push));
	}

	static void connect(GameTestHelper ctx) {
		WireConnectResult result = IWireNode.connect(ctx.getLevel(), ctx.absolutePos(FROM), 0, ctx.absolutePos(TO), 0, WireType.COPPER);
		ctx.assertTrue(result.isLinked(), "Connecting the wire returned " + result);
	}

	private static void placeAccumulatorsAndConnectors(GameTestHelper ctx) {
		ctx.setBlock(SOURCE, CABlocks.MODULAR_ACCUMULATOR.get());
		ctx.setBlock(TARGET, CABlocks.MODULAR_ACCUMULATOR.get());
		placeConnectors(ctx);
	}

	private static IWireNode node(GameTestHelper ctx, BlockPos pos) {
		IWireNode node = IWireNode.getWireNode(ctx.getLevel(), ctx.absolutePos(pos));
		ctx.assertTrue(node != null, "No connector at " + pos);
		return node;
	}

	private static void assertConnected(GameTestHelper ctx) {
		ctx.assertTrue(node(ctx, FROM).hasConnectionTo(ctx.absolutePos(TO)), "The first connector lost its wire");
		ctx.assertTrue(node(ctx, TO).hasConnectionTo(ctx.absolutePos(FROM)), "The second connector lost its wire");
		ctx.assertTrue(node(ctx, FROM).getNodeType(0) == WireType.COPPER, "The wire is " + node(ctx, FROM).getNodeType(0) + " instead of copper");
	}

	private static void assertAllArrived(GameTestHelper ctx, long amount) {
		assertAmount(ctx, amount, stored(ctx, TARGET), "FE that arrived through the wire");
		assertAmount(ctx, 0, stored(ctx, SOURCE), "FE left at the source");
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void wireMovesAllEnergyAndLosesNone(GameTestHelper ctx) {
		placeAccumulatorsAndConnectors(ctx);
		charge(ctx, SOURCE, 10_000);
		script(ctx)
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 0, stored(ctx, TARGET), "FE that arrived without a wire");
					connect(ctx);
				})
				.until(() -> assertAllArrived(ctx, 10_000))
				.idle(20)
				.then(() -> assertAllArrived(ctx, 10_000))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void wiresSurviveSavingAndLoading(GameTestHelper ctx) {
		placeAccumulatorsAndConnectors(ctx);
		script(ctx)
				.idle(5)
				.then(() -> {
					connect(ctx);
					assertConnected(ctx);
				})
				.idle(5)
				.then(() -> {
					charge(ctx, SOURCE, 10_000);
					saveAndReload(ctx, SOURCE, FROM, TO, TARGET);
					assertConnected(ctx);
				})
				.until(() -> assertAllArrived(ctx, 10_000))
				// Long enough for the wire graph to check the loaded connectors against each other.
				.idle(40)
				.then(() -> assertConnected(ctx))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void breakingAConnectorRemovesTheWire(GameTestHelper ctx) {
		placeAccumulatorsAndConnectors(ctx);
		long[] arrived = new long[1];
		script(ctx)
				.idle(5)
				.then(() -> {
					connect(ctx);
					charge(ctx, SOURCE, 100_000);
				})
				.until(() -> ctx.assertTrue(stored(ctx, TARGET) > 0, "No FE arrived before the connector was broken"))
				.then(() -> {
					ctx.destroyBlock(TO);
					ctx.assertFalse(node(ctx, FROM).hasAnyConnection(), "The other connector kept its wire");
					arrived[0] = stored(ctx, TARGET);
				})
				.idle(20)
				.then(() -> {
					assertAmount(ctx, arrived[0], stored(ctx, TARGET), "FE at the target without its connector");
					ctx.assertTrue(stored(ctx, SOURCE) > 0, "The source ran out, so this shows nothing");
					ctx.assertItemEntityCountIs(CAItems.COPPER_WIRE.get(), FROM, 3, 4);
				})
				.succeed();
	}

	/** Everything a player does by hand: placing connectors on machines and using a spool on both of them. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void playerWiresAnAccumulatorToAMotor(GameTestHelper ctx) {
		BlockPos shaft = TARGET.east();
		ctx.setBlock(SOURCE, CABlocks.MODULAR_ACCUMULATOR.get());
		ctx.setBlock(TARGET, CABlocks.ELECTRIC_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		ctx.setBlock(shaft, shaft(Direction.Axis.X));
		charge(ctx, SOURCE, 20_000);
		Player player = ctx.makeMockPlayer(GameType.SURVIVAL);
		script(ctx)
				.idle(5)
				.then(() -> {
					useOn(ctx, player, CABlocks.SMALL_CONNECTOR.asStack(), SOURCE, Direction.EAST);
					useOn(ctx, player, CABlocks.SMALL_CONNECTOR.asStack(), TARGET, Direction.WEST);
					ctx.assertBlockProperty(FROM, AbstractConnectorBlock.FACING, Direction.WEST);
					ctx.assertBlockProperty(FROM, AbstractConnectorBlock.MODE, ConnectorMode.Pull);
					ctx.assertBlockProperty(TO, AbstractConnectorBlock.FACING, Direction.EAST);
					ctx.assertBlockProperty(TO, AbstractConnectorBlock.MODE, ConnectorMode.Push);

					ItemStack spool = CAItems.COPPER_SPOOL.asStack();
					useOn(ctx, player, spool, FROM, Direction.EAST);
					useOn(ctx, player, spool, TO, Direction.WEST);
					assertConnected(ctx);
					assertAmount(ctx, 0, player.getInventory().countItem(CAItems.COPPER_SPOOL.get()), "Copper spools left after using one");
					assertAmount(ctx, 1, player.getInventory().countItem(CAItems.SPOOL.get()), "Empty spools returned");
				})
				.until(() -> assertSpeed(ctx, shaft, 32))
				.succeed();
	}

	private static void useOn(GameTestHelper ctx, Player player, ItemStack stack, BlockPos pos, Direction face) {
		BlockPos absolute = ctx.absolutePos(pos);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), face, absolute, false);
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}
}
