package com.mrh0.createaddition.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mrh0.createaddition.index.CARecipes;
import com.mrh0.createaddition.recipe.charging.ChargingRecipe;
import com.mrh0.createaddition.recipe.liquid_burning.LiquidBurningRecipe;
import com.mrh0.createaddition.recipe.rolling.RollingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RecipeCodecTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static <T> DataResult<T> parse(Codec<T> codec, String json) {
		JsonElement element = JsonParser.parseString(json);
		return codec.parse(JsonOps.INSTANCE, element);
	}

	private static Codec<RollingRecipe> rollingCodec() {
		return CARecipes.ROLLING.serializer().codec().codec();
	}

	private static Codec<ChargingRecipe> chargingCodec() {
		return CARecipes.CHARGING.serializer().codec().codec();
	}

	private static Codec<LiquidBurningRecipe> burningCodec() {
		return CARecipes.LIQUID_BURNING.serializer().codec().codec();
	}

	private static long burnedDroplets(String ingredient) {
		return parse(burningCodec(), "{\"burn_time\":10,\"ingredients\":[" + ingredient + "],\"results\":[]}")
				.getOrThrow().getFluidInput().getRequiredAmount();
	}

	@Test
	void rollingReadsBothOutputFormats() {
		// Shipped recipes use Create 6.0.10's flat id, Create 6.0.0's codec nests the stack under item.
		for (String output : new String[]{"{\"id\":\"minecraft:stick\",\"count\":2}", "{\"item\":{\"id\":\"minecraft:stick\"},\"count\":2}"}) {
			RollingRecipe recipe = parse(rollingCodec(),
					"{\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[" + output + "]}").getOrThrow();
			assertEquals(Items.STICK, recipe.getResultStack().getItem());
			assertEquals(2, recipe.getResultStack().getCount());
		}
	}

	@Test
	void recipesWithoutInputOrOutputAreRejected() {
		assertTrue(parse(rollingCodec(), "{\"ingredients\":[],\"results\":[{\"id\":\"minecraft:stick\"}]}").isError());
		assertTrue(parse(rollingCodec(), "{\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[]}").isError());
	}

	@Test
	void originalFluidAmountsAreMillibuckets() {
		assertEquals(81000, burnedDroplets("{\"type\":\"neoforge:tag\",\"tag\":\"c:biofuel\",\"amount\":1000}"));
		assertEquals(40500, burnedDroplets("{\"tag\":\"c:biofuel\",\"amount\":500}"));
		assertEquals(81000, burnedDroplets("{\"fluid\":\"minecraft:lava\",\"amount\":1000}"));
	}

	@Test
	void createFluidAmountsAreDroplets() {
		assertEquals(81000, burnedDroplets("{\"type\":\"fluid_tag\",\"fluid_tag\":\"c:biofuel\",\"amount\":81000}"));
		assertEquals(81000, burnedDroplets("{\"type\":\"fluid_stack\",\"fluid\":\"minecraft:lava\",\"amount\":81000}"));
	}

	@Test
	void chargingWorksAsSequencedAssemblyStep() {
		ChargingRecipe recipe = parse(chargingCodec(), "{\"energy\":4000,\"max_charge_rate\":200,"
				+ "\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[{\"id\":\"minecraft:stick\"}]}").getOrThrow();
		assertEquals(4000, recipe.getEnergy());
		assertEquals(200, recipe.getMaxChargeRate());
		assertEquals(Items.STICK, recipe.getResultStack().getItem());
		assertInstanceOf(IAssemblyRecipe.class, recipe);

		SequencedRecipe<ChargingRecipe> step = new SequencedRecipe<>(recipe);
		assertEquals(recipe, step.getRecipe());

		JsonElement written = chargingCodec().encodeStart(JsonOps.INSTANCE, recipe).getOrThrow();
		assertEquals(4000, written.getAsJsonObject().get("energy").getAsInt());
		assertEquals("minecraft:stick", written.getAsJsonObject().getAsJsonArray("results").get(0)
				.getAsJsonObject().get("id").getAsString());
	}
}
