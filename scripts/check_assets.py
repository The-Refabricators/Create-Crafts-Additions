#!/usr/bin/env python3
"""Find assets that are referenced by this mod but exist nowhere.

A reference may be satisfied by this mod, by Graft, by Create or by Minecraft.
Standard library only. Run from anywhere:

    python3 scripts/check_assets.py [--create DIR] [--classpath FILE] [-v]

--create     Create's `src` directory, holding main/resources and generated/resources
--classpath  file with a ':' separated classpath, holding Minecraft and the libraries
"""
import argparse
import gzip
import json
import re
import struct
import sys
import zipfile
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MOD = "createaddition"
JAVA = ROOT / "src/main/java/com/mrh0/createaddition"
OWN_PACKS = [ROOT / "src/main/resources", ROOT / "src/generated/resources"]

# Roots of the model tree that Minecraft builds in code instead of loading.
BUILTIN_MODELS = {"minecraft:builtin/generated", "minecraft:builtin/entity", "minecraft:builtin/missing"}
# Model keys that only NeoForge understands. Fabric ignores them without a warning.
NEOFORGE_KEYS = {"transform", "root_transform", "render_type", "neoforge_data", "visibility"}
GRAFT_LOADERS = {"neoforge:obj", "neoforge:fluid_container"}
# The block atlas stitches these folders; anything else needs an atlas entry.
STITCHED = ("block/", "item/")
SHEET_SIZE = {"HORIZONTAL": 2, "HORIZONTAL_KRYPPERS": 2, "VERTICAL": 2, "OMNIDIRECTIONAL": 8,
              "ROOF": 4, "ROOF_STAIR": 4, "CROSS": 4, "RECTANGLE": 4}

problems = defaultdict(set)


def report(kind, what, where):
    problems[kind].add((str(what), str(where)))


def split(location, default="minecraft"):
    namespace, _, path = location.rpartition(":")
    return namespace or default, path


def full(location, default="minecraft"):
    return ":".join(split(location, default))


class Resources:
    """Looks a file up in resource folders first and in jars second."""

    def __init__(self, folders, jars):
        self.folders = [f for f in folders if f.is_dir()]
        self.jars = []
        for jar in jars:
            archive = zipfile.ZipFile(jar)
            names = {n for n in archive.namelist() if n.startswith("assets/")}
            if names:
                self.jars.append((archive, names))
        self.models = {}

    def read(self, path):
        for folder in self.folders:
            if (folder / path).is_file():
                return (folder / path).read_bytes()
        for archive, names in self.jars:
            if path in names:
                return archive.read(path)
        return None

    def exists(self, path):
        return any((f / path).is_file() for f in self.folders) or any(path in names for _, names in self.jars)

    def asset(self, kind, location, suffix):
        namespace, path = split(location)
        return f"assets/{namespace}/{kind}/{path}{suffix}"

    def model(self, location):
        location = full(location)
        if location not in self.models:
            data = self.read(self.asset("models", location, ".json"))
            self.models[location] = json.loads(data) if data else None
        return self.models[location]

    def lang(self, namespace):
        merged = {}
        path = f"assets/{namespace}/lang/en_us.json"
        for archive, names in self.jars:
            if path in names:
                merged.update(json.loads(archive.read(path)))
        for folder in reversed(self.folders):
            if (folder / path).is_file():
                merged.update(json.loads((folder / path).read_text("utf-8")))
        return merged


def png_size(data):
    return struct.unpack(">II", data[16:24])


def own_files(pattern):
    for pack in OWN_PACKS:
        yield from sorted((pack / "assets").glob(pattern))


