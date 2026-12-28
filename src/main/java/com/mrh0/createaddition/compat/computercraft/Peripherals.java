package com.mrh0.createaddition.compat.computercraft;

import com.mrh0.createaddition.blocks.digital_adapter.DigitalAdapterBlockEntity;
import com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlockEntity;
import com.mrh0.createaddition.blocks.portable_energy_interface.PortableEnergyInterfaceBlockEntity;
import com.mrh0.createaddition.blocks.redstone_relay.RedstoneRelayBlockEntity;

import com.mrh0.createaddition.blocks.electric_motor.ElectricMotorBlockEntity;
import com.mrh0.createaddition.index.CABlockEntities;
import dan200.computercraft.api.peripheral.PeripheralLookup;

public class Peripherals {
	public static void register() {
		var lookup = PeripheralLookup.get();
		lookup.registerForBlockEntity((be, side) -> createElectricMotorPeripheral(be), CABlockEntities.ELECTRIC_MOTOR.get());
		lookup.registerForBlockEntity((be, side) -> createPortableEnergyInterfacePeripheral(be), CABlockEntities.PORTABLE_ENERGY_INTERFACE.get());
		lookup.registerForBlockEntity((be, side) -> createModularAccumulatorPeripheral(be), CABlockEntities.MODULAR_ACCUMULATOR.get());
		lookup.registerForBlockEntity((be, side) -> createRedstoneRelayPeripheral(be), CABlockEntities.REDSTONE_RELAY.get());
		lookup.registerForBlockEntity((be, side) -> createDigitalAdapterPeripheral(be), CABlockEntities.DIGITAL_ADAPTER.get());
		lookup.registerForBlockEntity((be, side) -> new ServoMotorPeripheral(be), CABlockEntities.SERVO_MOTOR.get());
	}
	
	public static ElectricMotorPeripheral createElectricMotorPeripheral(ElectricMotorBlockEntity te) {
		return new ElectricMotorPeripheral("electric_motor", te);
	}

	public static PortableEnergyInterfacePeripheral createPortableEnergyInterfacePeripheral(PortableEnergyInterfaceBlockEntity te) {
		return new PortableEnergyInterfacePeripheral("portable_energy_interface", te);
	}

	public static ModularAccumulatorPeripheral createModularAccumulatorPeripheral(ModularAccumulatorBlockEntity te) {
		return new ModularAccumulatorPeripheral("modular_accumulator", te);
	}

	public static RedstoneRelayPeripheral createRedstoneRelayPeripheral(RedstoneRelayBlockEntity te) {
		return new RedstoneRelayPeripheral("redstone_relay", te);
	}

	public static DigitalAdapterPeripheral createDigitalAdapterPeripheral(DigitalAdapterBlockEntity te) {
		return new DigitalAdapterPeripheral("digital_adapter", te);
	}
}
