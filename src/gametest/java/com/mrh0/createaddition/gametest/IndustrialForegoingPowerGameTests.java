package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.index.CABlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;

import static com.mrh0.createaddition.gametest.TestSupport.assertAmount;
import static com.mrh0.createaddition.gametest.TestSupport.assertSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.creativeMotor;
import static com.mrh0.createaddition.gametest.TestSupport.energy;
import static com.mrh0.createaddition.gametest.TestSupport.insert;
import static com.mrh0.createaddition.gametest.TestSupport.script;
import static com.mrh0.createaddition.gametest.TestSupport.setMotorSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.shaft;
import static com.mrh0.createaddition.gametest.TestSupport.stored;

/**
 * GameTests can't be skipped, and passing without Industrial Foregoing would claim something that was never checked.
 * Without it these tests are registered as optional and fail with a message: the report file then lists them as
 * {@code skipped} and the server still exits successfully. With it they are required like all others.
 */
public class IndustrialForegoingPowerGameTests {
	private static final String INDUSTRIAL_FOREGOING = "industrialforegoing";

	@GameTestGenerator
	public Collection<TestFunction> industrialForegoingTests() {
		return List.of(
				test("generatorDrivesAMotorThroughConnectors", IndustrialForegoingPowerGameTests::generatorDrivesAMotorThroughConnectors),
				test("alternatorFillsADissolutionChamber", IndustrialForegoingPowerGameTests::alternatorFillsADissolutionChamber));
	}

	private static TestFunction test(String name, Consumer<GameTestHelper> test) {
		boolean installed = FabricLoader.getInstance().isModLoaded(INDUSTRIAL_FOREGOING);
		Consumer<GameTestHelper> skip = ctx -> {
			CreateAddition.LOGGER.warn("SKIPPED {}: Industrial Foregoing is not installed", name);
			ctx.fail("SKIPPED: Industrial Foregoing is not installed");
		};
		return new TestFunction("defaultBatch", "createaddition-gametest:industrialforegoingpowergametests." + name.toLowerCase(java.util.Locale.ROOT),
				FabricGameTest.EMPTY_STRUCTURE, 600, 0, installed, installed ? test : skip);
	}

	private static Block machine(String name) {
		return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(INDUSTRIAL_FOREGOING, name))
				.orElseThrow(() -> new IllegalStateException("Industrial Foregoing has no block " + name));
	}

	private static void generatorDrivesAMotorThroughConnectors(GameTestHelper ctx) {
		// The positions WireGameTests.placeConnectors attaches its connectors to.
		BlockPos generator = new BlockPos(1, 1, 2);
		BlockPos motor = new BlockPos(6, 1, 2);
		BlockPos shaft = new BlockPos(7, 1, 2);
		ctx.setBlock(generator, machine("pitiful_generator"));
		ctx.setBlock(motor, CABlocks.ELECTRIC_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		ctx.setBlock(shaft, shaft(Direction.Axis.X));
		WireGameTests.placeConnectors(ctx);
		script(ctx)
				.idle(5)
				.then(() -> {
					// 8 RPM needs 15 FE/t, half of what the generator makes, so the motor has to keep running.
					setMotorSpeed(ctx, motor, 8);
					insertFuel(ctx, generator);
				})
				.until(() -> ctx.assertTrue(stored(ctx, generator) >= 300, "The generator made only " + stored(ctx, generator) + " FE"))
				.then(() -> {
					assertAmount(ctx, 0, stored(ctx, motor), "FE in the motor before it is wired up");
					assertSpeed(ctx, shaft, 0);
					WireGameTests.connect(ctx);
				})
				.until(() -> assertSpeed(ctx, shaft, 8))
				// The motor's own buffer can hold more than this uses, so also check that it isn't being emptied.
				.idle(100)
				.then(() -> {
					assertSpeed(ctx, shaft, 8);
					ctx.assertTrue(stored(ctx, motor) >= 300, "The motor uses more than arrives: " + stored(ctx, motor) + " FE left");
				})
				.succeed();
	}

	private static void insertFuel(GameTestHelper ctx, BlockPos generator) {
		for (Direction side : Direction.values()) {
			Storage<ItemVariant> storage = ItemStorage.SIDED.find(ctx.getLevel(), ctx.absolutePos(generator), side);
			if (storage != null && insert(storage, Items.COAL, 4) == 4) return;
		}
		ctx.fail("The generator takes no coal from any side");
	}

	private static void alternatorFillsADissolutionChamber(GameTestHelper ctx) {
		BlockPos motor = new BlockPos(1, 1, 2);
		BlockPos alternator = new BlockPos(3, 1, 2);
		BlockPos chamber = new BlockPos(4, 1, 2);
		ctx.setBlock(chamber, machine("dissolution_chamber"));
		ctx.setBlock(new BlockPos(2, 1, 2), shaft(Direction.Axis.X));
		ctx.setBlock(alternator, CABlocks.ALTERNATOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
		script(ctx)
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 0, stored(ctx, chamber), "FE in the chamber before the alternator turns");
					ctx.setBlock(motor, creativeMotor(Direction.EAST));
				})
				.idle(2)
				.then(() -> setMotorSpeed(ctx, motor, 256))
				.until(() -> {
					long capacity = energy(ctx, chamber).getCapacity();
					ctx.assertTrue(capacity > 0, "The chamber has no energy buffer");
					assertAmount(ctx, capacity, stored(ctx, chamber), "FE in the chamber");
				})
				.succeed();
	}
}
