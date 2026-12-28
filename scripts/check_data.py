#!/usr/bin/env python3
"""Find data JSON that Create Refabricated 6.0.0.0 on Fabric would reject or silently ignore.

Checks loader keys, load conditions, ids, tags, recipe formats, fluid amounts, and that every item of this mod can
still be made. Standard library only. Run from anywhere:

    python3 scripts/check_data.py [--create DIR] [--classpath FILE]

--create     Create's `src` directory, holding main/resources and generated/resources
--classpath  file with a ':' separated classpath, holding Minecraft and the libraries
"""
import argparse
import json
import re
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MOD = "createaddition"
PACKS = [ROOT / "src/main/resources", ROOT / "src/generated/resources"]
KNOWN = {MOD, "create", "minecraft"}

CONDITIONS_KEY = "fabric:load_conditions"
# Condition type to its required fields, from fabric-resource-conditions-api-v1.
CONDITIONS = {
    "fabric:true": (), "fabric:false": (), "fabric:not": ("value",), "fabric:or": ("values",),
    "fabric:and": ("values",), "fabric:all_mods_loaded": ("values",), "fabric:any_mods_loaded": ("values",),
    "fabric:tags_populated": ("values",), "fabric:features_enabled": ("features",),
    "fabric:registry_contains": ("values",),
}

BUCKET = 81000
DROPLETS_PER_MB = 81
PROCESSING_KEYS = {"type", "ingredients", "results", "processing_time", "heat_requirement"}
HEAT = {"none", "heated", "superheated"}
CREATE_PROCESSING = {"crushing", "cutting", "milling", "basin", "mixing", "compacting", "pressing", "splashing",
                     "sandpaper_polishing", "haunting", "deploying", "filling", "emptying", "item_application"}
OWN_KEYS = {
    "rolling": ({"ingredients", "results"}, {"processing_time"}),
    "charging": ({"ingredients", "results", "energy", "max_charge_rate"}, set()),
    "liquid_burning": ({"ingredients", "burn_time"}, {"results", "superheated"}),
}
# Create Refabricated's MechanicalCraftingRecipe requires this field.
MECHANICAL_REQUIRED = {"key", "pattern", "result", "accept_mirrored"}

# Has no recipe upstream either.
NOT_CRAFTABLE = {"creative_energy"}
# Filled from the world, by a spout or from a tank.
BUCKETS = {f"{MOD}:seed_oil", f"{MOD}:bioethanol"}

problems = []


def report(where, message):
    problems.append(f"{where}: {message}")


def strict_object(pairs):
    result = dict(pairs)
    if len(result) != len(pairs):
        raise ValueError("duplicate key")
    return result


class Sources:
    """Everything that is loaded together with this mod."""

    def __init__(self, create, jars):
        # Create registers milk as a virtual fluid in Minecraft's namespace.
        self.items, self.blocks, self.fluids = set(), set(), {"minecraft:water", "minecraft:lava",
                                                              "minecraft:flowing_water", "minecraft:flowing_lava",
                                                              "minecraft:milk", "minecraft:flowing_milk"}
        self.tags = defaultdict(list)
        self.recipes = set()
        for pack in PACKS:
            self.add(MOD, {p.relative_to(pack).as_posix(): p.read_bytes for p in pack.rglob("*.json")})
        for pack in (create / "main/resources", create / "generated/resources"):
            if not pack.is_dir():
                sys.exit(f"No Create resources in {pack}")
            self.add("create", {p.relative_to(pack).as_posix(): p.read_bytes for p in pack.rglob("*.json")})
        for jar in jars:
            with zipfile.ZipFile(jar) as archive:
                names = [n for n in archive.namelist() if n.endswith(".json")]
                if jar.name.startswith("minecraft-") or any(n.startswith("data/c/tags/") for n in names):
                    self.add("minecraft", {n: lambda a=archive, n=n: a.read(n) for n in names})
        if "minecraft:stone" not in self.items or "c:ingots/iron" not in {t for _, t in self.tags}:
            sys.exit("The classpath holds no Minecraft or no Fabric API")
        self.memo = {}

    def add(self, namespace, files):
        lang = {}
        for name, read in files.items():
            if re.fullmatch(rf"assets/{namespace}/lang/(default/)?en_us\.json", name):
                lang.update(json.loads(read()))
        for name, read in files.items():
            if m := re.fullmatch(r"assets/([^/]+)/blockstates/(.+)\.json", name):
                self.blocks.add(f"{m[1]}:{m[2]}")
            elif m := re.fullmatch(r"assets/([^/]+)/models/item/([^/]+)\.json", name):
                # Create also keeps partial models here, only named ones are items.
                if {f"item.{m[1]}.{m[2]}", f"block.{m[1]}.{m[2]}"} & lang.keys():
                    self.items.add(f"{m[1]}:{m[2]}")
            elif m := re.fullmatch(r"data/([^/]+)/tags/(item|block|fluid)/(.+)\.json", name):
                self.tags[m[2], f"{m[1]}:{m[3]}"].append(json.loads(read())["values"])
            elif m := re.fullmatch(r"data/([^/]+)/recipe/(.+)\.json", name):
                self.recipes.add(f"{m[1]}:{m[2]}")
        for key in lang:
            if m := re.fullmatch(r"fluid\.([^.]+)\.([^.]+)", key):
                self.fluids |= {f"{m[1]}:{m[2]}", f"{m[1]}:flowing_{m[2]}"}

    def ids(self, registry):
        return {"item": self.items, "block": self.blocks, "fluid": self.fluids}[registry]

    def resolve(self, registry, tag, parents=()):
        """All entries of a tag that exist in this set of mods."""
        if tag in parents:
            return set()
        key = registry, tag
        if key not in self.memo:
            found = set()
            for values in self.tags.get(key, ()):
                for value in values:
                    entry = value["id"] if isinstance(value, dict) else value
                    if entry.startswith("#"):
                        found |= self.resolve(registry, entry[1:], (*parents, tag))
                    elif entry in self.ids(registry):
                        found.add(entry)
            if parents:
                return found
            self.memo[key] = found
        return self.memo[key]


