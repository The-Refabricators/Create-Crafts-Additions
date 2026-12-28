package com.mrh0.createaddition.gametest;

import com.mrh0.createaddition.gametest.TestSupport.Meter;
import com.mrh0.createaddition.index.CABlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.mrh0.createaddition.gametest.TestSupport.assertAmount;
import static com.mrh0.createaddition.gametest.TestSupport.assertSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.charge;
import static com.mrh0.createaddition.gametest.TestSupport.creativeMotor;
import static com.mrh0.createaddition.gametest.TestSupport.drain;
import static com.mrh0.createaddition.gametest.TestSupport.energy;
import static com.mrh0.createaddition.gametest.TestSupport.extract;
import static com.mrh0.createaddition.gametest.TestSupport.script;
import static com.mrh0.createaddition.gametest.TestSupport.setMotorSpeed;
import static com.mrh0.createaddition.gametest.TestSupport.shaft;
import static com.mrh0.createaddition.gametest.TestSupport.speed;
import static com.mrh0.createaddition.gametest.TestSupport.stored;

/** The expected rates are the documented defaults: 480 FE/t at 256 RPM for a motor, 75% of that from an alternator. */
public class KineticEnergyGameTests implements FabricGameTest {
	private static final BlockPos MOTOR = new BlockPos(1, 2, 3);
	private static final BlockPos SHAFT = new BlockPos(2, 2, 3);
	private static final BlockPos THIRD = new BlockPos(3, 2, 3);
	private static final BlockPos FOURTH = new BlockPos(4, 2, 3);

