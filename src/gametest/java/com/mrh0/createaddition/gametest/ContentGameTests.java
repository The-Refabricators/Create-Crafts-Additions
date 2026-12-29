package com.mrh0.createaddition.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.mrh0.createaddition.CreateAddition;
import com.mrh0.createaddition.config.CommonConfig;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class ContentGameTests implements FabricGameTest {
	private static final List<String> BLOCKS_WITH_ENTITY = List.of("electric_motor", "electric_pump", "servo_motor", "alternator",
			"rolling_mill", "creative_energy", "connector", "small_light_connector", "large_connector", "redstone_relay", "tesla_coil",
			"modular_accumulator", "liquid_blaze_burner", "portable_energy_interface", "digital_adapter");
	private static final List<String> SIMPLE_BLOCKS = List.of("chocolate_cake", "honey_cake", "barbed_wire", "biomass_pellet_block", "electrum_block");
	private static final List<String> ITEMS = List.of("capacitor", "diamond_grit", "diamond_grit_sandpaper", "biomass", "biomass_pellet",
			"electrum_amulet", "electrum_ingot", "electrum_nugget", "electrum_sheet", "zinc_sheet", "copper_wire", "iron_wire", "gold_wire",
			"electrum_wire", "spool", "copper_spool", "gold_spool", "electrum_spool", "festive_spool", "copper_rod", "iron_rod", "gold_rod",
			"electrum_rod", "brass_rod", "cake_base", "cake_base_baked", "straw", "seed_oil_bucket", "bioethanol_bucket");

	private static List<String> allBlocks() {
		List<String> blocks = new ArrayList<>(BLOCKS_WITH_ENTITY);
		blocks.addAll(SIMPLE_BLOCKS);
		return blocks;
	}

	private static Block block(GameTestHelper ctx, String name) {
		return BuiltInRegistries.BLOCK.getOptional(CreateAddition.asResource(name))
				.orElseThrow(() -> new IllegalStateException("Block createaddition:" + name + " is not registered"));
	}

	private static Item item(String id) {
		return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id))
				.orElseThrow(() -> new IllegalStateException("Item " + id + " is not registered"));
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void everyBlockCanBePlacedAndTicks(GameTestHelper ctx) {
		List<String> blocks = allBlocks();
		assertAmount(ctx, blocks.size());
		// Every second position on two floors, so no machine touches another one.
		for (int i = 0; i < blocks.size(); i++) {
			BlockPos pos = gridPos(i);
			ctx.setBlock(pos.below(), Blocks.STONE);
			ctx.setBlock(pos, block(ctx, blocks.get(i)));
		}
		TestSupport.script(ctx).idle(20).then(() -> {
			for (int i = 0; i < blocks.size(); i++) {
				String name = blocks.get(i);
				BlockPos pos = gridPos(i);
				ctx.assertBlockPresent(block(ctx, name), pos);
				if (!BLOCKS_WITH_ENTITY.contains(name)) continue;
				BlockEntity be = ctx.getBlockEntity(pos);
				ResourceLocation type = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType());
				ctx.assertTrue(CreateAddition.asResource(name).equals(type), name + " has block entity " + type);
				ctx.assertFalse(be.isRemoved(), "The block entity of " + name + " was removed");
			}
		}).succeed();
	}

	private static void assertAmount(GameTestHelper ctx, int blocks) {
		TestSupport.assertAmount(ctx, 20, blocks, "Blocks under test");
	}

	private static BlockPos gridPos(int index) {
		return new BlockPos(index % 4 * 2, index / 16 * 3 + 1, index / 4 % 4 * 2);
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void everyItemIsRegistered(GameTestHelper ctx) {
		Set<String> missing = new TreeSet<>();
		List<String> expected = new ArrayList<>(ITEMS);
		expected.addAll(allBlocks());
		// Has no item of its own: a blaze burner turns into it when a straw is used on it.
		expected.remove("liquid_blaze_burner");
		for (String name : expected)
			if (!BuiltInRegistries.ITEM.containsKey(CreateAddition.asResource(name))) missing.add(name);
		ctx.assertTrue(missing.isEmpty(), "Items are not registered: " + missing);
		for (String name : List.of("seed_oil", "bioethanol")) {
			ResourceLocation still = CreateAddition.asResource(name);
			ResourceLocation flowing = CreateAddition.asResource("flowing_" + name);
			ctx.assertTrue(BuiltInRegistries.FLUID.containsKey(still) && BuiltInRegistries.FLUID.containsKey(flowing),
					"Fluid " + still + " is not registered with its flowing form");
			ctx.assertTrue(BuiltInRegistries.ITEM.containsKey(CreateAddition.asResource(name + "_bucket")), "Fluid " + still + " has no bucket item");
		}
		ItemStack sandpaper = new ItemStack(item("createaddition:diamond_grit_sandpaper"));
		ctx.assertTrue(sandpaper.getMaxDamage() == CommonConfig.DIAMOND_GRIT_SANDPAPER_USES.get(),
				"Diamond grit sandpaper has " + sandpaper.getMaxDamage() + " uses instead of " + CommonConfig.DIAMOND_GRIT_SANDPAPER_USES.get());
		ItemStack capacitor = CAItems.CAPACITOR.asStack();
		ctx.assertTrue(capacitor.getMaxStackSize() == 16, "An empty capacitor stacks to " + capacitor.getMaxStackSize());
		com.mrh0.createaddition.item.CapacitorItem.setEnergy(capacitor, 100);
		ctx.assertTrue(capacitor.getMaxStackSize() == 1, "A charged capacitor stacks to " + capacitor.getMaxStackSize());
		com.mrh0.createaddition.item.CapacitorItem.setEnergy(capacitor, 0);
		ctx.assertTrue(capacitor.getMaxStackSize() == 16, "A drained capacitor stacks to " + capacitor.getMaxStackSize());
		ctx.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void brokenBlocksDropWhatTheyShould(GameTestHelper ctx) {
		BlockPos pos = new BlockPos(1, 1, 1);
		ItemStack pickaxe = new ItemStack(Items.IRON_PICKAXE);
		for (String name : allBlocks()) {
			BlockState state = block(ctx, name).defaultBlockState();
			List<Item> drops = Block.getDrops(state, ctx.getLevel(), ctx.absolutePos(pos), null, null, pickaxe).stream().map(ItemStack::getItem).toList();
			List<Item> expected = switch (name) {
				case "chocolate_cake", "honey_cake" -> List.of();
				case "liquid_blaze_burner" -> List.of(item("create:blaze_burner"), item("createaddition:straw"));
				default -> List.of(item("createaddition:" + name));
			};
			ctx.assertTrue(drops.equals(expected), name + " drops " + drops + " instead of " + expected);
			if (state.requiresCorrectToolForDrops())
				ctx.assertTrue(pickaxe.isCorrectToolForDrops(state), "An iron pickaxe does not harvest " + name);
		}
		ctx.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void ownRecipeTypesAreLoaded(GameTestHelper ctx) {
		for (String type : List.of("rolling", "charging", "liquid_burning")) {
			RecipeType<?> recipeType = BuiltInRegistries.RECIPE_TYPE.getOptional(CreateAddition.asResource(type)).orElse(null);
			ctx.assertTrue(recipeType != null, "Recipe type " + type + " is not registered");
			long loaded = ctx.getLevel().getRecipeManager().getRecipes().stream().filter(recipe -> recipe.value().getType() == recipeType).count();
			ctx.assertTrue(loaded > 0, "No " + type + " recipes are loaded");
		}
		assertResult(ctx, "rolling/iron_ingot", "createaddition:iron_rod", 2);
		assertResult(ctx, "rolling/copper_plate", "createaddition:copper_wire", 2);
		assertResult(ctx, "charging/electrify_gold_ingot", "createaddition:electrum_ingot", 1);
		assertResult(ctx, "charging/deoxidize_minecraft_oxidized_copper", "minecraft:weathered_copper", 1);
		assertLoaded(ctx, "liquid_burning/biofuel");
		assertLoaded(ctx, "liquid_burning/lava");
		ctx.succeed();
	}

	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void keyBlocksCanBeCrafted(GameTestHelper ctx) {
		assertResult(ctx, "crafting/rolling_mill", "createaddition:rolling_mill", 1);
		assertResult(ctx, "crafting/modular_accumulator", "createaddition:modular_accumulator", 1);
		assertResult(ctx, "crafting/capacitor_1", "createaddition:capacitor", 1);
		assertResult(ctx, "mechanical_crafting/electric_motor", "createaddition:electric_motor", 1);
		assertResult(ctx, "mechanical_crafting/alternator", "createaddition:alternator", 1);
		assertResult(ctx, "mechanical_crafting/tesla_coil", "createaddition:tesla_coil", 1);
		assertLoaded(ctx, "mixing/bioethanol");

		// Through the crafting grid, which also needs the shipped item tags.
		CraftingInput grid = CraftingInput.of(3, 1, List.of(CAItems.COPPER_ROD.asStack(), AllItems.ANDESITE_ALLOY.asStack(), new ItemStack(Items.SLIME_BALL)));
		ItemStack crafted = ctx.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, ctx.getLevel())
				.map(recipe -> recipe.value().assemble(grid, ctx.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		ctx.assertTrue(crafted.is(CABlocks.SMALL_CONNECTOR.asItem()) && crafted.getCount() == 3, "Copper rod, andesite alloy and slime ball craft " + crafted);

		ItemStack sheet = AllItems.IRON_SHEET.asStack();
		ItemStack shaft = AllBlocks.SHAFT.asStack();
		ItemStack alloy = AllItems.ANDESITE_ALLOY.asStack();
		CraftingInput mill = CraftingInput.of(3, 3, List.of(sheet, shaft, sheet, alloy, shaft, alloy, alloy, AllBlocks.ANDESITE_CASING.asStack(), alloy));
		ItemStack craftedMill = ctx.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, mill, ctx.getLevel())
				.map(recipe -> recipe.value().assemble(mill, ctx.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
		ctx.assertTrue(craftedMill.is(CABlocks.ROLLING_MILL.asItem()), "The rolling mill pattern crafts " + craftedMill);
		ctx.succeed();
	}

	/** Create 6.0.10 reads assembly steps with its generic recipe codec, so charging must round-trip there. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void chargingIsReadableAsSequencedAssemblyStep(GameTestHelper ctx) {
		String json = "{\"type\":\"createaddition:charging\",\"energy\":4000,\"max_charge_rate\":200,"
				+ "\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[{\"id\":\"minecraft:stick\"}]}";
		SequencedRecipe<?> step = SequencedRecipe.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow();
		ctx.assertTrue(step.getRecipe() instanceof ChargingRecipe, "The step is not a charging recipe: " + step.getRecipe());
		ctx.assertTrue(((ChargingRecipe) step.getRecipe()).getEnergy() == 4000, "The step lost its energy cost");
		JsonElement written = SequencedRecipe.CODEC.encodeStart(JsonOps.INSTANCE, step).getOrThrow();
		ctx.assertTrue("createaddition:charging".equals(written.getAsJsonObject().get("type").getAsString()),
				"The step was written as " + written);
		ctx.succeed();
	}

	/** A recipe that fails to parse only logs an error, so compare what the mod ships with what the server loaded. */
	@GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
	public void everyShippedRecipeLoads(GameTestHelper ctx) throws IOException {
		RecipeManager recipes = ctx.getLevel().getRecipeManager();
		Map<ResourceLocation, Resource> shipped = ctx.getLevel().getServer().getResourceManager().listResources("recipe",
				path -> path.getNamespace().equals(CreateAddition.MODID) && path.getPath().endsWith(".json"));
		int unconditional = 0;
		Set<String> missing = new TreeSet<>();
		Set<String> neoForgeConditions = new TreeSet<>();
		for (Map.Entry<ResourceLocation, Resource> entry : shipped.entrySet()) {
			String path = entry.getKey().getPath();
			String name = path.substring("recipe/".length(), path.length() - ".json".length());
			JsonObject json;
			try (Reader reader = entry.getValue().openAsReader()) {
				json = JsonParser.parseReader(reader).getAsJsonObject();
			}
			if (json.has("fabric:load_conditions")) continue;
			if (json.has("neoforge:conditions")) {
				neoForgeConditions.add(name);
				continue;
			}
			unconditional++;
			if (recipes.byKey(CreateAddition.asResource(name)).isEmpty()) missing.add(name);
		}
		ctx.assertTrue(unconditional > 0, "Found no shipped recipes");
		ctx.assertTrue(missing.isEmpty(), missing.size() + " of " + unconditional + " shipped recipes did not load: " + missing);
		ctx.assertTrue(neoForgeConditions.isEmpty(), "Fabric ignores the conditions of " + neoForgeConditions);
		ctx.succeed();
	}

	private static RecipeHolder<?> assertLoaded(GameTestHelper ctx, String name) {
		RecipeHolder<?> recipe = ctx.getLevel().getRecipeManager().byKey(CreateAddition.asResource(name)).orElse(null);
		ctx.assertTrue(recipe != null, "Recipe createaddition:" + name + " is not loaded");
		return recipe;
	}

	private static void assertResult(GameTestHelper ctx, String name, String item, int count) {
		ItemStack result = assertLoaded(ctx, name).value().getResultItem(ctx.getLevel().registryAccess());
		ctx.assertTrue(result.is(item(item)) && result.getCount() == count, "Recipe " + name + " makes " + result + " instead of " + count + " " + item);
	}
}