def walk(node, path=""):
    if isinstance(node, dict):
        for key, value in node.items():
            yield f"{path}/{key}", key, value
            yield from walk(value, f"{path}/{key}")
    elif isinstance(node, list):
        for i, value in enumerate(node):
            yield f"{path}/{i}", None, value
            yield from walk(value, f"{path}/{i}")


def check_loader_keys(where, data):
    for path, key, value in walk(data):
        for text in (key, value):
            if isinstance(text, str) and re.match(r"#?(neo)?forge:", text):
                report(where, f"{path} uses {text}")
    if "conditions" in data and "type" in data and "pools" not in data:
        report(where, "has Forge's top level \"conditions\"")


def check_condition(where, condition):
    kind = condition.get("condition")
    if kind not in CONDITIONS:
        report(where, f"unknown load condition {kind or condition}")
        return
    for field in CONDITIONS[kind]:
        if not condition.get(field):
            report(where, f"{kind} needs \"{field}\"")
    if kind == "fabric:not":
        check_condition(where, condition.get("value", {}))
    elif kind in ("fabric:or", "fabric:and"):
        for child in condition.get("values", ()):
            check_condition(where, child)
    elif kind == "fabric:tags_populated":
        if condition.get("registry", "minecraft:item") not in ("minecraft:item", "minecraft:block", "minecraft:fluid"):
            report(where, f"unexpected registry {condition['registry']}")
        if any(v.startswith("#") for v in condition.get("values", ())):
            report(where, "tags in fabric:tags_populated have no #")


def guards(data):
    """Mods and tags that are certainly present when this file is loaded."""
    mods, tags, pending = set(), set(), list(data.get(CONDITIONS_KEY, ()))
    while pending:
        condition = pending.pop()
        kind = condition.get("condition")
        if kind == "fabric:all_mods_loaded":
            mods.update(condition["values"])
        elif kind == "fabric:tags_populated":
            registry = condition.get("registry", "minecraft:item").removeprefix("minecraft:")
            tags.update((registry, t) for t in condition["values"])
        elif kind == "fabric:and":
            pending += condition["values"]
    return mods, tags