	private static BlockState electricMotor() {
		return CABlocks.ELECTRIC_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST);
	}

	private static BlockState alternator() {
		return CABlocks.ALTERNATOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void electricMotorTurnsAShaftAtTheSetSpeed(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, electricMotor());
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		ctx.setBlock(THIRD, shaft(Direction.Axis.X));
		Meter meter = new Meter(ctx, MOTOR);
		float[] forwards = new float[1];
		script(ctx)
				.idle(10)
				.then(() -> {
					assertSpeed(ctx, THIRD, 0);
					charge(ctx, MOTOR, 5000);
				})
				.until(() -> assertSpeed(ctx, THIRD, 32))
				.then(meter::start)
				.idle(20)
				.then(() -> {
					assertSpeed(ctx, THIRD, 32);
					assertAmount(ctx, 60 * meter.ticks(), -meter.gained(), "FE used at 32 RPM");
					setMotorSpeed(ctx, MOTOR, 128);
				})
				.until(() -> assertSpeed(ctx, THIRD, 128))
				.then(() -> {
					forwards[0] = speed(ctx, THIRD);
					meter.start();
				})
				.idle(5)
				.then(() -> {
					assertAmount(ctx, 240 * meter.ticks(), -meter.gained(), "FE used at 128 RPM");
					setMotorSpeed(ctx, MOTOR, -128);
				})
				.until(() -> ctx.assertTrue(speed(ctx, THIRD) == -forwards[0], "The shaft does not turn backwards at -128 RPM: " + speed(ctx, THIRD)))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void electricMotorStopsWithoutEnergyAndStartsAgain(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, electricMotor());
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		script(ctx)
				.idle(5)
				.then(() -> charge(ctx, MOTOR, 600))
				.until(() -> assertSpeed(ctx, SHAFT, 32))
				.until(() -> assertSpeed(ctx, SHAFT, 0))
				.then(() -> ctx.assertTrue(stored(ctx, MOTOR) < 60, "The motor stopped with " + stored(ctx, MOTOR) + " FE left"))
				.idle(20)
				.then(() -> {
					assertSpeed(ctx, SHAFT, 0);
					charge(ctx, MOTOR, 1000);
				})
				.until(() -> assertSpeed(ctx, SHAFT, 32))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void alternatorMakesEnergyFromRotation(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, creativeMotor(Direction.EAST));
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		ctx.setBlock(THIRD, alternator());
		Meter meter = new Meter(ctx, THIRD);
		script(ctx)
				.idle(5)
				.then(() -> setMotorSpeed(ctx, MOTOR, 64))
				.until(() -> assertSpeed(ctx, THIRD, 64))
				.then(() -> {
					drain(ctx, THIRD);
					meter.start();
				})
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 90 * meter.ticks(), meter.gained(), "FE made at 64 RPM");
					setMotorSpeed(ctx, MOTOR, 256);
				})
				.until(() -> assertSpeed(ctx, THIRD, 256))
				.then(() -> {
					drain(ctx, THIRD);
					meter.start();
				})
				.idle(10)
				.then(() -> assertAmount(ctx, 360 * meter.ticks(), meter.gained(), "FE made at 256 RPM"))
				.succeed();
	}

	/** Also shows that a motor can just drive one alternator: both are rated at the same stress. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void motorAndAlternatorTogetherLoseAQuarter(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, electricMotor());
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		ctx.setBlock(THIRD, alternator());
		Meter used = new Meter(ctx, MOTOR);
		Meter made = new Meter(ctx, THIRD);
		script(ctx)
				.idle(5)
				.then(() -> {
					setMotorSpeed(ctx, MOTOR, 64);
					charge(ctx, MOTOR, 5000);
				})
				.until(() -> assertSpeed(ctx, THIRD, 64))
				.then(() -> {
					drain(ctx, THIRD);
					used.start();
					made.start();
				})
				.idle(20)
				.then(() -> {
					assertSpeed(ctx, THIRD, 64);
					assertAmount(ctx, 120 * used.ticks(), -used.gained(), "FE used by the motor");
					assertAmount(ctx, -used.gained() * 3 / 4, made.gained(), "FE returned by the alternator");
				})
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 400)
	public void overstressedAlternatorsMakeNothing(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, electricMotor());
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		ctx.setBlock(THIRD, alternator());
		ctx.setBlock(FOURTH, alternator());
		Meter first = new Meter(ctx, THIRD);
		Meter second = new Meter(ctx, FOURTH);
		script(ctx)
				.idle(5)
				.then(() -> charge(ctx, MOTOR, 5000))
				.until(() -> {
					KineticBlockEntity motor = ctx.getBlockEntity(MOTOR);
					ctx.assertTrue(motor.isOverStressed(), "One motor drives two alternators without being overstressed");
				})
				.then(() -> {
					first.start();
					second.start();
				})
				.idle(20)
				.then(() -> {
					assertSpeed(ctx, THIRD, 0);
					assertSpeed(ctx, FOURTH, 0);
					assertAmount(ctx, 0, first.gained() + second.gained(), "FE made while overstressed");
					ctx.setBlock(FOURTH, Blocks.AIR);
				})
				.until(() -> assertSpeed(ctx, THIRD, 32))
				.then(first::start)
				.idle(10)
				.then(() -> assertAmount(ctx, 45 * first.ticks(), first.gained(), "FE made at 32 RPM once the load is gone"))
				.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE, timeoutTicks = 300)
	public void stoppedAlternatorKeepsItsEnergyButMakesNoMore(GameTestHelper ctx) {
		ctx.setBlock(MOTOR, creativeMotor(Direction.EAST));
		ctx.setBlock(SHAFT, shaft(Direction.Axis.X));
		ctx.setBlock(THIRD, alternator());
		Meter meter = new Meter(ctx, THIRD);
		script(ctx)
				.idle(5)
				.then(() -> setMotorSpeed(ctx, MOTOR, 64))
				.until(() -> ctx.assertTrue(stored(ctx, THIRD) >= 900, "The alternator made only " + stored(ctx, THIRD) + " FE"))
				.then(() -> ctx.setBlock(MOTOR, Blocks.AIR))
				.until(() -> assertSpeed(ctx, THIRD, 0))
				.then(meter::start)
				.idle(20)
				.then(() -> {
					assertAmount(ctx, 0, meter.gained(), "FE made while standing still");
					EnergyStorageGameTests.assertAbortAndCommit(ctx, THIRD, false, 500);
					long left = stored(ctx, THIRD);
					assertAmount(ctx, left, extract(energy(ctx, THIRD), Long.MAX_VALUE), "FE taken out of the stopped alternator");
					assertAmount(ctx, 0, stored(ctx, THIRD), "FE left in the emptied alternator");
				})
				.succeed();
	}
}
