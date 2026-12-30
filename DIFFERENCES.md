# Differences from upstream 1.7.2

This port keeps the gameplay of Create Crafts & Additions 1.7.2 for Create
6.0.10 on NeoForge, but moves it to Fabric 1.21.1 and Create Refabricated with
Create 6.0.10 support. The differences below are intentional or are consequences
of the target platform.

## Platform and dependencies

* Fabric Loader, Fabric API and Fabric Transfer instead of NeoForge capabilities.
  Energy, fluids and items use the shared Graft 1.0.0 compatibility layer
  ([The-Refabricators/Graft](https://github.com/The-Refabricators/Graft), git
  submodule at `graft/`, bundled into the jar) and Team Reborn Energy 4.1.0
  (1 E = 1 FE). Source builds need the submodule checked out
  (`git clone --recurse-submodules` or `git submodule update --init --recursive`).
* Configuration uses Forge Config API Port. Defaults are unchanged (alternator
  efficiency 0.75, 480 FE/t at 256 RPM, 16,384 SU, 5,000 FE machine buffers,
  2,000,000 FE per accumulator block, and so on).
* Gradle 9.5, Fabric Loom 1.17.19, Java 21. The Sable and Simulated integrations
  are gone (both are NeoForge-only): there is no Sable sub-level wire rendering
  or wiring, and no Simulated contraption energy support.
* Build-time data generation is removed. The generated data packs and tags are
  shipped in `src/generated/resources` and converted for Fabric; only the tag
  constants in `CATagRegister` remain for runtime code. There is no `/reload`
  data generator or `--datagen` run configuration.
* Loom's dependency interface injection is disabled because Porting Lib and Graft
  inject clashing defaults; all energy/fluid/item lookups are explicit.

## Energy and persistence

* Neighbour energy storages are looked up on every use instead of through
  NeoForge's `BlockCapabilityCache`; there is no cache to invalidate and
  unloaded chunks are never force-loaded. `EnergyAccess.neighbour` in
  `energy/` is the common helper.
* Energy that a receiver refuses is never lost. Alternators, accumulators and
  connectors only subtract what the target actually accepted; pulled network
  energy that was not accepted is refunded to the wire network's buffer.
* The accumulator energy-loss fixes from upstream commit `a9389973de`
  (after 1.7.2) are included: splitting or growing a multiblock keeps its
  stored energy, and a full accumulator broken apart leaves the energy that
  still fits in the remaining blocks.
* Stored energy is saved with the block entity. Upstream 1.7.2 only wrote it
  through `writeSafe` (schematic-safe NBT), so in this port `write` is
  overridden as well on the electric block entities and the small light
  connector.
* An electric motor remembers its speed setting when the world is loaded and
  does not need to be scrolled back after a reload.
* The portable energy interface refreshes its capability getter on demand; the
  accumulator no longer calls the capability invalidator on every neighbour
  change.

## Recipes and data

* The mod's recipes use Create 6.0.10's processing recipe API: rolling is a
  `StandardProcessingRecipe<SingleRecipeInput>`, charging and liquid burning
  use `ProcessingRecipe<Input, Params>` with their own `ProcessingRecipeParams`
  subclasses and a shared `CARecipeSerializer`.
* Rolling and charging results accept Create 6.0.10's `{"id", "count",
  "components", "chance"}` shape and its legacy `{"item": {"id",
  "components"}, "count", "chance"}` shape through `ProcessingOutput.CODEC`.
* Liquid burning ingredients accept Create 6.0.10's `fluid_tag` / `fluid_stack`
  shape with amounts in droplets (81,000 per bucket), and the original
  `neoforge:tag` / `neoforge:single` or plain `tag`/`fluid` shape with amounts
  in millibuckets (default 1000). The amount unit follows the ingredient shape.
* The shipped data pack keeps Create's fluid ingredient and fluid result shapes
  (droplets, 81 per mB; 125 mB -> 10,125 droplets); item results use
  `{"item": {"id": ...}}`, which Create 6.0.10 still reads through its legacy
  output codec, and mechanical crafting recipes carry `accept_mirrored`.
* `neoforge:conditions` were converted to Fabric's `fabric:load_conditions`
  (`fabric:all_mods_loaded`, `fabric:tags_populated`, etc.), and the removed
  `createaddition:has_fluid_tag` condition became `fabric:tags_populated`.
  Compat liquid burning recipes that used the unread `input`/`burnTime` keys
  were converted to `ingredients`/`burn_time`.
* Five conventional plate tags (`c:plates/brass`, `/copper`, `/gold`, `/iron`,
  `/zinc`) are shipped so the rolling and mechanical crafting recipes that
  take plates have entries in Fabric's tag space.
* Charging works as a sequenced assembly step natively: Create 6.0.10's
  `SequencedRecipe.CODEC` dispatches through `Recipe.CODEC` and accepts any
  `IAssemblyRecipe`. The 6.0.0.0-only `SequencedRecipeMixin` was removed.
* **Target version:** this release targets Create Refabricated's Create 6.0.10
  port (the merged `port/fabric/1.21.1` build). That build still reports
  version `6.0.0.0` until Create's version string is bumped to `6.0.10`; the
  previous addon release `v1.21.1-1.7.2.0` targets the old Create 6.0.0.0
  release.

## Machine behaviour fixes and small differences

* **Rolling mill:** checks that the whole result fits before consuming the
  input. Upstream only refused when an output slot reached 99 items, so output
  that did not fit was lost. An item entity falling on the mill enters that
  mill rather than a second mill directly below it. The mill drops its
  inventories in `destroy()`, and item/fluid handlers mark the block entity
  changed when automation changes them.
* **Liquid blaze burner:** its ambient `animateTick` had a wrong parameter type
  upstream and never ran; it now plays the intended sound client-side. The
  fluid tank uses Graft's mB tank and fluid actions; the liquid burning recipe
  lookup uses Create fluids in droplets.
* **Tesla coil:** charging steps in sequenced assembly use the coil's stack
  lookup; result rolling goes through Create's `rollResults()`.
* **JEI:** liquid burning lists the fluid as an input rather than an output.
  The charging assembly step has its own category and drawing, shared with
  REI and EMI.
* **EMI:** rolling, charging and liquid burning have native EMI categories,
  including the rolling mill, Tesla coil and blaze burner animations and the
  Diamond Grit Sandpaper catalyst for Create's sandpaper polishing recipes.
  Fluids in liquid burning recipes are listed as inputs.
* **Recipe viewer compatibility:** JEI, EMI and REI categories are registered
  when those mods are present; none is required at boot.

## Items and fluids

* **Capacitor:** stack size is driven by vanilla's `MAX_STACK_SIZE` data
  component (16 empty, 1 while charged) instead of a `getMaxStackSize`
  override, so the stack merges back with empty capacitors when fully drained.
* **Diamond grit sandpaper:** durability comes from
  `DefaultItemComponentEvents.MODIFY` with the configured
  `diamond_grit_sandpaper_uses` value, because Create's `SandPaperItem`
  constructor hard-codes a durability of 8.
* **Biomass pellet block:** its 57,600-tick furnace burn time is registered with
  Fabric's `FuelRegistry`. Fabric logs a warning for values above 32,767 but
  stores the value, so the block fuel keeps its upstream burn time.
* **Fluids:** `seed_oil` and `bioethanol` are registered through Registrate and
  Graft `FluidType`s with Fabric fluid attributes and rendering, using the
  original still/flowing textures (drawn anew, see NOTICE). They use their own
  Graft fluid type rather than Create's water-tagged fluid type, so entities
  swim and drown in them but fire is not put out and lava does not turn into
  stone. They are tagged `c:ignites` and ignite via the reworked
  `FireBlockMixin`, whose injections target vanilla 1.21.1 `FireBlock` methods
  (`canBurn`, `getBurnOdds`, the infiniburn check, ignite odds) instead of
  NeoForge's `isFireSource` extension point.
* **Fluid handling:** Create fluids use droplets at the Create boundary; Graft
  fluid stacks and tanks stay in millibuckets when talking to NeoForge-style
  code. Conversion is done at the seams.

## Resources and artwork

* Artwork that upstream had derived from Create's or Minecraft's protected
  assets was replaced with original files drawn by `scripts/make_art.py`:
  most machine, casing, accumulator, portable interface, liquid hat, cake,
  biomass pellet block, fluid and item textures and related models, and the
  layered fluid bucket models. The mod's own upstream icon is kept unchanged.
  See NOTICE for the exact list and for the upstream assets that were kept.
* Some models refer to Create's textures by namespace at runtime instead of
  copying them (for example the rolling mill casing).
* Stale unused models that pointed at never-shipped or renamed textures were
  repaired so that every model reference resolves; `scripts/check_assets.py`
  validates models, blockstates, lang keys and texture references.
* The NeoForge template `pack.mcmeta` (pack format 6) was removed, as in the sibling
  Fabric ports, so Fabric provides the mod pack metadata and it is no longer marked
  incompatible on 1.21.1.
* Old `.mcmeta` animation files for the Tesla coil lightning are unchanged from
  upstream.

## Optional integrations and unverified areas

* **Industrial Foregoing:** tested in the development server via GameTests
  with IF Refabricated 3.6.40 (generator -> connectors -> electric motor, and
  alternator -> Dissolution Chamber). A production-server run with IF was not
  performed.
* **CC:Tweaked:** `Peripherals` still registers the digital adapter, electric
  motor, servo motor and modular accumulator peripherals when
  `computercraft` is loaded; the code compiles against the CC API but could not
  be tested with CC installed here.
* **Client:** not launched in this environment. Rendering, resource reload,
  Ponder scenes, JEI/EMI/REI screens and the config screen are therefore
  unverified in-game; the resource and data checkers pass. The mod is safe on a
  dedicated server and all common registries avoid client classes.
* **Sable / Simulated:** not available on Fabric and removed.
