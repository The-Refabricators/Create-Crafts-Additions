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

	private static long burnedDroplets(String ingredient) {
		return parse(LiquidBurningRecipe.CODEC.codec(), "{\"burn_time\":10,\"ingredients\":[" + ingredient + "],\"results\":[]}")
				.getOrThrow().getFluidInput().getRequiredAmount();
	}

	@Test
	void rollingReadsBothOutputFormats() {
		// Shipped recipes use Create 6.0.10's flat id, Create 6.0.0's codec nests the stack under item.
		for (String output : new String[]{"{\"id\":\"minecraft:stick\",\"count\":2}", "{\"item\":{\"id\":\"minecraft:stick\"},\"count\":2}"}) {
			RollingRecipe recipe = parse(RollingRecipe.CODEC.codec(),
					"{\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[" + output + "]}").getOrThrow();
			assertEquals(Items.STICK, recipe.getResultStack().getItem());
			assertEquals(2, recipe.getResultStack().getCount());
		}
	}

	@Test
	void recipesWithoutInputOrOutputAreRejected() {
		assertTrue(parse(RollingRecipe.CODEC.codec(), "{\"ingredients\":[],\"results\":[{\"id\":\"minecraft:stick\"}]}").isError());
		assertTrue(parse(RollingRecipe.CODEC.codec(), "{\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[]}").isError());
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
	void sequencedAssemblyAcceptsCharging() {
		Codec<SequencedRecipe<?>> onlyCharging = CARecipes.withCharging(Codec.STRING.flatXmap(
				name -> DataResult.error(() -> "not a Create step"), step -> DataResult.error(() -> "not a Create step")));
		SequencedRecipe<?> step = parse(onlyCharging, "{\"type\":\"createaddition:charging\",\"energy\":4000,\"max_charge_rate\":200,"
				+ "\"ingredients\":[{\"item\":\"minecraft:iron_ingot\"}],\"results\":[{\"id\":\"minecraft:stick\"}]}").getOrThrow();
		assertEquals(4000, assertInstanceOf(ChargingRecipe.class, step.getRecipe()).getEnergy());

		JsonElement written = onlyCharging.encodeStart(JsonOps.INSTANCE, step).getOrThrow();
		assertEquals("createaddition:charging", written.getAsJsonObject().get("type").getAsString());
		assertTrue(parse(onlyCharging, "{\"type\":\"create:pressing\"}").isError());
	}
}