def check_texture(res, location, where, atlas=None):
    """Check that a sprite exists, is a legal animation strip and is on the block atlas."""
    location = full(location)
    data = res.read(res.asset("textures", location, ".png"))
    if data is None:
        report("missing texture", location, where)
        return None
    namespace, path = split(location)
    if atlas is not None and not path.startswith(STITCHED) and location not in atlas:
        report("texture not on the block atlas", location, where)
    width, height = png_size(data)
    if namespace == MOD:
        meta = res.read(res.asset("textures", location, ".png.mcmeta"))
        if meta is None and width != height:
            report("strip without .mcmeta", f"{location} is {width}x{height}", where)
        elif meta is not None:
            animation = json.loads(meta).get("animation", {})
            frame = animation.get("height", animation.get("width", width))
            if height % frame:
                report("bad animation strip", f"{location} is {width}x{height}, frame {frame}", where)
            count = height // frame
            for entry in animation.get("frames", []):
                index = entry["index"] if isinstance(entry, dict) else entry
                if index >= count:
                    report("bad animation frame", f"{location} frame {index} of {count}", where)
    return width, height


def check_model(res, location, where, atlas, seen):
    location = full(location)
    if location in BUILTIN_MODELS or location in seen:
        return
    seen.add(location)
    model = res.model(location)
    if model is None:
        report("missing model", location, where)
        return
    if split(location)[0] != MOD:
        return  # Create and Minecraft are trusted to be complete.

    textures, elements, chain, current = {}, None, set(), location
    loader = None
    while current and current not in BUILTIN_MODELS:
        if current in chain:
            report("model parent loop", current, where)
            return
        chain.add(current)
        data = res.model(current)
        if data is None:
            report("missing model", current, f"parent of {location}")
            return
        if split(current)[0] == MOD:
            for key in NEOFORGE_KEYS & data.keys():
                report("NeoForge-only model key", key, current)
        loader = loader or data.get("loader") or data.get("porting_lib:loader")
        if loader and "model" in data:
            target = data["model"]
            namespace, path = split(target)
            if not res.exists(f"assets/{namespace}/{path}"):
                report("missing OBJ", target, current)
        for key, value in data.get("textures", {}).items():
            textures.setdefault(key, value)
        if elements is None and data.get("elements"):
            elements = data["elements"]
        current = full(data["parent"]) if "parent" in data else None
    if loader and loader not in GRAFT_LOADERS and not loader.startswith("porting_lib:"):
        report("unsupported model loader", loader, location)

    def resolve(name):
        visited = set()
        while name in textures and name not in visited:
            visited.add(name)
            value = textures[name]
            if not value.startswith("#"):
                return value
            name = value[1:]
        return None

    for key in textures:
        target = resolve(key)
        if target is None:
            report("unresolved texture variable", f"#{key}", location)
        else:
            check_texture(res, target, location, atlas)
    for element in elements or []:
        name = element.get("name", "?")
        for face, data in element["faces"].items():
            if resolve(data["texture"].lstrip("#")) is None:
                report("unresolved face texture", data["texture"], f"{location} [{name}.{face}]")
            uv = data.get("uv")
            if uv and not all(0 <= c <= 16 for c in uv):
                report("face UV outside the texture", uv, f"{location} [{name}.{face}]")
        for corner in element["from"] + element["to"]:
            if not -16 <= corner <= 32:
                report("element outside -16..32", corner, f"{location} [{name}]")
    if elements and "particle" not in textures and "block/connector/small_light" not in location:
        report("no particle texture", "#particle", location)


def java_sources():
    for path in sorted(JAVA.rglob("*.java")):
        text = path.read_text("utf-8")
        text = re.sub(r"/\*.*?\*/", "", text, flags=re.S)
        yield path.relative_to(JAVA), re.sub(r"(?m)(?<!:)//.*$", "", text)


def registered(sources):
    """Registry names of blocks, blocks with items, items and fluids."""
    blocks, block_items, items, fluids = set(), set(), set(), set()
    for statement in sources["index/CABlocks.java"].split(";"):
        match = re.search(r'\.block\(\s*"(\w+)"', statement)
        if match:
            blocks.add(match[1])
            if re.search(r"\.item\(", statement):
                block_items.add(match[1])
    items.update(re.findall(r'\.item\(\s*"(\w+)"', sources["index/CAItems.java"]))
    fluids.update(re.findall(r'\.fluid\(\s*"(\w+)"', sources["index/CAFluids.java"]))
    items.update(f"{f}_bucket" for f in fluids)
    return blocks, block_items, items, fluids