class Recipe:
    def __init__(self, where, name, data, sources):
        self.where, self.name, self.data, self.sources = where, name, data, sources
        self.mods, self.guarded = guards(data)
        # One entry per ingredient: the alternatives that satisfy it.
        self.inputs, self.outputs = [], set()

    def error(self, message):
        report(self.where, message)

    def identify(self, registry, name):
        if not isinstance(name, str) or ":" not in name:
            self.error(f"{name!r} is not a {registry} id")
            return set()
        namespace = name.split(":")[0]
        if namespace in KNOWN:
            if name not in self.sources.ids(registry):
                self.error(f"{registry} {name} does not exist")
        elif namespace not in self.mods:
            self.error(f"{registry} {name} needs a fabric:all_mods_loaded condition")
        return {name}

    def tag(self, registry, name):
        entries = self.sources.resolve(registry, name)
        if not entries and not self.mods and (registry, name) not in self.guarded:
            self.error(f"{registry} tag {name} is empty, so the recipe can never be used")
        return entries

    def item_ingredient(self, node):
        if isinstance(node, list):
            return set().union(*map(self.item_ingredient, node))
        if not isinstance(node, dict) or len(node.keys() & {"item", "tag"}) != 1 or len(node) != 1:
            self.error(f"bad item ingredient {node}")
            return set()
        return self.identify("item", node["item"]) if "item" in node else self.tag("item", node["tag"])

    def droplets(self, amount):
        if type(amount) is not int or amount % DROPLETS_PER_MB or not 10 * DROPLETS_PER_MB <= amount <= 16 * BUCKET:
            self.error(f"implausible fluid amount {amount}, a bucket is {BUCKET} droplets")

    def fluid_ingredient(self, node, millibuckets=False):
        kind = node.get("type")
        if kind is None and millibuckets and node.keys() in ({"tag", "amount"}, {"fluid", "amount"}):
            if type(node["amount"]) is not int or not 10 <= node["amount"] <= 16000:
                self.error(f"implausible fluid amount {node['amount']}, a bucket is 1000 mB in this format")
            return self.tag("fluid", node["tag"]) if "tag" in node else self.identify("fluid", node["fluid"])
        if kind == "fluid_tag" and node.keys() == {"type", "fluid_tag", "amount"}:
            self.droplets(node["amount"])
            return self.tag("fluid", node["fluid_tag"])
        if kind == "fluid_stack" and node.keys() - {"components"} == {"type", "fluid", "amount"}:
            self.droplets(node["amount"])
            return self.identify("fluid", node["fluid"])
        self.error(f"bad fluid ingredient {node}")
        return set()

    def item_stack(self, node, extra=()):
        if not isinstance(node, dict) or "id" not in node or node.keys() - {"id", "count", "components", *extra}:
            self.error(f"bad item stack {node}")
            return
        count = node.get("count", 1)
        if type(count) is not int or not 1 <= count <= 99:
            self.error(f"bad count {count}")
        self.outputs |= self.identify("item", node["id"])

    def output(self, node, flat, fluids):
        if fluids and isinstance(node, dict) and node.keys() == {"fluid", "amount"}:
            self.droplets(node["amount"])
            self.outputs |= self.identify("fluid", node["fluid"])
            return
        if flat and isinstance(node, dict) and "id" in node:
            self.item_stack(node, ("chance",))
        elif isinstance(node, dict) and isinstance(node.get("item"), dict) \
                and not node.keys() - {"item", "count", "chance"}:
            self.item_stack({**node["item"], "count": node.get("count", 1)})
        else:
            self.error(f"Create cannot read the result {node}")
            return
        if not 0 < node.get("chance", 1) <= 1:
            self.error(f"bad chance {node['chance']}")

    def keys(self, required, optional):
        keys = self.data.keys() - {"type", CONDITIONS_KEY}
        if required - keys:
            self.error(f"misses {sorted(required - keys)}")
        if keys - required - optional:
            self.error(f"has unknown keys {sorted(keys - required - optional)}")

    def crafting(self):
        if "pattern" in self.data:
            used = set("".join(self.data["pattern"])) - {" "}
            if used != self.data.get("key", {}).keys():
                self.error("pattern and key differ")
            self.inputs += map(self.item_ingredient, self.data.get("key", {}).values())
        else:
            self.inputs += map(self.item_ingredient, self.data.get("ingredients", ()))
        self.item_stack(self.data.get("result"))

    def check(self):
        kind = self.data.get("type", "")
        namespace, _, path = kind.partition(":")
        if kind in ("minecraft:crafting_shaped", "minecraft:crafting_shapeless"):
            self.crafting()
        elif kind == "create:mechanical_crafting":
            self.keys(MECHANICAL_REQUIRED, {"category", "group", "show_notification"})
            self.crafting()
        elif kind in ("minecraft:smelting", "minecraft:smoking", "minecraft:blasting"):
            self.inputs.append(self.item_ingredient(self.data.get("ingredient")))
            self.item_stack(self.data.get("result"))
        elif namespace == "create" and path in CREATE_PROCESSING:
            self.keys({"ingredients", "results"}, PROCESSING_KEYS | {"keep_held_item"})
            if self.data.get("heat_requirement", "none") not in HEAT:
                self.error(f"unknown heat_requirement {self.data['heat_requirement']}")
            for node in self.data.get("ingredients", ()):
                fluid = isinstance(node, dict) and ("amount" in node or "type" in node)
                self.inputs.append(self.fluid_ingredient(node) if fluid else self.item_ingredient(node))
            for node in self.data.get("results", ()):
                self.output(node, flat=False, fluids=True)
        elif namespace == MOD and path in OWN_KEYS:
            self.keys(*OWN_KEYS[path])
            burning = path == "liquid_burning"
            for node in self.data.get("ingredients", ()):
                self.inputs.append(self.fluid_ingredient(node, True) if burning else self.item_ingredient(node))
            for node in self.data.get("results", ()):
                self.output(node, flat=True, fluids=False)
        elif namespace in KNOWN or namespace not in self.mods:
            self.error(f"unknown recipe type {kind}")
        else:
            for path, key, value in walk(self.data):
                if key in ("item", "id") and isinstance(value, str) and value.split(":")[0] in KNOWN \
                        and value not in self.sources.items and "/effect/" not in path:
                    self.error(f"item {value} does not exist")


