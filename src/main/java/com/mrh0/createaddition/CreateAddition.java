package com.mrh0.createaddition;

import com.mrh0.createaddition.blocks.modular_accumulator.ModularAccumulatorBlock;
import com.mrh0.createaddition.commands.CCApiCommand;
import com.mrh0.createaddition.commands.WireGraphCommand;
import com.mrh0.createaddition.config.CommonConfig;
import com.mrh0.createaddition.event.GameEvents;
import com.mrh0.createaddition.index.*;
import com.mrh0.createaddition.network.CAPackets;
import com.mrh0.createaddition.trains.schedule.CASchedule;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.xhyrom.graft.capability.RegisterCapabilitiesEvent;
import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import net.createmod.catnip.lang.FontHelper;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.fml.config.ModConfig;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Set;

public class CreateAddition implements ModInitializer {
    public static final Logger LOGGER = LogManager.getLogger();

    public static final String MODID = "createaddition";

    public static final boolean CC_ACTIVE = FabricLoader.getInstance().isModLoaded("computercraft");

    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(CreateAddition.MODID)
            .defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
            .setTooltipModifierFactory(item ->
                    new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(item)))
            );

    public static final ResourceKey<CreativeModeTab> MAIN_TAB = ResourceKey.create(Registries.CREATIVE_MODE_TAB, asResource(MODID));

    @Override
    public void onInitialize() {
        // Block and item properties read the config, so it has to be loaded before them.
        NeoForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, CommonConfig.COMMON_CONFIG);

        CABlocks.register();
        CABlockEntities.register();
        CAItems.register();
        CAFluids.register();
        CADisplaySources.register();
        REGISTRATE.register();

        CAEffects.register();
        CARecipes.register();
        CASounds.register();
        CASchedule.register();
        CADamageTypes.register();
        CAArmInteractions.register();
        CACapabilities.register(new RegisterCapabilitiesEvent());
        registerCreativeTab();
        registerCreateBehaviours();

        CAPackets.register();
        GameEvents.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
            CCApiCommand.register(dispatcher);
            WireGraphCommand.register(dispatcher);
        });

        LOGGER.info("Create Crafts & Additions Initialized!");
    }

    private static void registerCreativeTab() {
        Set<Item> searchOnly = Set.of(CAItems.CAKE_BASE.get(), CAItems.CAKE_BASE_BAKED.get(), CAItems.BIOMASS.get());
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, MAIN_TAB, FabricItemGroup.builder()
                .icon(() -> CABlocks.ELECTRIC_MOTOR.asStack())
                .title(Component.translatable("itemGroup.createaddition.main"))
                .displayItems((parameters, output) -> REGISTRATE.getAll(Registries.ITEM).forEach(entry -> output.accept(entry.get(),
                        searchOnly.contains(entry.get())
                                ? CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY
                                : CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS)))
                .build());
    }

    private static void registerCreateBehaviours() {
        BoilerHeater.REGISTRY.register(CABlocks.LIQUID_BLAZE_BURNER.get(), (level, pos, state) -> {
            BlazeBurnerBlock.HeatLevel value = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
            if (value == BlazeBurnerBlock.HeatLevel.NONE) return BoilerHeater.NO_HEAT;
            if (value == BlazeBurnerBlock.HeatLevel.SEETHING) return 2;
            if (value.isAtLeast(BlazeBurnerBlock.HeatLevel.FADING)) return 1;
            return BoilerHeater.PASSIVE_HEAT;
        });

        BlockMovementChecks.registerAttachedCheck((state, level, pos, direction) -> {
            if (!(state.getBlock() instanceof ModularAccumulatorBlock)) return BlockMovementChecks.CheckResult.PASS;
            return ConnectivityHandler.isConnected(level, pos, pos.relative(direction))
                    ? BlockMovementChecks.CheckResult.SUCCESS
                    : BlockMovementChecks.CheckResult.FAIL;
        });
    }

    public static ResourceLocation asResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