def read_nbt(data):
    """Minimal NBT reader, enough for structure files."""
    if data[:2] == b"\x1f\x8b":
        data = gzip.decompress(data)
    offset = 0

    def take(fmt):
        nonlocal offset
        size = struct.calcsize(">" + fmt)
        value = struct.unpack_from(">" + fmt, data, offset)
        offset += size
        return value[0] if len(value) == 1 else value

    def string():
        nonlocal offset
        size = take("H")
        value = data[offset:offset + size].decode("utf-8", "replace")
        offset += size
        return value

    def payload(tag):
        nonlocal offset
        if tag in (1, 2, 3, 4, 5, 6):
            return take("bhiqfd"[tag - 1])
        if tag in (7, 11, 12):
            size = take("i")
            offset += size * {7: 1, 11: 4, 12: 8}[tag]
            return None
        if tag == 8:
            return string()
        if tag == 9:
            inner, size = take("b"), take("i")
            return [payload(inner) for _ in range(size)]
        result = {}
        while (inner := take("b")) != 0:
            name = string()
            result[name] = payload(inner)
        return result

    root = take("b")
    string()
    return payload(root)


def check_ponder(res, sources, lang, create_lang):
    scenes = sources["ponder/PonderScenes.java"]
    methods = {}
    for match in re.finditer(r"static void (\w+)\(SceneBuilder.*?(?=\n\tpublic static void |\Z)", scenes, re.S):
        methods[match[1]] = match[0]
    boards = re.findall(r'\.?addStoryBoard\(\s*(?:[\w.]+,\s*)?"([\w/]+)",\s*(\w+)::(\w+)', sources["index/CAPonders.java"])
    if not boards:
        report("checker", "no Ponder storyboards found", "index/CAPonders.java")
    for schematic, holder, method in boards:
        path = f"assets/{MOD}/ponder/{schematic}.nbt"
        data = res.read(path)
        if data is None:
            report("missing Ponder schematic", path, method)
        else:
            for entry in read_nbt(data).get("palette", []):
                namespace, name = split(entry["Name"])
                if namespace in (MOD, "create", "minecraft") and entry["Name"] != "minecraft:air" \
                        and not res.exists(f"assets/{namespace}/blockstates/{name}.json"):
                    report("unknown block in Ponder schematic", entry["Name"], path)
        if holder != "PonderScenes":
            continue  # The debug scene only exists in development and has no translations.
        body = methods[method]
        title = re.search(r'scene\.title\("(\w+)"', body)[1]
        texts = len(re.findall(r'\.text\(\s*"', body))
        for key in ["header"] + [f"text_{n + 1}" for n in range(texts)]:
            if f"{MOD}.ponder.{title}.{key}" not in lang:
                report("missing lang key", f"{MOD}.ponder.{title}.{key}", f"PonderScenes.{method}")
    for tag in re.findall(r'ResourceLocation (?:\w+) = CreateAddition\.asResource\("(\w+)"\)', sources["index/CAPonders.java"]):
        for key in (f"{MOD}.ponder.tag.{tag}", f"{MOD}.ponder.tag.{tag}.description"):
            if key not in lang:
                report("missing lang key", key, "index/CAPonders.java")


