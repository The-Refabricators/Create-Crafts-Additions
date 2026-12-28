package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.blocks.tesla_coil.TeslaCoilBlock;
import com.mrh0.createaddition.gametest.TestSupport.Meter;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAFluids;
import com.mrh0.createaddition.index.CAItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import team.reborn.energy.api.EnergyStorage;

import static com.mrh0.createaddition.gametest.TestSupport.assertAmount;
import static com.mrh0.createaddition.gametest.TestSupport.charge;
import static com.mrh0.createaddition.gametest.TestSupport.count;
import static com.mrh0.createaddition.gametest.TestSupport.creativeMotor;
import static com.mrh0.createaddition.gametest.TestSupport.extract;
import static com.mrh0.createaddition.gametest.TestSupport.insert;
import static com.mrh0.createaddition.gametest.TestSupport.items;
import static com.mrh0.createaddition.gametest.TestSupport.script;
import static com.mrh0.createaddition.gametest.TestSupport.setMotorSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.shaft;
import static com.mrh0.createaddition.gametest.TestSupport.stored;

public class MachineGameTests implements FabricGameTest {

	// Rolling mill

	private static final BlockPos MOTOR = new BlockPos(1, 1, 3);
	private static final BlockPos SHAFT = new BlockPos(2, 1, 3);
	private static final BlockPos MILL = new BlockPos(3, 1, 3);

	private static void placeMill(GameTestHelper ctx) {
		ctx.setBlock(MILL, CABlocks.ROLLING_MILL.getDefaultState().setValue(HorizontalKineticBlock.HORIZONTAL_FACING, Direction.EAST));
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
	}