def check_tag(where, registry, data, sources):
    for value in data["values"]:
        required = not isinstance(value, dict) or value.get("required", True)
        entry = value["id"] if isinstance(value, dict) else value
        if not required:
            continue
        if entry.startswith("#"):
            if (registry, entry[1:]) not in sources.tags:
                report(where, f"requires the missing tag {entry}")
        elif entry not in sources.ids(registry):
            report(where, f"requires the missing {registry} {entry}")


def check_references(where, name, data, sources):
    """Loot tables, advancements and the dynamic registries."""
    allowed, _ = guards(data)
    for path, key, value in walk(data):
        parent = path.split("/")[-2] if key is None else key
        if not isinstance(value, str) or parent not in ("items", "name", "recipe", "recipes"):
            continue
        if parent in ("recipe", "recipes"):
            if value not in sources.recipes:
                report(where, f"recipe {value} does not exist")
        elif value.startswith("#"):
            if not sources.resolve("item", value[1:]) and not allowed:
                report(where, f"item tag {value} is empty")
        elif value.split(":")[0] in KNOWN and value not in sources.items:
            report(where, f"item {value} does not exist")
        elif value.split(":")[0] not in KNOWN | allowed:
            report(where, f"item {value} belongs to another mod")


def check_obtainable(recipes, sources):
    """Follow the recipes that load without other mods, starting with everything from Minecraft and Create."""
    own = {i for i in sources.items if i.startswith(MOD + ":")}
    have = (sources.items | sources.fluids) - own - {f for f in sources.fluids if f.startswith(MOD + ":")}
    pending = [r for r in recipes if not r.mods and r.inputs]
    while True:
        # A tag condition is only met by what is in the tag, which the empty set of inputs covers.
        ready = [r for r in pending if all(i & have for i in r.inputs) and not r.outputs <= have]
        if not ready:
            break
        for recipe in ready:
            have |= recipe.outputs
        have |= {f"{f}_bucket" for f in BUCKETS & have}
    optional = {o for r in recipes if r.mods for o in r.outputs}
    for item in sorted(own - have - {f"{MOD}:{i}" for i in NOT_CRAFTABLE}):
        if item not in optional:
            report(item, "cannot be obtained in survival")
    return own & have


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--create", type=Path, default=Path("/tmp/opencode/create-600/src"))
    parser.add_argument("--classpath", type=Path, default=Path("/tmp/opencode/cca-classpath"))
    args = parser.parse_args()
    jars = [Path(p) for p in args.classpath.read_text().strip().split(":") if p.endswith(".jar")]
    sources = Sources(args.create, jars)

    count, recipes, seen = 0, [], {}
    for pack in PACKS:
        for file in sorted((pack / "data").rglob("*.json")):
            count += 1
            where = file.relative_to(ROOT).as_posix()
            name = file.relative_to(pack).as_posix()
            if name in seen:
                report(where, f"is also in {seen[name]}")
            seen[name] = where
            try:
                data = json.loads(file.read_text(), object_pairs_hook=strict_object)
            except ValueError as error:
                report(where, f"invalid JSON, {error}")
                continue
            check_loader_keys(where, data)
            for condition in data.get(CONDITIONS_KEY, ()):
                check_condition(where, condition)
            if m := re.fullmatch(r"data/[^/]+/tags/(item|block|fluid)/.+", name):
                check_tag(where, m[1], data, sources)
            elif re.match(r"data/[^/]+/recipe/", name):
                recipe = Recipe(where, name, data, sources)
                recipe.check()
                recipes.append(recipe)
            else:
                check_references(where, name, data, sources)
    obtainable = check_obtainable(recipes, sources)

    for problem in problems:
        print(problem)
    print(f"{len(problems)} problems in {count} files, {len(recipes)} recipes, {len(obtainable)} obtainable items")
    return bool(problems)


if __name__ == "__main__":
    sys.exit(main())
