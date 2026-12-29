<h1 align="center">
  <img src=".github/logo.png" alt="Create Crafts & Additions Refabricated" width="160">
</h1>

<div align="center">

[![github](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/available/github_vector.svg)](https://github.com/The-Refabricators/Create-Crafts-Additions)

![fabric](https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/supported/fabric_vector.svg)

![minecraft](https://img.shields.io/badge/Minecraft-1.21.1-62b47a?style=flat-square)
![java](https://img.shields.io/badge/Java-21-orange?style=flat-square)

</div>

**Create Crafts & Additions Refabricated** is an unofficial Fabric 1.21.1 port of
[Create Crafts & Additions](https://github.com/mrh0/createaddition) 1.7.2 for
[Create Refabricated](https://github.com/The-Refabricators/Create), bringing its FE and kinetic energy
conversion, electrical machines, wires, fluids and recipes to Fabric.

## What is Create Crafts & Additions Refabricated?

Create Crafts & Additions connects Create's kinetic network with FE (Forge Energy / Team Reborn Energy,
1 FE = 1 E). Electric motors turn shafts from stored FE, alternators generate FE from rotation, and the
mod adds the electric pump, rolling mill, Tesla coil, liquid blaze burner, modular accumulator, portable
energy interface, connectors and wires, redstone relay, digital adapter, capacitors, foods, fluids and
decorations that go with them.

Refabricated keeps the full 1.7.2 content set — all 20 blocks, their 48 items, 154 recipes, Ponder scenes,
advancements, tags and the upstream config defaults — under the same `createaddition:` ids, and runs it
on Fabric API through the shared [Graft](https://github.com/The-Refabricators/Graft) compatibility layer
and the Energy API. The default numbers are
unchanged: an electric motor uses 480 FE/t at 256 RPM, an alternator returns 75% of that (360 FE/t),
both are rated at 16,384 SU, machine buffers hold 5,000 FE and an accumulator block stores 2,000,000 FE.

## How do I use it?

1. Install **Minecraft 1.21.1**, **Fabric Loader 0.17.3+**, **Java 21**, **Fabric API 0.116.19+1.21.1**
   and **Create Refabricated** with the Create 6.0.10 recipe API.
2. Download the latest jar from the
   [releases page](https://github.com/The-Refabricators/Create-Crafts-Additions/releases) and put it in
   your `mods` folder. Graft, Forge Config API Port and the Energy API are bundled inside the jar.
3. Optionally add any of the integrations below — the mod works without them.
4. Config defaults are written to `config/createaddition-common.toml` on first launch. Existing
   `createaddition:` blocks, items, fluids and recipes keep their ids.

### Power hookups

* **Electric motor**: put one against a shaft; it takes FE from any storage touching it and turns Create
  kinetics. At 256 RPM it uses 480 FE/t by default and has a 5,000 FE buffer.
* **Alternator**: turn its shaft (for example with a Create motor) and it pushes FE into a neighbour
  that accepts energy. Its default efficiency is 75%: 360 FE/t at 256 RPM, buffered at 5,000 FE.
* **Modular accumulator**: a multiblock battery, 2,000,000 FE per block by default, with 5,000 FE/t
  input and output. Up to 3 blocks wide and 5 blocks tall by default, sharing one energy buffer.
* **Connectors and wires**: use a wire spool on two connectors to link them. The network moves FE
  between everything attached, and the spool material sets wire reach and current.
* **FE machines**: Industrial Foregoing's generators and machines speak the same Team Reborn Energy API,
  so an alternator can feed a Dissolution Chamber directly and a Bioreactor can feed an electric motor
  through connectors.
* **Other blocks**: the electric pump, rolling mill, Tesla coil (charges items and runs charging
  recipes), liquid blaze burner (burns bioethanol and other liquid fuels), portable energy interface,
  redstone relay and digital adapter work as upstream.

## Supported versions

| Minecraft | Fabric | Quilt |
| --- | :---: | :---: |
| 1.21.1 | ✅ | not tested |

Required mods: [Fabric API](https://modrinth.com/mod/fabric-api) `0.116.19+1.21.1` and
[Create Refabricated](https://github.com/The-Refabricators/Create) with the Create 6.0.10 recipe API
(the merged `port/fabric/1.21.1` build; its version string is `6.0.0.0` until Create bumps it to
`6.0.10`). Everything else the mod needs is bundled inside the mod jar. Fresh Fabric worlds and
datapacks are supported; see [DIFFERENCES.md](DIFFERENCES.md) for the full list of port details.

This release is for Create 6.0.10. The previous addon release `v1.21.1-1.7.2.0` is for the old Create
6.0.0.0 build.

## Optional integrations

| Mod | Version used in development | What it adds |
|---|---|---|
| Industrial Foregoing Refabricated | 3.6.40 | FE generators and machines on the other side of the conversion: a Bioreactor drives an electric motor through connectors, and an alternator fills a Dissolution Chamber |
| JEI (Fabric) | 19.21.0.247 | Recipe categories for the rolling mill, Tesla coil, liquid burning and the charging step in sequenced assembly |
| REI (Fabric) | 16.0.799 | The same charging step in sequenced assembly through Create's REI integration |
| CC:Tweaked | 1.115.1 | Peripherals for the digital adapter, electric motor, servo motor, modular accumulator, redstone relay and portable energy interface |

JEI and REI are optional; the mod works without a recipe viewer. EMI uses Create's integration and
shows the charging step with the pressing icon and the correct description, because the EMI API is not
in the build.

## Building from source

Requires JDK 21 and a checkout with submodules (`git clone --recurse-submodules`, or
`git submodule update --init --recursive`). The Gradle wrapper is included.

```bash
./gradlew build
```

The ready-to-use mod jar is written to
`build/libs/createaddition-fabric-1.21.1-1.7.2.1+mc1.21.1.jar`. It embeds Graft in `META-INF/jars/`;
Forge Config API Port and the Energy API are embedded inside the Graft jar. Create Refabricated and
Fabric API are the external mod dependencies.

The build needs a Create Refabricated jar with the Create 6.0.10 recipe API; pass
`-PcreateJar=/path/to/create-fabric.jar`. Without it Gradle looks in Maven Local
(`~/.m2/repository/com/simibubi/create/create-fabric-1.21.1/6.0.0.0+mc1.21.1/`) and refuses older
6.0.0.0 jars.

Other useful Gradle tasks (each takes `-PcreateJar=/path/to/create.jar`):

```bash
./gradlew test                                                 # unit tests
./gradlew runGameTest                                          # Fabric GameTests (headless test server)
./gradlew runGameTest -PifJar=/path/to/industrialforegoing.jar # also run the two Industrial Foregoing tests
```

The server GameTests live in `src/gametest` and are not part of the released jar. They run Create's own
tests as well, and are not attached to `build` because one of Create's tests is timing-sensitive.

### Verification scripts

The repository includes the maintainer scripts used to verify the port. They need `python3`.

```bash
python3 scripts/check_port.py
python3 scripts/check_data.py --create /path/to/create-refabricated/src --classpath /path/to/classpath.txt
python3 scripts/check_assets.py --create /path/to/create-refabricated/src --classpath /path/to/classpath.txt
python3 scripts/make_art.py        # regenerate the original replacement artwork (deterministic)
```

`classpath.txt` is a file containing the development classpath jars separated by `:`. `check_data.py`
validates the shipped data pack (ids, tags, load conditions, recipe formats, fluid units and survival
obtainability) against Create's source tree. `check_assets.py` checks blockstates, models, item models,
language keys and texture references. `make_art.py` draws the original replacements for artwork
upstream had derived from Create or Minecraft; see [NOTICE](NOTICE).

## Testing and verification

Run on 2026-12-29 against Fabric Loader 0.17.3, Fabric API 0.116.19, Create Refabricated's Create
6.0.10 build and Java 21:

```bash
./gradlew test -PcreateJar=/path/to/create.jar
./gradlew runGameTest -PcreateJar=/path/to/create.jar
./gradlew runGameTest -PcreateJar=/path/to/create.jar -PifJar=/path/to/industrialforegoing-fabric-1.21.1-3.6.40+mc1.21.1.jar
./gradlew build -PcreateJar=/path/to/create.jar
```

The unit tests pass (8 tests), and the headless server suite passes all 101 required tests without
Industrial Foregoing (content, recipes, energy and item/fluid transactions, accumulator splits and
reload, kinetic energy conversion, rolling mill, Tesla coil, liquid blaze burner, wires, saving and
charging as a sequenced assembly step); the two Industrial Foregoing tests skip cleanly when it is
absent. With Industrial Foregoing Refabricated 3.6.40 both addon tests passed on the previous Create
6.0.0.0 test run. On Create 6.0.10 the combined run currently stops early inside Industrial Foregoing's
own `fluidstackroundtripkeepscomponentsandamount` test (a Graft dev-remapping `NoSuchMethodError` in
that mod), so the two addon tests were not reached; that failure is not in Create Crafts & Additions.

`scripts/check_port.py` reports the Fabric metadata and 20 blockstates OK, `check_data.py` reports 0
problems in 270 files, 154 recipes and 46 survival-obtainable items, and `check_assets.py` reports 20
blocks, 46 items, 143 models and 293 language keys OK. The built jar passes `unzip -t`, and its classes
and mixin targets are remapped to intermediary names.

A production Fabric server (loader 0.17.3, Minecraft 1.21.1) with the remapped jar, the merged Create
6.0.10 build and Fabric API started: the mod logged `Create Crafts & Additions Initialized!`, loaded
2,755 recipes without a createaddition error and shut down cleanly.

Not verified: launching the game client (world rendering, Ponder scenes, JEI/REI screens, config
screen), CC:Tweaked peripherals with CC installed, and an end-to-end sequenced assembly with a charging
step in a live world. Those paths compile and their data and codecs are covered by the checks above.

## Differences from upstream

See [DIFFERENCES.md](DIFFERENCES.md) for the full list of platform, recipe, persistence, fluid, asset
and optional-integration differences and known limitations.

## Licensing + Credit

Create Crafts & Additions Refabricated is an unofficial community port. Create Crafts & Additions is
Copyright MRH0 and released under the MIT License (see [LICENSE](LICENSE)). Original replacement artwork
and upstream asset and audio notices are documented in [NOTICE](NOTICE).

| Component | License | License file / credit |
|---|---|---|
| Create Crafts & Additions (upstream) / this port | MIT | [LICENSE](LICENSE), [NOTICE](NOTICE) |
| Graft (Fabric compatibility shim, started from NeoPort and derived in part from NeoForge) | LGPL-2.1-only | [Graft repository](https://github.com/The-Refabricators/Graft), [LICENSE](https://github.com/The-Refabricators/Graft/blob/port/fabric/1.21.1/LICENSE), [NOTICE](https://github.com/The-Refabricators/Graft/blob/port/fabric/1.21.1/NOTICE) |
| Forge Config API Port (from Fuzs, embedded in Graft) | MPL-2.0 | embedded in the Graft jar (`LICENSE.md` and third-party notices inside) |
| Energy API (`team.reborn.energy`, embedded in Graft) | MIT | embedded in the Graft jar |
| Create Refabricated (required dependency, not bundled) | MIT | [The-Refabricators/Create](https://github.com/The-Refabricators/Create) |
| Fabric API (required dependency, not bundled) | Apache-2.0 | FabricMC |

Graft is credited to xhyrom, Acula Corporation (original NeoPort) and the NeoForge contributors as
noted in its sources and license files.

- [Create Crafts & Additions](https://github.com/mrh0/createaddition) by MRH0 and contributors — the
  original mod, content, textures, recipes and API.
- [Create Refabricated](https://github.com/The-Refabricators/Create) by The Refabricators — the Create
  port this addon runs on and layout reference for this repository.
- [Industrial Foregoing Refabricated](https://github.com/The-Refabricators/Industrial-Foregoing) by
  The Refabricators — sibling port used for the FE interoperability tests and layout reference.
- [Graft](https://github.com/The-Refabricators/Graft) — the shared Fabric shim for the NeoForge API
  surface used by Create Crafts & Additions and Industrial Foregoing, started from NeoPort by Acula
  Corporation.

Refabricated is an unofficial port and is not affiliated with or endorsed by MRH0, the Create or
Industrial Foregoing maintainers, NeoForge or Fabric.
