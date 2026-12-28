package com.mrh0.createaddition.index;

import com.mrh0.createaddition.CreateAddition;

import com.tterrag.registrate.fabric.SimpleFlowableFluid;
import com.tterrag.registrate.util.entry.FluidEntry;
import dev.xhyrom.graft.extension.IFluidExtension;
import dev.xhyrom.graft.fluid.FluidType;
import dev.xhyrom.graft.registry.NeoForgeRegistries;
import net.minecraft.core.Registry;

public class CAFluids {
	static {
		CreateAddition.REGISTRATE.setCreativeTab(CreateAddition.MAIN_TAB);
	}

	public static FluidEntry<SimpleFlowableFluid.Flowing> SEED_OIL;
	public static FluidEntry<SimpleFlowableFluid.Flowing> BIOETHANOL;

	public static void register() {
		SEED_OIL = registerFluid("seed_oil", 2000, 1400);
		BIOETHANOL = registerFluid("bioethanol", 2500, 1600);
	}

	private static FluidEntry<SimpleFlowableFluid.Flowing> registerFluid(String name, int viscosity, int density) {
		// Create tags its fluids as water to get physics. These fluids burn, so they use a Graft fluid type instead:
		// entities swim and drown in them, but fire is not put out and lava does not turn into stone.
		// Graft also passes the name and viscosity on to Fabric's fluid attributes.
		FluidType type = Registry.register(NeoForgeRegistries.FLUID_TYPES, CreateAddition.asResource(name),
				new FluidType(FluidType.Properties.create()
						.descriptionId("fluid.createaddition." + name)
						.viscosity(viscosity)
						.density(density)));

		var builder = CreateAddition.REGISTRATE.fluid(name,
						CreateAddition.asResource("fluid/" + name + "_still"),
						CreateAddition.asResource("fluid/" + name + "_flow"),
						properties -> (SimpleFlowableFluid.Flowing) new TypedFlowing(properties, type))
				.fluidProperties(p -> p.levelDecreasePerBlock(2)
						.tickRate(15)
						.flowSpeed(6)
						.blastResistance(100f))
				.source(properties -> new TypedSource(properties, type));

		builder.bucket()
				.properties(p -> p.stacksTo(1))
				.register();
		return builder.register();
	}

	private static class TypedFlowing extends SimpleFlowableFluid.Flowing implements IFluidExtension {
		private final FluidType type;

		private TypedFlowing(Properties properties, FluidType type) {
			super(properties);
			this.type = type;
		}

		@Override
		public FluidType getFluidType() {
			return type;
		}
	}

	private static class TypedSource extends SimpleFlowableFluid.Source implements IFluidExtension {
		private final FluidType type;

		private TypedSource(Properties properties, FluidType type) {
			super(properties);
			this.type = type;
		}

		@Override
		public FluidType getFluidType() {
			return type;
		}
	}
}