	private static void assertMill(GameTestHelper ctx, long ingots, long rods) {
		Storage<ItemVariant> mill = items(ctx, MILL, Direction.UP);
		assertAmount(ctx, ingots, count(mill, Items.IRON_INGOT), "Iron ingots in the mill");
		assertAmount(ctx, rods, count(mill, CAItems.IRON_ROD.get()), "Iron rods in the mill");
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void rollingMillRollsIngotsWhenTurning(GameTestHelper ctx) {
		placeMill(ctx);
		script(ctx)
				.idle(5)
				.then(() -> {
					Storage<ItemVariant> mill = items(ctx, MILL, Direction.UP);
					assertAmount(ctx, 0, insert(mill, Items.DIRT, 1), "Dirt accepted by the mill");
					assertAmount(ctx, 3, insert(mill, Items.IRON_INGOT, 3), "Iron ingots accepted by the mill");
					assertAmount(ctx, 0, extract(mill, Items.IRON_INGOT, 3), "Iron ingots pulled back out of the input");
				})
				.idle(40)
				.then(() -> {
					assertMill(ctx, 3, 0);
					ctx.setBlock(MOTOR, creativeMotor(Direction.EAST));
				})
				.idle(2)
				.then(() -> setMotorSpeed(ctx, MOTOR, 256))
				.until(() -> assertMill(ctx, 0, 6))
				.then(() -> {
					assertAmount(ctx, 6, extract(items(ctx, MILL, Direction.UP), CAItems.IRON_ROD.get(), 64), "Iron rods taken out of the mill");
					assertMill(ctx, 0, 0);
				})
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 400)
	public void rollingMillWaitsWhileItsOutputIsFull(GameTestHelper ctx) {
		assertBlockedMillWaits(ctx, 64);
	}

	/** One free place is not enough for a recipe that makes two rods. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 400)
	public void rollingMillWaitsWhileItsOutputHasTooLittleSpace(GameTestHelper ctx) {
		assertBlockedMillWaits(ctx, 63);
	}

	private static void assertBlockedMillWaits(GameTestHelper ctx, int lastStack) {
		placeMill(ctx);
		fillMillOutput(ctx, lastStack);
		long rods = 8 * 64 + lastStack;
		script(ctx)
				.idle(5)
				.then(() -> {
					assertAmount(ctx, 3, insert(items(ctx, MILL, Direction.UP), Items.IRON_INGOT, 3), "Iron ingots accepted by the mill");
					assertMill(ctx, 3, rods);
					ctx.setBlock(MOTOR, creativeMotor(Direction.EAST));
				})
				.idle(2)
				.then(() -> setMotorSpeed(ctx, MOTOR, 256))
				// An ingot takes 8 ticks at this speed.
				.idle(60)
				.then(() -> {
					TestSupport.assertSpeed(ctx, MILL, 256);
					assertMill(ctx, 3, rods);
					Storage<ItemVariant> mill = items(ctx, MILL, Direction.UP);
					long taken = 0;
					for (int i = 0; i < 9; i++) taken += extract(mill, CAItems.IRON_ROD.get(), 64);
					assertAmount(ctx, rods, taken, "Iron rods taken out of the blocked mill");
				})
				.until(() -> assertMill(ctx, 0, 6))
				.succeed();
	}

	/** Nothing can be inserted into the output, so load a mill that was saved with a full one. */
	private static void fillMillOutput(GameTestHelper ctx, int lastStack) {
		var registries = ctx.getLevel().registryAccess();
		BlockEntity mill = ctx.getBlockEntity(MILL);
		ListTag slots = new ListTag();
		for (int slot = 0; slot < 9; slot++) {
			CompoundTag stack = (CompoundTag) CAItems.IRON_ROD.asStack(slot == 8 ? lastStack : 64).save(registries);
			stack.putInt("Slot", slot);
			slots.add(stack);
		}
		CompoundTag output = new CompoundTag();
		output.putInt("Size", 9);
		output.put("Items", slots);
		CompoundTag saved = mill.saveWithFullMetadata(registries);
		saved.put("OutputInventory", output);
		mill.loadWithComponents(saved, registries);
	}

	// Tesla coil

	private static final BlockPos DEPOT = new BlockPos(3, 1, 3);
	private static final BlockPos COIL = new BlockPos(3, 3, 3);

	private static DepotBlockEntity placeCoilOverDepot(GameTestHelper ctx) {
		ctx.setBlock(DEPOT, AllBlocks.DEPOT.get());
		ctx.setBlock(COIL, CABlocks.TESLA_COIL.getDefaultState().setValue(TeslaCoilBlock.FACING, Direction.UP));
		return ctx.getBlockEntity(DEPOT);
	}

	private static long energyOf(ItemStack stack) {
		EnergyStorage storage = ContainerItemContext.withConstant(stack).find(EnergyStorage.ITEM);
		return storage == null ? -1 : storage.getAmount();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void teslaCoilChargesACapacitor(GameTestHelper ctx) {
		DepotBlockEntity depot = placeCoilOverDepot(ctx);
		depot.setHeldItem(CAItems.CAPACITOR.asStack());
		Meter coil = new Meter(ctx, COIL);
		script(ctx)
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 0, energyOf(depot.getHeldItem()), "FE in the capacitor under an empty coil");
					charge(ctx, COIL, 8000);
					coil.start();
				})
				.until(() -> assertAmount(ctx, 5000, energyOf(depot.getHeldItem()), "FE in the capacitor"))
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 5000, energyOf(depot.getHeldItem()), "FE in the full capacitor");
					assertAmount(ctx, 5000, -coil.gained(), "FE used by the coil");
				})
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void teslaCoilRunsChargingRecipes(GameTestHelper ctx) {
		DepotBlockEntity depot = placeCoilOverDepot(ctx);
		depot.setHeldItem(new ItemStack(Items.GOLD_NUGGET));
		charge(ctx, COIL, 3000);
		Item result = CAItems.ELECTRUM_NUGGET.get();
		script(ctx)
				.until(() -> assertAmount(ctx, 0, stored(ctx, COIL), "FE left in the coil"))
				.idle(20)
				.then(() -> {
					ctx.assertTrue(depot.getHeldItem().is(Items.GOLD_NUGGET), "3000 of 4000 FE already made " + depot.getHeldItem());
					charge(ctx, COIL, 3000);
				})
				.until(() -> ctx.assertTrue(depot.getHeldItem().is(result) && depot.getHeldItem().getCount() == 1, "The depot holds " + depot.getHeldItem()))
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 2000, stored(ctx, COIL), "FE left after a 4000 FE recipe");
					assertAmount(ctx, 0, count(items(ctx, DEPOT, Direction.UP), Items.GOLD_NUGGET), "Gold nuggets left on the depot");
				})
				.succeed();
	}

	// Liquid blaze burner

	private static final BlockPos BURNER = new BlockPos(3, 1, 3);
	private static final BlockPos TANK = BURNER.above();

	private static void placeBurner(GameTestHelper ctx, BlockPos pos) {
		ctx.setBlock(pos, CABlocks.LIQUID_BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
	}

	private static Fluid bioethanol() {
		return BuiltInRegistries.FLUID.get(BuiltInRegistries.FLUID.getKey(CAFluids.BIOETHANOL.get().getSource()));
	}

	private static Storage<FluidVariant> tank(GameTestHelper ctx, BlockPos pos) {
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(ctx.getLevel(), ctx.absolutePos(pos), Direction.NORTH);
		ctx.assertTrue(storage != null, ctx.getBlockState(pos).getBlock() + " offers no fluid storage");
		return storage;
	}

	private static long fluid(GameTestHelper ctx, BlockPos pos, Fluid fluid) {
		long amount = 0;
		for (StorageView<FluidVariant> view : tank(ctx, pos))
			if (!view.isResourceBlank() && view.getResource().isOf(fluid)) amount += view.getAmount();
		return amount;
	}

	private static void fillBucket(GameTestHelper ctx, BlockPos pos, Fluid fluid) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = tank(ctx, pos).insert(FluidVariant.of(fluid), FluidConstants.BUCKET, transaction);
			assertAmount(ctx, FluidConstants.BUCKET, inserted, "Droplets pumped into the burner");
			transaction.commit();
		}
	}

	private static float heat(GameTestHelper ctx, BlockPos pos) {
		return BoilerHeater.findHeat(ctx.getLevel(), ctx.absolutePos(pos), ctx.getBlockState(pos));
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void liquidBlazeBurnerHeatsABoilerWithBioethanol(GameTestHelper ctx) {
		BlockPos waterBurner = new BlockPos(6, 1, 6);
		placeBurner(ctx, waterBurner);
		placeBurner(ctx, BURNER);
		ctx.setBlock(TANK, AllBlocks.FLUID_TANK.get());
		// A tank only becomes a boiler with an engine on it.
		ctx.setBlock(TANK.east(), AllBlocks.STEAM_ENGINE.getDefaultState()
				.setValue(SteamEngineBlock.FACE, AttachFace.WALL).setValue(SteamEngineBlock.FACING, Direction.EAST));
		script(ctx)
				.idle(20)
				.then(() -> {
					FluidTankBlockEntity boiler = ctx.getBlockEntity(TANK);
					ctx.assertTrue(boiler.boiler.isActive(), "The steam engine did not turn the tank into a boiler");
					assertAmount(ctx, 0, boiler.boiler.activeHeat, "Boiler heat from an unlit burner");
					fillBucket(ctx, BURNER, bioethanol());
					fillBucket(ctx, waterBurner, Fluids.WATER);
				})
				.until(() -> {
					ctx.assertBlockProperty(BURNER, BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SEETHING);
					ctx.assertTrue(heat(ctx, BURNER) == 2, "The burner gives " + heat(ctx, BURNER) + " heat instead of 2");
					FluidTankBlockEntity boiler = ctx.getBlockEntity(TANK);
					assertAmount(ctx, 2, boiler.boiler.activeHeat, "Boiler heat from burning bioethanol");
				})
				.idle(20)
				.then(() -> {
					// It burns 100 mB for 2400 ticks at a time until more than 10000 ticks are stored: five times.
					assertAmount(ctx, FluidConstants.BUCKET / 2, fluid(ctx, BURNER, bioethanol()), "Droplets of bioethanol left");
					ctx.assertBlockProperty(waterBurner, BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING);
					assertAmount(ctx, FluidConstants.BUCKET, fluid(ctx, waterBurner, Fluids.WATER), "Droplets of water left");
				})
				.succeed();
	}

	/** How a player gets and fills one: a straw on a blaze burner, then a bucket. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 200)
	public void strawTurnsABlazeBurnerIntoALiquidOne(GameTestHelper ctx) {
		ctx.setBlock(BURNER, AllBlocks.BLAZE_BURNER.getDefaultState().setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SMOULDERING));
		Player player = ctx.makeMockPlayer(GameType.SURVIVAL);
		script(ctx)
				.idle(5)
				.then(() -> {
					player.setItemInHand(InteractionHand.MAIN_HAND, CAItems.STRAW.asStack());
					BlockPos absolute = ctx.absolutePos(BURNER);
					BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);
					InteractionResult result = UseBlockCallback.EVENT.invoker().interact(player, ctx.getLevel(), InteractionHand.MAIN_HAND, hit);
					ctx.assertTrue(result.consumesAction(), "Using a straw on a blaze burner returned " + result);
					ctx.assertBlockPresent(CABlocks.LIQUID_BLAZE_BURNER.get(), BURNER);
					ctx.assertTrue(player.getMainHandItem().isEmpty(), "The straw was not used up");

					player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(bioethanol().getBucket()));
					ctx.useBlock(BURNER, player);
					assertAmount(ctx, FluidConstants.BUCKET, fluid(ctx, BURNER, bioethanol()), "Droplets from a bucket of bioethanol");
					ctx.assertTrue(player.getInventory().countItem(Items.BUCKET) == 1, "The player did not get the empty bucket back");
				})
				.until(() -> ctx.assertBlockProperty(BURNER, BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SEETHING))
				.succeed();
	}
}