def check_lang(sources, lang, create_lang, blocks, items, fluids):
    for block in blocks:
        if f"block.{MOD}.{block}" not in lang:
            report("missing lang key", f"block.{MOD}.{block}", "index/CABlocks.java")
    for item in items:
        if f"item.{MOD}.{item}" not in lang:
            report("missing lang key", f"item.{MOD}.{item}", "index/CAItems.java")
    for fluid in fluids:
        if f"fluid.{MOD}.{fluid}" not in lang:
            report("missing lang key", f"fluid.{MOD}.{fluid}", "index/CAFluids.java")
    for path, text in sources.items():
        joined = re.sub(r'"\s*\+\s*CreateAddition\.MODID\s*\+\s*"', MOD, text)
        joined = re.sub(r'CreateAddition\.MODID\s*\+\s*"', f'"{MOD}', joined)
        # Every literal that looks like a key, not only arguments of translatable().
        for key in re.findall(rf'"((?:[a-zA-Z]+\.)?{MOD}\.[\w.]+)"', joined):
            if key.endswith(".") or key.startswith("com."):
                continue
            if key not in lang:
                report("missing lang key", key, path)
        for argument in re.findall(r'(?:CreateLang|Lang)\.translate(?:Direct)?\(\s*"([\w.]+)"\s*[,)]', text):
            if not argument.endswith(".") and f"create.{argument}" not in create_lang:
                report("missing Create lang key", f"create.{argument}", path)
    for kind, name in re.findall(r'(\w+)\.register\(\s*"(\w+)"', sources["index/CAEffects.java"]):
        if f"effect.{MOD}.{name}" not in lang:
            report("missing lang key", f"effect.{MOD}.{name}", kind)


def check_sounds(res, sources, lang):
    data = res.read(f"assets/{MOD}/sounds.json")
    defined = json.loads(data) if data else {}
    for name in re.findall(r'registerSoundEvent\("(\w+)"\)', sources["index/CASounds.java"]):
        if name not in defined:
            report("missing sound event", f"{MOD}:{name}", "index/CASounds.java")
    for name, event in defined.items():
        if "subtitle" in event and event["subtitle"] not in lang:
            report("missing lang key", event["subtitle"], f"sounds.json [{name}]")
        for sound in event["sounds"]:
            sound = sound if isinstance(sound, dict) else {"name": sound}
            if sound.get("type") != "event" and not res.exists(res.asset("sounds", sound["name"], ".ogg")):
                report("missing sound", sound["name"], f"sounds.json [{name}]")


def check_connected_textures(res, sources, atlas):
    text = sources["index/CASpriteShifts.java"]
    location = r'(?:ResourceLocation\.fromNamespaceAndPath\(\s*CreateAddition\.MODID\s*,|CreateAddition\.asResource\()\s*"([\w/]+)"\s*\)'
    shifts = re.findall(rf"getCT\(\s*(\w+)\s*,\s*{location}\s*,\s*{location}\s*\)", text)
    if len(shifts) != text.count("getCT("):
        report("checker", "could not parse every sprite shift", "index/CASpriteShifts.java")
    for kind, plain, connected in shifts:
        small = check_texture(res, f"{MOD}:{plain}", "index/CASpriteShifts.java", atlas)
        sheet = check_texture(res, f"{MOD}:{connected}", "index/CASpriteShifts.java", atlas)
        if small and sheet and sheet != tuple(side * SHEET_SIZE[kind] for side in small):
            report("bad connected-texture sheet", f"{connected} is {sheet}, {kind} needs {SHEET_SIZE[kind]}x{small}", plain)


def check_fluids(res, sources, atlas):
    for still, flow in re.findall(r'asResource\("(fluid/\w+)"\)\s*,\s*CreateAddition\.asResource\("(fluid/\w+)"\)',
                                  sources["index/CAFluids.java"]):
        for path, frame in ((still, 16), (flow, 32)):
            size = check_texture(res, f"{MOD}:{path}", "index/CAFluids.java", atlas)
            # The flowing sprite is sampled over half its width, so it is twice as wide.
            if size and (size[0] != frame or size[1] % frame):
                report("bad fluid texture size", f"{path} is {size}, needs {frame}x{frame}n", "index/CAFluids.java")


