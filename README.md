# Create Crafts & Additions Refabricated

An unofficial Fabric 1.21.1 port of [MRH0's Create Crafts & Additions](https://github.com/mrh0/createaddition/releases)
1.7.2 for Create Refabricated. It keeps the `createaddition` namespace, blocks,
items, fluids, recipes, defaults and the full electricity chain, so Industrial
Foregoing machines can be powered from Create and Create can be driven from FE
generators. One FE equals one Team Reborn Energy unit.

This is not an official port. See [DIFFERENCES.md](DIFFERENCES.md) for what
changed and [NOTICE](NOTICE) for credits, licences and bundled libraries.

## Requirements

| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| Java | 21 or newer |
| Fabric Loader | 0.17.3 or newer |
| Fabric API | 0.116.19+1.21.1 (or a compatible 1.21.1 build) |
| Create Refabricated | 6.0.0.0 (`create`) |
| Graft | 1.0.0, bundled in the jar (brings Team Reborn Energy 4.1.0) |
| Industrial Foregoing Refabricated | optional, for the FE machines |
| JEI or REI | optional, for the recipe screens |
| CC:Tweaked | optional, for the peripheral blocks |

Graft and Team Reborn Energy do not need to be installed separately.

## Installing

Put `createaddition-fabric-1.21.1-1.7.2.0+mc1.21.1.jar` from `build/libs` into
the `mods` folder together with Create Refabricated and Fabric API. JEI,
REI, Industrial Foregoing and CC:Tweaked can be added or removed freely.

## Power hookups

* **Electric motor**: put one against a shaft; it takes FE from any storage
  touching it and turns Create kinetics. At 256 RPM it uses 480 FE/t by default
  (adjustable in `config/createaddition-common.toml`), with a 5,000 FE buffer.
* **Alternator**: turn its shaft (for example with a Create motor) and it
  pushes FE into a neighbour that accepts energy. Its default efficiency is
  75%: 360 FE/t at 256 RPM, also buffered at 5,000 FE.
* **Modular accumulator**: a multiblock battery, 2,000,000 FE per block by
  default, with 5,000 FE/t input and output. It shares its buffer across the
  whole multiblock.
* **Connectors and wires**: use a wire spool on two connectors to link them.
  The network moves FE between everything attached, and different spools set
  the maximum wire length and current.
* **FE machines**: Industrial Foregoing's generators and machines speak the
  same Team Reborn Energy API, so an alternator can feed a Dissolution Chamber
  directly and a Bioreactor can feed an electric motor through connectors.
* **Other blocks**: the electric pump, rolling mill, Tesla coil (charges items
  and runs charging recipes), liquid blaze burner (burns bioethanol and other
  liquid fuels), portable energy interface, redstone relay and digital adapter
  work as upstream. Recipes and Ponder scenes are included.

## Building

A Java 21 JDK is required. The build reads Create Refabricated's jar from Maven
Local (`~/.m2/repository/com/simibubi/create/create-fabric-1.21.1/6.0.0.0+mc1.21.1/`);
pass `-PcreateJar=/path/to/create.jar` to point at another build.

```bash
./gradlew build
```

The remapped mod jar is written to `build/libs/`. The GameTests are a separate
source set and run explicitly:

```bash
./gradlew test                       # unit tests
./gradlew runGameTest                # server GameTests (Create's own tests run too)
./gradlew runGameTest -PifJar=/path/to/industrialforegoing.jar
```

Passing `-PifJar` adds Industrial Foregoing and its bundled libraries to the
test runtime so the two IF power tests run instead of being skipped.

The data and resource checks are maintainer scripts. They need Create's source
tree (for its item, fluid and tag definitions) and a file containing the
development classpath separated by `:` characters:

```bash
python3 scripts/check_port.py
python3 scripts/check_data.py --create /path/to/create-refabricated/src --classpath /path/to/classpath.txt
python3 scripts/check_assets.py --create /path/to/create-refabricated/src --classpath /path/to/classpath.txt
```

`python3 scripts/make_art.py` regenerates the original replacement artwork and
is deterministic.

## Verification status

Run on 2026-12-28 against Fabric Loader 0.17.3, Fabric API 0.116.19, Create
Refabricated 6.0.0.0 and Java 21:

* `./gradlew test`: 8 unit tests pass (energy storage and transactions, rolling
  mill output check, recipe codecs).
* `./gradlew runGameTest` without Industrial Foregoing: 100 required server
  tests pass (content, recipes, energy and item/fluid transactions, accumulator
  splits and reload, kinetic energy conversion, rolling mill, Tesla coil,
  liquid blaze burner, wires and saving). The two Industrial Foregoing tests
  are skipped with a message.
* `./gradlew runGameTest -PifJar=...` with Industrial Foregoing Refabricated
  3.6.40: both `industrialforegoingpowergametests` pass (a generator drives an
  electric motor through connectors; an alternator fills a Dissolution
  Chamber). One test owned by Industrial Foregoing itself
  (`fluidstackroundtripkeepscomponentsandamount`) fails in that dev setup
  because its production jar was remapped without its nested Graft copy; it is
  not a Create Crafts & Additions test.
* `python3 scripts/check_port.py`: Fabric metadata and 20 blockstates OK.
* `python3 scripts/check_data.py`: 0 problems in 270 files, 154 recipes and 46
  survival-obtainable items.
* `python3 scripts/check_assets.py`: 20 blocks, 46 items, 143 models and 293
  language keys OK, with no unresolved models or textures.
* `./gradlew build`: succeeds; `unzip -t` reports no errors on the remapped
  jar, which contains the remapped classes and resources plus the nested Graft jar, and its classes
  and mixin targets use intermediary names.
* A production Fabric server (loader 0.17.3, Minecraft 1.21.1) with the
  remapped jar, Create Refabricated and Fabric API started: the mod logged
  `Create Crafts & Additions Initialized!`, loaded 2,755 recipes with no
  createaddition error, and shut down cleanly. The server was run with the
  sibling project's end-to-end Create jar because the Create artifact in this
  workspace's Maven Local repository lacks its mixin refmap entry and cannot
  boot on a production runtime by itself; that is a packaging issue in that
  artifact, not in this mod.

Not yet verified: launching the game client (world rendering, Ponder, JEI/REI
screens, Config screens, CC:Tweaked peripherals with CC installed, and an
end-to-end sequenced assembly with a charging step in a live world). Those
paths compile and their data and codecs are covered by the checks above.

## Licence

MIT. See [LICENSE](LICENSE), [NOTICE](NOTICE) and [DIFFERENCES.md](DIFFERENCES.md).
