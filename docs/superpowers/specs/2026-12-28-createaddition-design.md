# Create Crafts & Additions Refabricated

## Purpose and scope

Players on Minecraft 1.21.1 Fabric should be able to run Industrial Foregoing machines from Create and drive Create from FE generators, with the full Crafts & Additions survival progression. The user chose a full port and suggested [chaevsfe's Fabric fork](https://github.com/chaevsfe/createaddition) as a reference. This replaces the earlier two-block concept, including its custom power numbers.

## Approaches

The original two-block addon would solve immediate power conversion but omit wiring, storage, processing and the rest of the addon. The chosen full port keeps the `createaddition` namespace, recipes and machines together. Base it on [MRH0's 1.7.2 sources](https://github.com/mrh0/createaddition/tree/1c81fab9aaaf157c58e16ad0acbe95c8523cd4e4), the published 1.21.1 feature set before unfinished 1.7.3 work. This keeps Mojang mappings, 1.21.1 data components, renderers and Create 6 semantics. Use chaevsfe's 26.2 fork for Fabric behavior and regression cases, and MRH0's Fabric 1.20.1 branch for older Fabric API patterns. Both reference branches would require a Minecraft version migration if used as the base.

## What ships

Keep all active 1.7.2 machines and inventory items: alternator, electric and servo motors, electric pump, rolling mill, Tesla coil, liquid blaze burner, creative source, modular accumulator, portable energy interface, connectors and wires, relay, digital adapter, components, wearable and food items, materials, fluids and decorations. Preserve the upstream common config defaults (including 75% alternator efficiency), stress behavior, electrical transfer limits, creative tab, train scheduling, peripherals, commands, sounds, interactions, animations, Ponder scenes, goggles and data packs. Test that an alternator sends FE to an IF Dissolution Chamber and a generator supplies the motor. Respect the upstream faces and connector rules. Do not introduce a second currency or new conversion rates.

Preserve the MIT license and credits, and identify the port as unofficial. Reference the installed mods' assets at runtime or provide original replacements where artwork derives from protected Create or Minecraft assets. Retain the addon’s own permissively licensed resources and sound-effect notices. Document any differences, including optional integrations only available on NeoForge. A Fabric build of JEI or CC:Tweaked should be optional. Do not require unavailable NeoForge-only mods at boot. No work on new rotor assemblies, standalone Create Fly support or cross-loader save conversion.

## Implementation boundaries

Build a separate Fabric Loom project on Java 21 against Create Refabricated 6.0.0.0, Minecraft 1.21.1 and Fabric API. No source changes to either sibling. Use Fabric lifecycle, networking, registry and event APIs and Create's bundled libraries. Use the existing Graft 1.0.0 library if useful for capability compatibility, as a separate nested library with its license and source available. IF stays optional. Expose sided Team Reborn Energy 4.1.0 (1 E = 1 FE), support item and fluid transfer, and respect transaction rollback, capacity, and serialization. Keep server state authoritative. Avoid duplicating energy across split/merged banks, rejected transfers, unloaded sources and wire reconnections. Preserve upstream balance for operating networks. Never force-load a chunk for energy transfer.

The implementer chooses the exact Fabric APIs, client/server splits, asset substitutions, test fixtures and build layout. Ship generated resource data with working Fabric conditions, serializers and tags. Build-time NeoForge data generators do not need to be callable in Fabric, provided their complete gameplay output is present and validated.

## Acceptance

Produce a remapped Fabric jar, installation and build instructions, upstream provenance, known differences and repeatable tests. Check registered content and resources against the selected upstream version, test energy direction and rollback, wiring, processing and persistence, and run server tests with and without IF. Launch a client to check rendering, resource reload and startup if the environment supports it. Record the actual results and disclose unverified areas. Do not publish, push or modify external repositories.