def own_atlas(res):
    sprites = set()
    data = res.read("assets/minecraft/atlases/blocks.json")
    for pack in OWN_PACKS:
        path = pack / "assets/minecraft/atlases/blocks.json"
        if path.is_file():
            data = path.read_bytes()
            for source in json.loads(data)["sources"]:
                if source["type"].split(":")[-1] == "single":
                    sprites.add(full(source.get("sprite", source["resource"])))
                    check_texture(res, source["resource"], "atlases/blocks.json")
    return sprites


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--create", type=Path, default=Path("/tmp/opencode/create-600/src"))
    parser.add_argument("--classpath", type=Path, default=Path("/tmp/opencode/cca-classpath"))
    parser.add_argument("-v", "--verbose", action="store_true", help="also list unused own files")
    args = parser.parse_args()

    jars = [Path(p) for p in args.classpath.read_text().strip().split(":") if p.endswith(".jar")] \
        if args.classpath.is_file() else []
    jars = [j for j in jars if j.is_file()]
    res = Resources(OWN_PACKS + [ROOT / "graft/src/main/resources"]
                    + [args.create / name / "resources" for name in ("main", "generated")], jars)
    for probe, hint in (("assets/minecraft/models/block/cube_all.json", "--classpath"),
                        ("assets/create/models/block/block.json", "--create")):
        if not res.exists(probe):
            sys.exit(f"Cannot find {probe}; pass {hint}")

    sources = {str(path): text for path, text in java_sources()}
    lang, create_lang = res.lang(MOD), res.lang("create")
    blocks, block_items, items, fluids = registered(sources)
    atlas, seen = own_atlas(res), set()

    for path in own_files("**/*.json"):
        try:
            json.loads(path.read_text("utf-8"))
        except ValueError as error:
            report("invalid JSON", error, path.relative_to(ROOT))
    for path in own_files("**/*.png"):
        if path.read_bytes()[:8] != b"\x89PNG\r\n\x1a\n":
            report("not a PNG", path.name, path.relative_to(ROOT))

    for block in blocks | fluids:
        if not res.exists(f"assets/{MOD}/blockstates/{block}.json"):
            report("missing blockstate", block, "index")
    for path in own_files(f"{MOD}/blockstates/*.json"):
        for model in re.findall(r'"model"\s*:\s*"([^"]+)"', path.read_text("utf-8")):
            check_model(res, model, f"blockstates/{path.name}", atlas, seen)
    for item in items | block_items:
        check_model(res, f"{MOD}:item/{item}", "index", atlas, seen)
    for path, text in sources.items():
        for factory, folder in (("block", "block"), ("entity", "entity")):
            if path == "index/CAPartials.java":
                for name in re.findall(rf'= {factory}\("([\w/]+)"\)', text):
                    check_model(res, f"{MOD}:{folder}/{name}", path, atlas, seen)
    used = set(seen)
    for path in own_files(f"{MOD}/models/**/*.json"):
        name = str(path).split(f"/{MOD}/models/")[1][:-5]
        check_model(res, f"{MOD}:{name}", "models", atlas, seen)

    check_connected_textures(res, sources, atlas)
    check_fluids(res, sources, atlas)
    check_sounds(res, sources, lang)
    check_ponder(res, sources, lang, create_lang)
    check_lang(sources, lang, create_lang, blocks, items, fluids)
    for name in re.findall(r'\.register\(\s*"(\w+)"', sources["index/CAEffects.java"]):
        check_texture(res, f"{MOD}:mob_effect/{name}", "index/CAEffects.java")
    icon = json.loads((OWN_PACKS[0] / "fabric.mod.json").read_text()).get("icon")
    if icon and not (OWN_PACKS[0] / icon).is_file():
        report("missing icon", icon, "fabric.mod.json")

    if args.verbose:
        for name in sorted(n for n in seen - used if n.startswith(MOD)):
            print(f"note: model not reached from a block, item or partial: {name}")
    total = sum(map(len, problems.values()))
    for kind in sorted(problems):
        print(f"\n{kind} ({len(problems[kind])})")
        grouped = defaultdict(list)
        for what, where in sorted(problems[kind]):
            grouped[what].append(where)
        for what, wheres in grouped.items():
            more = f" and {len(wheres) - 3} more" if len(wheres) > 3 else ""
            print(f"  {what}  <- {', '.join(wheres[:3])}{more}")
    if total:
        print(f"\nFAILED: {total} problems")
        return 1
    print(f"Assets OK: {len(blocks)} blocks, {len(items | block_items)} items, {len(fluids)} fluids, "
          f"{len(seen)} models, {len(lang)} lang keys")
    return 0


if __name__ == "__main__":
    sys.exit(main())
