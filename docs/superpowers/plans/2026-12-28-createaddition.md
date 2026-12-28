# Create Crafts & Additions Refabricated Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Port MRH0's 1.7.2 release to the local Fabric 1.21.1 ecosystem and verify two-way IF energy interoperability.

**Architecture:** Keep `com.mrh0.createaddition` and the existing registry names. Fabric manages initialization, networking and callbacks. Graft maps the addon's FE interfaces onto Team Reborn Energy, while Create Refabricated provides kinetic networks, Ponder and rendering.

**Tech Stack:** Java 21, Loom 1.17.19, Gradle 9.5, Fabric API 0.116.19, JUnit 5 and Fabric server tests.

**Spec:** [Approved full port design](../specs/2026-12-28-createaddition-design.md)

## Global Constraints

- Minecraft 1.21.1, Create Refabricated 6.0.0.0, Graft 1.0.0 and Team Reborn Energy 4.1.0. IF, JEI and CC:Tweaked remain optional.
- Preserve 1.7.2 gameplay, IDs, configuration, MIT notices and license provenance. No edits to sibling repositories.
- Work on `port/fabric/1.21.1`. Verify the branch before committing each tested change. No push.

## Review Focus

1. A full IF machine or aborted transfer leaves the supplier's balance intact.
2. Connector endpoints can unload and return without duplicating a wire or energy.
3. Expanding or splitting an accumulator conserves the stored charge within remaining capacity.
4. A blocked rolling mill retains its input.
5. A dedicated server without optional mods resolves no client-only classes.

---

All Java paths below are relative to `src/main/java/com/mrh0/createaddition/`. Take the 1.7.2 source snapshot from `1c81fab9aaaf157c58e16ad0acbe95c8523cd4e4`. The Fabric 26.2 fork is a reference for behavior. Keep the 1.21.1 APIs.

### Task 1: Fabric bootstrap and registration

Files: `build.gradle`, `settings.gradle`, `gradle.properties`, wrapper, `src/main/resources/fabric.mod.json`, `CreateAddition.java`, `CreateAdditionClient.java`, `config/`, `index/`, `mixin/`, `network/`, `event/`, `scripts/check_port.py`.

- [ ] Assert `metadata["id"] == "createaddition"` and `len(active_block_ids) == 20` against the stable inventory. Run `python3 scripts/check_port.py` and observe missing Fabric metadata.
- [ ] Set up Loom against the locally published Create artifact. Include the Graft library and its license/source details. Map `onInitialize()` and `onInitializeClient()` to common and client registrations, respectively. Port config, commands, packet codecs and handlers, registries and active mixins. Register `CACapabilities.register(RegisterCapabilitiesEvent)` once.
- [ ] Run `./gradlew compileJava` to identify remaining porting errors by subsystem. Re-run the metadata check and commit the bootstrap.

### Task 2: Energy and moving contraptions

Files: `energy/`, `blocks/{alternator,electric_motor,servo_motor,electric_pump,creative_energy,modular_accumulator,portable_energy_interface,connector,redstone_relay,digital_adapter}/`, `trains/`, `item/WireSpool.java`, `src/test/java/com/mrh0/createaddition/EnergyTest.java`.

- [ ] Pin `assertEquals(0, store.receiveEnergy(1, false))` at capacity, `assertEquals(5000, store.getEnergyStored())` after a simulated draw, and the same balance after an NBT round trip. Run `./gradlew test --tests '*EnergyTest'` before porting.
- [ ] Preserve `InternalEnergyStorage(int, int, int)` and upstream simulation semantics using Graft. Port sided lookups, stress, movement, attachments and graph ticks. Keep 75% alternator efficiency and 16,384 SU at 256 RPM; skip unloaded endpoints. Check connector and bank lifecycle against the reference.
- [ ] Run the energy tests, then verify `afterSplit + retained == beforeSplit` and `wireCountAfterReload == wireCountBefore` in the server fixture from Task 4. Commit after verification.

### Task 3: Processing, client and resources

Files: remaining `blocks/`, `item/`, `recipe/`, `effect/`, `compat/`, `rendering/`, `ponder/`, `sound/`, `src/{main,generated}/resources/`, `scripts/check_port.py`.

- [ ] Check `assert not unresolved_recipe_conditions` and `assert not missing_model_dependencies` in the port check. Run it on the unconverted data to see the incompatible resources.
- [ ] Register rolling, charging and liquid burning through `CARecipes.register()`. Convert tags, fluid units, data conditions and item automation. Retain the output of the upstream data generators. Port rendering, screen overlays, sound, particles, scenes, tooltips, optional JEI recipes and CC peripherals. Supply original or runtime-referenced replacements for restricted artwork.
- [ ] Run the resource check and `./gradlew build`. Verify `inputAfterBlockedTick == inputBefore` on the server. Commit the tested processing and client work.

### Task 4: Production verification and packaging

Files: `src/gametest/`, `build.gradle`, `README.md`, `DIFFERENCES.md`, `NOTICE`, `LICENSE`.

- [ ] Add failing server checks for `chamberAfter > chamberBefore`, `motor.getSpeed() != 0` with an IF generator, `amountAfterAbort == amountBefore`, and the three lifecycle/processing cases above. Verify the tests run against the intended blocks.
- [ ] Run Fabric server tests with and without IF. Verify absent optional integrations do not trigger classloading failures. Correct root causes and repeat until the checks pass or document a concrete blocker.
- [ ] Launch the client and inspect resource loading. Run `./gradlew build`, `python3 scripts/check_port.py` and `unzip -t` on the remapped jar. Record the results, differences, upstream credits, install requirements and a working power hookup. Commit tests and documentation.
