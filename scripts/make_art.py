#!/usr/bin/env python3
"""Draw the textures and build the models that this port cannot take from upstream.

Upstream drew some of its art on top of Create's and Minecraft's protected assets.
Everything written here is original: shapes and colours are numbers in this file and
no image is ever read. The output is deterministic. Standard library only.

    python3 scripts/make_art.py
"""
import json
import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/createaddition"
MOD = "createaddition"


# --- canvas ---------------------------------------------------------------------------

def ramp(text):
    """A palette from darkest to lightest."""
    return [tuple(bytes.fromhex(c)) + (255,) for c in text.split()]


STEEL = ramp("17191e 24272d 353941 484d57 60666f 838993 acb1b7 d3d6d8")
BRASS = ramp("3a2212 5f3a18 8c5f28 b58439 d2a651 e8c672 f8e6a6")
COPPER = ramp("3b1a1a 6a2a27 9c4133 c7613f e18a5b f3b688 ffe2bd")
ELECTRUM = ramp("6d3f2b a9703c d79f55 efc873 fbe79a fffad0")
STONE = ramp("4b4b50 65656a 7c7c80 919194 a6a6a8 b9b9ba")
REDSTONE = ramp("2e0a0a 5a1010 9c1812 e0301c ff7a4a ffd0a0")
DIAMOND = ramp("0c3c44 15656a 249a98 4fd0c4 9df3e4 ecfffa")
BIOMASS = ramp("262613 41451f 5f6b2b 84923b adb757 d6dc8c")
STRAW = ramp("5a4326 86683a b18f50 d4b873 efdc9f")
CHOCOLATE = ramp("23100c 3b1c14 56291c 744030 96604a")
CREAM = ramp("b08a66 d8bc92 efdfba fdf6e0")
SPONGE = ramp("6b3e22 97612f bf8a45 dcae66 eecb8c")
COCOA_SPONGE = ramp("3a1f14 55301e 71442a 8c5a38")
HONEY = ramp("8a3f0c bd650f e58f17 f8b52c ffd95e fff0a6")
CLEAR = (0, 0, 0, 0)


class Image:
    def __init__(self, width, height=None):
        self.width, self.height = width, height or width
        self.rows = [[CLEAR] * self.width for _ in range(self.height)]

    def set(self, x, y, color):
        if 0 <= x < self.width and 0 <= y < self.height:
            self.rows[y][x] = color

    def get(self, x, y):
        return self.rows[y][x]

    def rect(self, x, y, w, h, color):
        for j in range(y, y + h):
            for i in range(x, x + w):
                self.set(i, j, color)

    def blit(self, other, x, y):
        for j in range(other.height):
            for i in range(other.width):
                if other.rows[j][i][3]:
                    self.set(x + i, y + j, other.rows[j][i])

    def plate(self, x, y, w, h, colors, mid=3, bevel=1):
        """Metal plate lit from the top left."""
        self.rect(x, y, w, h, colors[mid])
        for n in range(bevel):
            light, dark = colors[min(mid + 2 - n, len(colors) - 1)], colors[max(mid - 2 + n, 0)]
            self.rect(x + n, y + n, w - 2 * n, 1, light)
            self.rect(x + n, y + n, 1, h - 2 * n, light)
            self.rect(x + n, y + h - 1 - n, w - 2 * n, 1, dark)
            self.rect(x + w - 1 - n, y + n, 1, h - 2 * n, dark)
            self.set(x + n, y + h - 1 - n, colors[mid])
            self.set(x + w - 1 - n, y + n, colors[mid])

    def inset(self, x, y, w, h, colors, mid=1):
        """Recess: the shadow falls from the top left edge, the far edge catches light."""
        self.rect(x, y, w, h, colors[mid])
        self.rect(x, y, w, 1, colors[max(mid - 1, 0)])
        self.rect(x, y, 1, h, colors[max(mid - 1, 0)])
        self.rect(x + 1, y + h - 1, w - 1, 1, colors[mid + 1])
        self.rect(x + w - 1, y + 1, 1, h - 1, colors[mid + 1])

    def rivet(self, x, y, colors, mid=3):
        self.set(x, y, colors[min(mid + 3, len(colors) - 1)])

    def map(self, x, y, key, art):
        for j, row in enumerate(art.strip("\n").split("\n")):
            for i, char in enumerate(row):
                if char in key:
                    self.set(x + i, y + j, key[char])

    def save(self, name, meta=None):
        raw = b"".join(b"\0" + b"".join(bytes(p) for p in row) for row in self.rows)

        def chunk(tag, data):
            return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", zlib.crc32(tag + data))

        header = struct.pack(">IIBBBBB", self.width, self.height, 8, 6, 0, 0, 0)
        data = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", header) + chunk(b"IDAT", zlib.compress(raw, 9)) + chunk(b"IEND", b"")
        path = name if isinstance(name, Path) else ASSETS / f"textures/{name}.png"
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        if meta:
            path.with_suffix(".png.mcmeta").write_text(json.dumps(meta, indent=2) + "\n")


def winding(w, h, vertical=True, phase=0, wires=(5, 3, 1)):
    """Copper wire wound side by side. The wires run along the height when vertical."""
    image = Image(w, h)
    across, along = (w, h) if vertical else (h, w)
    for a in range(across):
        for b in range(along):
            tone = wires[(a + phase) % len(wires)]
            if tone > 1 and (b * 2 + a) % 12 < 2:
                tone += 1  # a glint that walks across the wires
            if b in (0, along - 1):
                tone = max(tone - 1, 0)
            image.set(*((a, b) if vertical else (b, a)), COPPER[min(tone, 6)])
    return image


def bearing(image, x, y, colors=STEEL):
    """6x6 bushing around a 4x4 shaft hole."""
    image.plate(x, y, 6, 6, colors, 4)
    for cx, cy in ((0, 0), (5, 0), (0, 5), (5, 5)):
        image.set(x + cx, y + cy, colors[2])
    image.rect(x + 1, y + 1, 4, 4, STEEL[0])
    image.rect(x + 2, y + 2, 2, 2, STEEL[1])


# --- machines -------------------------------------------------------------------------

def alternator():
    t = Image(32)
    # Rim around the housing. Only the outer two pixels are visible.
    t.plate(16, 16, 16, 16, STEEL, 3)
    t.blit(winding(14, 14, wires=(5, 2)), 17, 17)
    t.rect(18, 18, 12, 12, STEEL[1])
    # Stator: copper between two steel flanges.
    t.rect(3, 0, 10, 16, STEEL[3])
    t.rect(3, 0, 1, 16, STEEL[5])
    t.rect(12, 0, 1, 16, STEEL[2])
    t.blit(winding(8, 16, wires=(5, 3, 2, 4)), 4, 0)
    t.rect(4, 0, 1, 16, COPPER[1])
    # Housing plate with cooling slots and the shaft bushing.
    t.plate(2, 18, 12, 12, STEEL, 3)
    for y in (20, 27):
        t.rect(5, y, 6, 1, STEEL[1])
        t.rect(5, y + 1 if y == 20 else y - 1, 6, 1, STEEL[4])
    for x, y in ((3, 19), (12, 19), (3, 28), (12, 28)):
        t.rivet(x, y, STEEL)
    bearing(t, 5, 21, BRASS)
    # Housing edges.
    t.plate(30, 2, 2, 12, STEEL, 3)
    t.plate(16, 2, 2, 12, STEEL, 3)
    t.plate(18, 0, 12, 2, STEEL, 3)
    t.plate(18, 14, 12, 2, STEEL, 3)
    t.save("block/alternator/alternator")


def electric_motor():
    t = Image(32)
    # Coil end: three visible pixels around the core.
    t.plate(0, 0, 16, 16, BRASS, 3)
    t.rect(1, 1, 14, 14, STEEL[1])
    t.blit(winding(14, 1, wires=(5, 3)), 1, 1)
    t.blit(winding(14, 1, wires=(4, 2)), 1, 14)
    t.blit(winding(1, 14, vertical=False, wires=(5, 3)), 1, 1)
    t.blit(winding(1, 14, vertical=False, wires=(4, 2)), 14, 1)
    # Shaft side of the core.
    t.plate(3, 3, 10, 10, BRASS, 4)
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        t.set(x, y, STEEL[6])
    bearing(t, 5, 5)
    # Back panel. The speed display sits in the recess.
    t.plate(19, 3, 10, 10, BRASS, 4)
    t.inset(21, 5, 6, 6, STEEL, 1)
    for x, y in ((20, 4), (27, 4), (20, 11), (27, 11)):
        t.set(x, y, STEEL[6])
    # Coil rim: copper between brass flanges.
    t.rect(5, 16, 6, 16, BRASS[4])
    t.rect(10, 16, 1, 16, BRASS[2])
    t.blit(winding(4, 16, wires=(5, 2)), 6, 16)
    # Core side, 10 wide and 14 long.
    t.plate(19, 16, 10, 14, BRASS, 3)
    t.rect(20, 18, 8, 1, BRASS[1])
    t.rect(20, 27, 8, 1, BRASS[1])
    t.rect(20, 19, 8, 1, BRASS[5])
    t.rect(20, 28, 8, 1, BRASS[4])
    for y in (21, 23, 25):
        t.rect(21, y, 6, 1, STEEL[1])
        t.rect(21, y + 1, 6, 1, BRASS[5])
    t.save("block/electric_motor/brass_electric_motor")


def electric_pump():
    t = Image(32)
    # Pipe flange, 12x12.
    t.plate(0, 0, 12, 12, COPPER, 3)
    for x, y in ((1, 1), (10, 1), (1, 10), (10, 10)):
        t.set(x, y, BRASS[5])
    t.plate(2, 2, 8, 8, COPPER, 2)
    t.inset(3, 3, 6, 6, STEEL, 0)
    # Flange edge, stored on its side.
    for x, tone in ((13, 2), (14, 3), (15, 5)):
        t.rect(x, 0, 1, 12, COPPER[tone])
    t.rect(13, 0, 3, 1, COPPER[2])
    t.rect(13, 11, 3, 1, COPPER[2])
    # Housing side with an arrow that points to the outlet.
    t.plate(16, 3, 16, 6, STEEL, 3)
    for x in (17, 30):
        t.set(x, 4, STEEL[6])
        t.set(x, 7, STEEL[6])
    t.inset(20, 3, 8, 6, STEEL, 1)
    t.map(21, 3, {"y": BRASS[5], "o": BRASS[3]}, """
..yo..
.yyoo.
yyyooo
..yo..
..yo..
""")
    # Housing top and bottom.
    t.plate(16, 16, 16, 16, STEEL, 3)
    for x, y in ((17, 17), (30, 17), (17, 30), (30, 30)):
        t.rivet(x, y, STEEL)
    t.inset(18, 18, 12, 12, STEEL, 2)
    # Bellows: side 10x4, end 10x10.
    for y, tone in ((16, 4), (17, 2), (18, 4), (19, 1)):
        t.rect(0, y, 10, 1, COPPER[tone])
        t.set(0, y, COPPER[min(tone + 1, 6)])
        t.set(9, y, COPPER[max(tone - 1, 0)])
    t.plate(0, 20, 10, 10, COPPER, 3)
    t.save("block/electric_pump/block")


def servo_motor():
    t = Image(32)
    # Back plate.
    t.plate(16, 0, 16, 16, STEEL, 3)
    for x, y in ((17, 1), (30, 1), (17, 14), (30, 14)):
        t.rivet(x, y, STEEL)
    t.plate(19, 3, 10, 10, BRASS, 3)
    t.inset(21, 5, 6, 6, STEEL, 1)
    t.map(22, 6, {"c": COPPER[5], "d": COPPER[3]}, """
.cc.
c..d
c..d
.dd.
""")

    def side(x, y, mark, colors):
        """16x12 housing side, open end at the bottom row."""
        t.plate(x, y, 16, 12, STEEL, 3)
        t.rect(x, y + 10, 16, 1, BRASS[4])
        t.rect(x, y + 11, 16, 1, BRASS[2])
        t.set(x, y + 10, BRASS[6])
        for rx in (1, 14):
            t.rivet(x + rx, y + 1, STEEL)
            t.rivet(x + rx, y + 8, STEEL)
        t.inset(x + 4, y + 1, 8, 8, STEEL, 1)
        t.map(x + 5, y + 2, {"a": colors[5], "b": colors[3]}, mark)

    side(0, 4, """
.aaaa.
a....b
a.aa.b
a.bb.b
a....b
.bbbb.
""", BRASS)
    side(16, 20, """
..ab..
..ab..
aaabbb
aaabbb
..ab..
..ab..
""", COPPER)
    side(0, 20, """
......
......
aaaaaa
bbbbbb
......
......
""", DIAMOND)
    t.save("block/servo_motor/block")


def tesla_coil():
    t = Image(64)
    # Toroid: rim 12x4 and face 12x12.
    for y, tone in enumerate((5, 4, 3, 1)):
        t.rect(0, y, 12, 1, COPPER[tone])
    t.rect(2, 0, 3, 1, COPPER[6])
    t.rect(0, 0, 1, 4, COPPER[2])
    t.rect(11, 0, 1, 4, COPPER[1])
    t.plate(18, 2, 12, 12, COPPER, 3, 2)
    t.inset(21, 5, 6, 6, COPPER, 1)
    # Secondary: 4x10 rod wound with thin wire, 4x4 cap.
    t.blit(winding(4, 10, vertical=False, wires=(5, 2)), 28, 22)
    t.rect(28, 22, 4, 1, STEEL[5])
    t.rect(28, 31, 4, 1, STEEL[2])
    t.plate(28, 18, 4, 4, BRASS, 4)
    # Primary: 14x2 step and the 14x14 deck that shows inside the 16x16 top.
    t.rect(1, 20, 14, 1, COPPER[5])
    t.rect(1, 21, 14, 1, COPPER[2])
    t.plate(32, 16, 16, 16, BRASS, 3)
    t.plate(33, 17, 14, 14, STEEL, 3)
    for n, tone in ((2, 4), (3, 2)):
        t.rect(33 + n, 17 + n, 14 - 2 * n, 14 - 2 * n, COPPER[tone])
    t.rect(37, 21, 6, 6, STEEL[1])
    for x, y in ((34, 18), (45, 18), (34, 29), (45, 29)):
        t.rivet(x, y, STEEL)
    # Base side 16x10: brass frame, coil window in the middle.
    t.plate(0, 22, 16, 10, BRASS, 3)
    t.rect(1, 23, 14, 8, BRASS[4])
    t.inset(2, 24, 12, 6, STEEL, 1)
    t.blit(winding(10, 4, vertical=False, wires=(5, 3, 4, 2)), 3, 25)
    for x in (5, 10):
        t.rect(x, 24, 1, 6, STEEL[5])
    # Base underside with the discharge plate.
    t.plate(32, 0, 16, 16, BRASS, 3)
    t.inset(34, 2, 12, 12, STEEL, 1)
    t.plate(36, 4, 8, 8, COPPER, 3)
    t.plate(38, 6, 4, 4, COPPER, 4)
    t.save("block/tesla_coil/tesla_coil")


def digital_adapter():
    t = Image(16)
    t.plate(0, 0, 16, 16, BRASS, 3)
    t.rect(1, 1, 14, 14, BRASS[4])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.set(x, y, BRASS[1])
    t.inset(2, 2, 12, 12, STEEL, 1)
    t.plate(3, 3, 10, 7, STEEL, 2)
    t.rect(4, 4, 8, 5, DIAMOND[0])
    t.map(4, 4, {"g": DIAMOND[4], "d": DIAMOND[2]}, """
g.......
.g......
..g.ggg.
.g......
g..ddd..
""")
    for n, color in enumerate((REDSTONE[3], BRASS[5], DIAMOND[3])):
        t.set(4 + n * 2, 11, color)
        t.set(4 + n * 2, 12, STEEL[0])
    for x in (10, 11, 12):
        t.rect(x, 11, 1, 2, STEEL[4 if x % 2 else 2])
    t.save("block/digital_adapter/block")


def redstone_relay():
    for name, powered in (("redstone_relay_stone", False), ("redstone_relay_stone_on", True)):
        t = Image(16)
        t.plate(0, 0, 16, 16, STONE, 3)
        # Flagstone joints away from the parts.
        for x, y, w, h in ((1, 4, 14, 1), (1, 11, 14, 1), (5, 1, 1, 3), (10, 12, 1, 3)):
            t.rect(x, y, w, h, STONE[2])
        for x, y, w in ((1, 5, 14), (1, 12, 9), (11, 12, 4)):
            t.rect(x, y, w, 1, STONE[4])
        wire = REDSTONE[3] if powered else REDSTONE[1]
        glow = REDSTONE[4] if powered else REDSTONE[2]
        t.rect(2, 7, 12, 2, wire)
        for x in (3, 5, 10, 12):
            t.set(x, 7, glow)
        # Relay body in the middle.
        t.plate(6, 5, 4, 6, STEEL, 3)
        t.rect(7, 6, 2, 4, REDSTONE[4] if powered else REDSTONE[1])
        t.set(7, 6, REDSTONE[5] if powered else REDSTONE[2])
        t.set(8, 9, REDSTONE[3] if powered else REDSTONE[0])
        # Slab edge, used by the sides.
        t.rect(0, 14, 16, 1, STONE[4])
        t.rect(0, 15, 16, 1, STONE[1])
        t.save(f"block/redstone_relay/{name}")


# --- connected textures ---------------------------------------------------------------

def frame_tone(x, y, edges):
    """Distance to the nearest unconnected edge, and whether that edge is lit."""
    up, down, left, right = edges
    options = []
    if not up:
        options.append((y, True))
    if not left:
        options.append((x, True))
    if not down:
        options.append((15 - y, False))
    if not right:
        options.append((15 - x, False))
    return min(options, key=lambda o: (o[0], o[1])) if options else (99, True)


def accumulator_side(up, down, left, right):
    """Steel cells tied together by a copper bus bar, in a brass frame."""
    t = Image(16)
    shade = (0, 2, 4, 5, 4, 3, 2, 1)
    for y in range(16):
        for x in range(16):
            tone = shade[x % 8]
            color = STEEL[tone]
            band = {6: 1, 7: 0, 8: -1}.get(y)
            if band is not None:
                color = COPPER[max(0, min(6, tone + band))]
            elif y in (5, 13, 14, 1, 2):
                color = STEEL[max(tone - (2 if y in (13, 2) else 0), 0)]
            distance, lit = frame_tone(x, y, (up, down, left, right))
            if distance == 0:
                color = BRASS[5 if lit else 2]
            elif distance == 1:
                color = BRASS[4 if lit else 3]
            elif distance == 2:
                color = STEEL[0] if lit else STEEL[1]
            t.set(x, y, color)
    corner_rivets(t, up, down, left, right)
    return t


def corner_rivets(t, up, down, left, right):
    for x, y, on in ((1, 1, not up and not left), (14, 1, not up and not right),
                     (1, 14, not down and not left), (14, 14, not down and not right)):
        if on:
            t.set(x, y, BRASS[1])


def accumulator_top(up, down, left, right):
    """Steel lid with one copper terminal per block."""
    t = Image(16)
    t.rect(0, 0, 16, 16, STEEL[3])
    # Seams between connected blocks.
    if up:
        t.rect(0, 0, 16, 1, STEEL[4])
    if left:
        t.rect(0, 0, 1, 16, STEEL[4])
    if down:
        t.rect(0, 15, 16, 1, STEEL[2])
    if right:
        t.rect(15, 0, 1, 16, STEEL[2])
    for y in range(16):
        for x in range(16):
            distance, lit = frame_tone(x, y, (up, down, left, right))
            if distance == 0:
                t.set(x, y, BRASS[5 if lit else 2])
            elif distance == 1:
                t.set(x, y, BRASS[4 if lit else 3])
            elif distance == 2:
                t.set(x, y, STEEL[1] if lit else STEEL[4])
    t.inset(4, 4, 8, 8, STEEL, 1)
    t.plate(5, 5, 6, 6, COPPER, 3)
    t.rect(7, 7, 2, 2, COPPER[1])
    t.set(8, 8, COPPER[4])
    corner_rivets(t, up, down, left, right)
    return t


def rectangle_sheet(tile):
    """Layout of Create's AllCTTypes.RECTANGLE: column = left/right, row = up/down."""
    sheet = Image(64)
    for column, (left, right) in enumerate(((False, False), (False, True), (True, True), (True, False))):
        for row, (up, down) in enumerate(((False, True), (True, True), (True, False), (False, False))):
            sheet.blit(tile(up, down, left, right), column * 16, row * 16)
    return sheet


def modular_accumulator():
    folder = "block/modular_accumulator"
    for name, tile in (("block", accumulator_side), ("block_top", accumulator_top)):
        tile(False, False, False, False).save(f"{folder}/{name}")
        rectangle_sheet(tile).save(f"{folder}/{name}_connected")
    # Gauge: 10x8 dial face, bezel strips, needle.
    t = Image(32)
    face = ramp("a8987a cdbf9d e6dabb f3ebd3")
    t.rect(0, 0, 10, 8, face[2])
    t.rect(0, 0, 10, 1, face[0])
    t.rect(0, 1, 1, 7, face[1])
    ticks = ((1, 6, REDSTONE[3]), (1, 4, REDSTONE[3]), (2, 3, BRASS[3]), (3, 2, BRASS[3]), (4, 1, STEEL[2]),
             (5, 1, STEEL[2]), (6, 2, BIOMASS[3]), (7, 3, BIOMASS[3]), (8, 4, BIOMASS[2]), (8, 6, BIOMASS[2]))
    for x, y, color in ticks:
        t.set(x, y, color)
    t.rect(0, 7, 10, 1, STEEL[3])
    t.rect(1, 7, 8, 1, STEEL[2])
    t.rect(0, 8, 12, 1, BRASS[5])
    t.rect(0, 9, 12, 1, BRASS[3])
    t.rect(0, 10, 12, 1, BRASS[2])
    t.rect(12, 0, 1, 12, BRASS[5])
    t.rect(13, 0, 1, 12, BRASS[3])
    t.rect(14, 0, 1, 12, BRASS[2])
    t.rect(16, 0, 4, 1, REDSTONE[2])
    t.plate(16, 2, 2, 2, BRASS, 3)
    t.save(f"{folder}/gauge")

    def cube(*vertical):
        faces = {side: ("#side", (0, 0, 16, 16), 0, side) for side in ("north", "east", "south", "west")}
        faces.update({side: ("#top", (0, 0, 16, 16), 0, side) for side in vertical})
        return [box((0, 0, 0), (16, 16, 16), faces, "cells")]

    textures = {"side": f"{MOD}:{folder}/block", "top": f"{MOD}:{folder}/block_top", "particle": f"{MOD}:{folder}/block"}
    for name, vertical in (("middle", ()), ("top", ("up",)), ("bottom", ("down",)), ("single", ("up", "down"))):
        model(f"{folder}/block_{name}", textures, cube(*vertical), parent="minecraft:block/block")

    # The renderer puts x=14 on the tank wall and turns the dial around y=6, z=8.
    def px(x, y, w, h):
        return x / 2, y / 2, (x + w) / 2, (y + h) / 2

    strip, post = px(0, 9, 12, 1), px(13, 0, 1, 10)
    bezel = [
        box((14, 4, 3), (14.5, 12, 13), {"east": ("#gauge", px(0, 0, 10, 8))}, "face"),
        box((14, 12, 2), (15.5, 13, 14), {"east": ("#gauge", px(0, 8, 12, 1)), "up": ("#gauge", px(0, 8, 12, 1), 90),
                                         "down": ("#gauge", px(0, 10, 12, 1), 90),
                                         "north": ("#gauge", px(12, 0, 1, 1)), "south": ("#gauge", px(12, 0, 1, 1))}, "bezel_top"),
        box((14, 3, 2), (15.5, 4, 14), {"east": ("#gauge", px(0, 10, 12, 1)), "up": ("#gauge", strip, 90),
                                       "down": ("#gauge", px(0, 10, 12, 1), 90),
                                       "north": ("#gauge", px(14, 0, 1, 1)), "south": ("#gauge", px(14, 0, 1, 1))}, "bezel_bottom"),
        box((14, 4, 13), (15.5, 12, 14), {"east": ("#gauge", px(12, 0, 1, 8)), "north": ("#gauge", px(14, 0, 1, 8)),
                                         "south": ("#gauge", px(13, 0, 1, 8))}, "bezel_left"),
        box((14, 4, 2), (15.5, 12, 3), {"east": ("#gauge", px(14, 0, 1, 8)), "north": ("#gauge", px(13, 0, 1, 8)),
                                       "south": ("#gauge", px(12, 0, 1, 8))}, "bezel_right"),
    ]
    needle_uv, hub_uv = px(16, 0, 4, 1), px(16, 2, 2, 2)
    needle = [
        box((14.6, 5.5, 8), (14.9, 6.5, 12), {side: ("#gauge", needle_uv) for side in ("east", "up", "down")}
            | {"south": ("#gauge", px(16, 0, 1, 1))}, "needle"),
        box((14.6, 5, 7), (15.2, 7, 9), {side: ("#gauge", hub_uv) for side in ("east", "up", "down", "north", "south")}, "hub"),
    ]
    gauge = {"gauge": f"{MOD}:{folder}/gauge", "particle": f"{MOD}:{folder}/gauge"}
    model(f"{folder}/guage", gauge, bezel)
    model(f"{folder}/dial", gauge, needle)
    # In the inventory the gauge faces the viewer on both visible sides.
    parts = cube("up", "down")
    for turns in (0, 1, 2, 3):
        for part in bezel + needle:
            parts.append(turn_y(shift(part, (2, 0, 0)), turns))
    model(f"{folder}/item", textures | gauge | {"particle": textures["particle"]},
          parts, parent="minecraft:block/block", display={"gui": {"rotation": [30, 225, 0], "scale": [0.58] * 3}})


def casing_tile(c):
    """Copper frame around woven wire. c holds the eight neighbours as in Create's CTContext."""
    t = Image(16)
    for y in range(16):
        for x in range(16):
            over = (x // 2 + y // 2) % 2
            tone = (4, 2)[x % 2 if over else y % 2]
            t.set(x, y, COPPER[tone] if (x // 2 + y // 2) % 4 else COPPER[tone + 1])
    for y in range(16):
        for x in range(16):
            distance, lit = frame_tone(x, y, (c["up"], c["down"], c["left"], c["right"]))
            for key, cx, cy, light in (("tl", x, y, True), ("tr", 15 - x, y, False), ("bl", x, 15 - y, False), ("br", 15 - x, 15 - y, False)):
                vertical, horizontal = c["up" if key[0] == "t" else "down"], c["left" if key[1] == "l" else "right"]
                if vertical and horizontal and not c[key] and max(cx, cy) < distance:
                    distance, lit = max(cx, cy), light
            if distance < 3:
                t.set(x, y, (STEEL[5 if lit else 2], STEEL[4 if lit else 3], STEEL[0])[distance])
    for key, x, y in (("tl", 1, 1), ("tr", 14, 1), ("bl", 1, 14), ("br", 14, 14)):
        if not c["up" if key[0] == "t" else "down"] and not c["left" if key[1] == "l" else "right"]:
            t.set(x, y, STEEL[7])
    return t


def omnidirectional_index(c):
    """Tile index of Create's AllCTTypes.OMNIDIRECTIONAL for a set of neighbours."""
    borders = [c["up"], c["down"], c["left"], c["right"]].count(False)
    x = c["up"] + 2 * c["down"]
    y = c["left"] + 2 * c["right"]
    if borders == 0:
        x += c["tr"] + 2 * c["tl"]
        y += 2 * c["br"] + c["bl"]
    if borders == 1:
        first, second, row = {"right": ("bl", "tl", 4), "left": ("br", "tr", 5), "down": ("tl", "tr", 6),
                              "up": ("bl", "br", 7)}[next(k for k in ("right", "left", "down", "up") if not c[k])]
        if c[first] or c[second]:
            x, y = -1 + c[first] + 2 * c[second], row
    if borders == 2 and any(c[a] and c[b] and c[d] for a, b, d in
                            (("up", "left", "tl"), ("down", "left", "bl"), ("up", "right", "tr"), ("down", "right", "br"))):
        x += 3
    return x + 8 * y


def copper_wire_casing():
    keys = ("up", "down", "left", "right", "tl", "tr", "bl", "br")
    folder = "block/copper_wire_casing"
    casing_tile(dict.fromkeys(keys, False)).save(f"{folder}/block")
    sheet = Image(128)
    for bits in range(256):
        c = {key: bool(bits >> n & 1) for n, key in enumerate(keys)}
        # A diagonal only shows when both of its sides are connected.
        for key in keys[4:]:
            c[key] &= c["up" if key[0] == "t" else "down"] and c["left" if key[1] == "l" else "right"]
        index = omnidirectional_index(c)
        sheet.blit(casing_tile(c), index % 8 * 16, index // 8 * 16)
    sheet.save(f"{folder}/block_connected")


# --- portable energy interface --------------------------------------------------------

def portable_energy_interface():
    folder = "block/portable_energy_interface"
    size = 64
    t = Image(size)
    regions = {}

    def region(name, x, y, w, h):
        regions[name] = tuple(v * 16 / size for v in (x, y, x + w, y + h))
        return x, y, w, h

    # Mounting plate.
    t.plate(*region("plate_side", 0, 0, 16, 3), BRASS, 3)
    x, y, w, h = region("plate", 0, 48, 16, 16)
    t.plate(x, y, w, h, BRASS, 3)
    t.inset(x + 2, y + 2, 12, 12, STEEL, 2)
    for rx, ry in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.set(x + rx, y + ry, BRASS[1])
    # Induction coil, wound around the mast.
    x, y, w, h = region("coil_side", 0, 4, 12, 5)
    t.blit(winding(w, h, vertical=False, wires=(5, 3)), x, y)
    x, y, w, h = region("coil_top", 16, 48, 12, 12)
    for n in range(4):
        t.rect(x + n, y + n, w - 2 * n, h - 2 * n, COPPER[5 if n % 2 else 3])
    t.rect(x + 4, y + 4, 4, 4, STEEL[1])
    # Posts that hold the coil.
    t.plate(*region("post", 0, 10, 2, 5), STEEL, 3)
    t.plate(*region("post_top", 4, 10, 2, 2), STEEL, 4)
    # Collar around the mast.
    t.plate(*region("collar_side", 16, 0, 8, 2), BRASS, 4)
    x, y, w, h = region("collar_top", 28, 48, 8, 8)
    t.plate(x, y, w, h, BRASS, 4)
    t.rect(x + 1, y + 1, 6, 6, STEEL[0])
    # Telescope: outer tube with three rings, then the inner rod.
    for name, x, lit in (("tube", 0, False), ("tube_powered", 8, True)):
        region(name, x, 16, 6, 12)
        for i, tone in enumerate((4, 5, 4, 3, 2, 1)):
            t.rect(x + i, 16, 1, 12, STEEL[tone])
        t.rect(x, 16, 6, 1, STEEL[5])
        t.rect(x, 27, 6, 1, STEEL[1])
        for y in (18, 21, 24):
            colors = ELECTRUM if lit else COPPER
            for i, tone in enumerate((4, 5, 5, 4, 3, 3) if lit else (3, 4, 4, 3, 2, 1)):
                t.set(x + i, y, colors[tone])
                t.set(x + i, y + 1, colors[max(tone - (1 if lit else 2), 0)])
    region("tube_end", 16, 4, 6, 6)
    t.plate(16, 4, 6, 6, STEEL, 4)
    region("rod", 16, 16, 4, 10)
    for i, tone in enumerate((5, 6, 4, 2)):
        t.rect(16 + i, 16, 1, 10, STEEL[tone])
    # Head: brass tray with an insulating rim and the copper contact.
    x, y, w, h = region("head_side", 0, 32, 14, 3)
    t.plate(x, y, w, h, BRASS, 3)
    t.rect(x + 1, y + 1, w - 2, 1, STEEL[1])
    x, y, w, h = region("head_top", 0, 36, 14, 12)
    regions["head_top"] = tuple(v * 16 / size for v in (36, 32, 50, 46))
    x, y, w, h = 36, 32, 14, 14
    t.plate(x, y, w, h, BRASS, 4)
    t.inset(x + 1, y + 1, 12, 12, STEEL, 1)
    t.plate(x + 2, y + 2, 10, 10, STEEL, 3)
    for rx, ry in ((3, 3), (10, 3), (3, 10), (10, 10)):
        t.rivet(x + rx, y + ry, STEEL)
    regions["head_bottom"] = tuple(v * 16 / size for v in (50, 32, 64, 46))
    t.plate(50, 32, 14, 14, BRASS, 2)
    t.inset(52, 34, 10, 10, STEEL, 1)
    t.plate(*region("contact_side", 28, 0, 6, 2), COPPER, 3)
    x, y, w, h = region("contact_top", 36, 48, 6, 6)
    t.plate(x, y, w, h, COPPER, 4)
    t.rect(x + 2, y + 2, 2, 2, COPPER[6])
    t.rect(0, 36, 14, 12, CLEAR)
    t.save(f"{folder}/interface")

    def part(name, low, high, side, up=None, down=None, cull_down=False):
        faces = {d: ("#0", regions[side]) for d in ("north", "east", "south", "west")} if side else {}
        if up:
            faces["up"] = ("#0", regions[up])
        if down:
            faces["down"] = ("#0", regions[down], 0, "down") if cull_down else ("#0", regions[down])
        return box(low, high, faces, name)

    base = [part("plate", (0, 0, 0), (16, 3, 16), "plate_side", "plate", "plate", True),
            part("coil", (2, 3, 2), (14, 8, 14), "coil_side", "coil_top"),
            part("collar", (4, 8, 4), (12, 10, 12), "collar_side", "collar_top")]
    for n, (x, z) in enumerate(((1, 1), (13, 1), (1, 13), (13, 13))):
        base.append(part(f"post_{n}", (x, 3, z), (x + 2, 8, z + 2), "post", "post_top"))
    # The renderer lifts the middle by 6 plus half the extension, the top by all of it.
    # At an extension of 16 the tube still reaches into the collar and around the rod.
    middle = [part("tube", (5, -5, 5), (11, 7, 11), "tube", "tube_end", "tube_end")]
    lit = [part("tube", (5, -5, 5), (11, 7, 11), "tube_powered", "tube_end", "tube_end")]
    top = [part("rod", (6, 1, 6), (10, 11, 10), "rod"),
           part("head", (1, 11, 1), (15, 14, 15), "head_side", "head_top", "head_bottom"),
           part("contact", (5, 14, 5), (11, 16, 11), "contact_side", "contact_top")]
    textures = {"0": f"{MOD}:{folder}/interface", "particle": f"{MOD}:{folder}/interface"}
    model(f"{folder}/block", textures, base, parent="minecraft:block/block")
    model(f"{folder}/block_middle", textures, middle)
    model(f"{folder}/block_middle_powered", textures, lit)
    model(f"{folder}/block_top", textures, top)
    model(f"{folder}/item", textures, base + [shift(p, (0, 6, 0)) for p in middle] + top, parent="minecraft:block/block")


# --- straw hat of the liquid blaze burner ---------------------------------------------

def liquid_hat():
    size = 64
    t = Image(size)
    red = ramp("3f0f16 6b1a20 97272a bd3a34 da5d4a f0937a")
    can = ramp("3a4048 6b737c a4acb3 d5dadd f4f6f6")
    regions = {}

    def region(name, x, y, w, h):
        regions[name] = tuple(v * 16 / size for v in (x, y, x + w, y + h))
        return x, y, w, h

    x, y, w, h = region("brim_side", 0, 0, 11, 1)
    t.rect(x, y, w, h, red[2])
    x, y, w, h = region("brim", 0, 2, 11, 11)
    t.plate(x, y, w, h, red, 3)
    x, y, w, h = region("dome_side", 12, 0, 9, 3)
    t.rect(x, y, w, 1, red[4])
    t.rect(x, y + 1, w, 1, red[3])
    t.rect(x, y + 2, w, 1, red[1])
    x, y, w, h = region("dome", 12, 4, 9, 9)
    t.plate(x, y, w, h, red, 4)
    t.rect(x + 1, y + 1, 2, 1, red[5])
    x, y, w, h = region("ridge_side", 22, 0, 9, 1)
    t.rect(x, y, w, h, red[3])
    x, y, w, h = region("ridge", 22, 2, 3, 9)
    t.rect(x, y, w, h, red[4])
    t.rect(x, y, 1, h, red[5])
    t.rect(x + 2, y, 1, h, red[3])
    # Drink can, 3x5.
    x, y, w, h = region("can_side", 26, 2, 3, 5)
    for i, tone in enumerate((4, 3, 2)):
        t.set(x + i, y, can[tone])
        t.set(x + i, y + 4, can[tone - 1])
        for j in (1, 2, 3):
            t.set(x + i, y + j, BRASS[tone + 1])
        t.set(x + i, y + 2, COPPER[tone])
    x, y, w, h = region("can_end", 30, 2, 3, 3)
    t.plate(x, y, w, h, can, 3)
    t.set(x + 1, y + 1, can[0])
    # Straw with red stripes.
    x, y, w, h = region("straw", 34, 0, 1, 12)
    for j in range(h):
        t.set(x, y + j, red[3] if j % 3 == 2 else can[4 if j % 3 == 0 else 3])
    region("straw_end", 34, 0, 1, 1)
    t.save("entity/liquid_hat")

    def part(name, low, high, side, top, bottom=None):
        faces = {d: ("#0", regions[side]) for d in ("north", "east", "south", "west")}
        faces["up"] = ("#0", regions[top])
        faces["down"] = ("#0", regions[bottom or top])
        return box(low, high, faces, name)

    # Origin is the middle of the blaze's head, 2 below its top. The face looks to +z.
    parts = [part("brim", (-5.5, 1, -5.5), (5.5, 2, 5.5), "brim_side", "brim"),
             part("dome", (-4.5, 2, -4.5), (4.5, 5, 4.5), "dome_side", "dome"),
             part("ridge", (-1.5, 5, -4.5), (1.5, 6, 4.5), "ridge_side", "ridge")]

    def straw(name, low, high, axis):
        length = high[axis] - low[axis]
        u0, v0, u1, _ = regions["straw"]
        strip = (u0, v0, u1, v0 + length * 16 / size)
        cap = ("#0", regions["straw_end"])
        faces = {}
        for side, normal in (("north", 2), ("south", 2), ("east", 0), ("west", 0), ("up", 1), ("down", 1)):
            along_v = axis == 1 or (axis == 2 and normal == 1)
            faces[side] = cap if normal == axis else ("#0", strip, 0 if along_v else 90)
        return box(low, high, faces, name)

    for side, x in (("left", -7.5), ("right", 4.5)):
        inner = x + 1
        parts.append(part(f"can_{side}", (x, 2, -1.5), (x + 3, 7, 1.5), "can_side", "can_end"))
        parts.append(straw(f"straw_{side}_rise", (inner, 7, -0.5), (inner + 1, 9, 0.5), 1))
        parts.append(straw(f"straw_{side}_reach", (inner, 8, 0.5), (inner + 1, 9, 6.5), 2))
        parts.append(straw(f"straw_{side}_drop", (inner, -4, 5.5), (inner + 1, 8, 6.5), 1))
        low, high = ((inner + 1, -0.5) if side == "left" else (0.5, inner))
        parts.append(straw(f"straw_{side}_sip", (low, -4, 5.5), (high, -3, 6.5), 0))
    parts.append(straw("straw_mouth", (-0.5, -4, 4), (0.5, -3, 6.5), 2))
    model("entity/liquid_hat", {"0": f"{MOD}:entity/liquid_hat", "particle": f"{MOD}:entity/liquid_hat"}, parts)


# --- cakes, biomass, small blocks -----------------------------------------------------

def cakes():
    drips = (3, 4, 3, 2, 3, 5, 4, 2, 2, 3, 4, 3, 2, 4, 3, 2)
    for name, icing, sponge, mid in (("chocolate_cake", CHOCOLATE, COCOA_SPONGE, 2), ("honey_cake", HONEY, SPONGE, 3)):
        for inner in (False, True):
            t = Image(16)
            for y in range(8, 16):
                for x in range(16):
                    depth = y - 8
                    top = len(sponge) - 1
                    color = sponge[top - 1 if not inner else top]
                    if depth == 4:
                        color = CREAM[2 if not inner else 3]
                    elif depth == 5:
                        color = sponge[top - 2 if not inner else top - 1]
                    elif depth == 7:
                        color = sponge[0 if not inner else 1]
                    elif (x * 5 + y * 3) % 11 == 0:
                        color = sponge[top - 2]  # crumb
                    if inner:
                        if depth == 0:
                            color = icing[mid]
                        elif depth == 1:
                            color = icing[mid - 1]
                    elif depth < drips[x]:
                        color = icing[mid + 1 if depth == 0 else mid]
                        if depth == drips[x] - 1:
                            color = icing[mid - 1]
                        elif x and drips[x - 1] <= depth:
                            color = icing[mid + 1]
                    t.set(x, y, color)
            t.save(f"block/{name}/{'inner' if inner else 'side'}")
        t = Image(16)
        t.plate(1, 1, 14, 14, icing, mid, 1)
        if name == "chocolate_cake":
            for y in range(2, 14):
                for x in range(2, 14):
                    if (x + y) % 6 == 0:
                        t.set(x, y, icing[mid + 2])
                    elif (x + y) % 6 == 1:
                        t.set(x, y, icing[mid - 1])
            for x, y in ((3, 3), (10, 3), (3, 10), (10, 10)):
                t.rect(x, y, 3, 3, CREAM[2])
                t.rect(x, y, 2, 2, CREAM[3])
                t.set(x + 2, y + 2, CREAM[1])
                t.set(x + 1, y + 1, icing[0])
        else:
            comb = ("..##..", ".#..#.", "#....#", "#....#", ".#..#.")
            for y in range(2, 14):
                for x in range(2, 14):
                    row = (y - 2) % 8
                    if row < 5:
                        wall = comb[row][(x - 2) % 6] == "#"
                    else:
                        wall = comb[(1, 2, 3)[row - 5] if False else (row - 5 + 2) % 5][(x - 2 + 3) % 6] == "#"
                    t.set(x, y, icing[1] if wall else icing[4])
        t.save(f"block/{name}/top")


def biomass_pellet_block():
    def pellets(t, x0, y0, w, h):
        for y in range(h):
            for x in range(w):
                row = y // 3
                px, py = (x + (row % 2) * 2) % 5, y % 3
                tone = ((4, 5, 4, 3, 1), (3, 4, 3, 2, 1), (2, 2, 2, 1, 0))[py][px]
                t.set(x0 + x, y0 + y, BIOMASS[tone])

    folder = "block/biomass_pellet_block"
    t = Image(16)
    pellets(t, 0, 0, 16, 16)
    for y in (0, 14):
        t.rect(0, y, 16, 1, STRAW[3 if y == 0 else 2])
        t.rect(0, y + 1, 16, 1, STRAW[0])
    for x in (3, 11):
        t.rect(x, 0, 1, 16, COPPER[4])
        t.rect(x + 1, 0, 1, 16, COPPER[2])
        t.set(x, 7, COPPER[6])
    t.save(f"{folder}/side")
    t = Image(16)
    t.plate(0, 0, 16, 16, STRAW, 2)
    t.rect(1, 1, 14, 14, STRAW[0])
    pellets(t, 2, 2, 12, 12)
    for x in (3, 11):
        t.rect(x, 0, 1, 16, COPPER[4])
        t.rect(x + 1, 0, 1, 16, COPPER[2])
    t.save(f"{folder}/top")
    t = Image(16)
    for n in range(4):
        t.plate(0, n * 4, 16, 4, STRAW, 2)
        t.rect(3 + n * 2, n * 4 + 2, 4, 1, STRAW[1])
    for x in (3, 11):
        t.rect(x, 0, 1, 16, COPPER[4])
        t.rect(x + 1, 0, 1, 16, COPPER[2])
    t.save(f"{folder}/bottom")
    model(f"{folder}/block", {name: f"{MOD}:{folder}/{name}" for name in ("bottom", "top", "side")},
          parent="minecraft:block/cube_bottom_top")


def festive_light():
    """The renderer tints this bulb, so it has to be close to white."""
    t = Image(16)
    grey = ramp("9a9a9a c8c8c8 e6e6e6 ffffff")
    t.plate(0, 0, 4, 4, grey, 2)
    t.rect(1, 1, 2, 2, grey[3])
    t.save("block/connector/festive_light")
    face = ("#0", (0, 0, 4, 4))
    model("block/connector/small_light", {"0": f"{MOD}:block/connector/festive_light", "particle": "#0"},
          [box((-0.5, -0.5, -0.5), (0.5, 0.5, 0.5), {s: face for s in SIDES}, "bulb")])


# --- fluids ---------------------------------------------------------------------------

def fluid(name, colors):
    """Oil: broad flat tones with thin bright lines. Tiles over 16 pixels and loops over 16 frames."""
    frames, turn = 16, 2 * math.pi / 16

    def tone(height, line):
        if abs(line) < 0.10 and height > 0:
            return 4
        return 3 if height > 0.75 else 2 if height > -0.35 else 1 if height > -1.05 else 0

    still = Image(16, 16 * frames)
    for f in range(frames):
        for y in range(16):
            for x in range(16):
                a = math.sin(turn * (x + f) + 1.3 * math.sin(turn * (y - f)))
                b = math.sin(turn * (y + 2 * x - f) + 0.9 * math.sin(turn * (x + f) + 2.0))
                still.set(x, y + f * 16, colors[tone(a + 0.8 * b, a - b)])
    still.save(f"fluid/{name}_still", {"animation": {"frametime": 4}})
    flow = Image(32, 32 * frames)
    for f in range(frames):
        for y in range(32):
            for x in range(32):
                v = y - f
                a = math.sin(turn * 2 * x + 0.9 * math.sin(turn * v))
                b = math.sin(turn * (x + v) + 1.1 * math.sin(turn * (2 * x - v) + 1.0))
                flow.set(x, y + f * 32, colors[tone(a + 0.8 * b, a - b)])
    flow.save(f"fluid/{name}_flow", {"animation": {"frametime": 2}})
    # Only the liquid: the bucket itself comes from Minecraft at runtime.
    t = Image(16)
    t.map(3, 3, dict(zip("01234", colors)), """
1112222211
2224322221
..222211..
""")
    t.set(6, 4, colors[4])
    t.save(f"item/{name}_bucket_fluid")
    path = f"item/{name}_bucket"
    model(path, {"layer0": "minecraft:item/bucket", "layer1": f"{MOD}:item/{name}_bucket_fluid"},
          parent="minecraft:item/generated", root=ROOT / "src/generated/resources/assets/createaddition")


# --- items ----------------------------------------------------------------------------

def capacitor():
    t = Image(16)
    shade = (0, 5, 7, 5, 4, 3, 2, 0)
    for y in range(3, 12):
        for i, tone in enumerate(shade):
            color = STEEL[tone]
            if y in (5, 6, 7) and 0 < i < 7:
                color = COPPER[(0, 5, 6, 5, 4, 3, 2)[i] - (y == 7)]
            t.set(4 + i, y, color)
    t.rect(5, 1, 6, 1, STEEL[0])
    t.rect(4, 2, 1, 1, STEEL[0])
    t.rect(11, 2, 1, 1, STEEL[0])
    t.rect(5, 2, 6, 1, STEEL[6])
    t.rect(6, 2, 2, 1, STEEL[7])
    t.rect(5, 3, 6, 1, STEEL[3])
    t.rect(4, 11, 8, 1, STEEL[0])
    t.rect(5, 11, 6, 1, STEEL[2])
    t.rect(5, 12, 6, 1, STEEL[0])
    for x, length in ((6, 3), (9, 2)):
        t.rect(x, 12, 1, length, BRASS[5])
        t.rect(x + 1, 12, 1, length, BRASS[2])
    t.save("item/capacitor")


def small_items():
    def item(name, key, art):
        t = Image(16)
        t.map(0, 0, key, art)
        t.save(f"item/{name}")

    bio = dict(zip("kdmglh", BIOMASS)) | {"b": STRAW[1], "t": STRAW[2]}
    item("biomass", bio, """
................
.........kk.....
........klgk....
...kk..kglgk....
..klgk.kgmdk....
..kglgkkmdk.....
...kmgdkdkkk....
...kkdmkklhgk...
..ktlgbkkgmbgk..
.kglmbgltgdglbk.
.kgmtdmgmbtmgmk.
kmbdgltbdmgdbmdk
kdmgbmdgmbdmtddk
.kddmdbddmddbdk.
..kkkkkkkkkkkk..
""")
    item("biomass_pellet", bio, """
................
................
......kkkk......
.....klhhgk.....
.....kmllmdk....
.....kgmmgdk....
.....kglgmdk....
...kkkmgmddkkk..
..klhhkdddklhhgk
..kmllmdkkkmllmk
..kgmmgdk.kgmmgk
..kglgmdk.kglgmk
..kmgmddk.kmgmdk
...kdddk...kddk.
....kkk.....kk..
""")
    sheet = {"k": ELECTRUM[0], "d": ELECTRUM[1], "m": ELECTRUM[2], "l": ELECTRUM[3], "h": ELECTRUM[4], "w": ELECTRUM[5]}
    item("electrum_sheet", sheet, """
................
................
................
........kkkkk...
.....kkkhhhllk..
..kkkhwwhhhlllk.
.khhwwwhhhllllmk
.khwwhhhhllllmmk
.klhhhhllllmmmdk
..klhhllllmmmddk
..kllllmmmmddkk.
...klmmmmddkk...
...kdmddkkk.....
....kkkk........
""")
    # Sandpaper: diamond grit on a paper sheet, one corner curling up.
    t = Image(16)
    for y in range(2, 14):
        for x in range(2, 14):
            if x + y > 23:
                continue
            tone = 3 if x + y < 11 else 2
            if (x * 7 + y * 5) % 13 == 0:
                tone = 5
            elif (x * 7 + y * 5) % 13 in (4, 9):
                tone -= 1
            if x == 2 or y == 2:
                tone = 4
            t.set(x, y, DIAMOND[tone])
    for n in range(12):
        t.set(2 + n, 1, DIAMOND[0])
        t.set(1, 2 + n, DIAMOND[0])
        if n < 9:
            t.set(14, 2 + n, DIAMOND[0])
            t.set(2 + n, 14, DIAMOND[0])
    t.map(9, 9, {"k": STRAW[0], "d": STRAW[1], "m": STRAW[3], "l": STRAW[4]}, """
..kkkk
.klmk.
klmk..
kmk...
kk....
""")
    t.save("item/diamond_grit_sandpaper")


def cake_items():
    """Square cakes in a 2:1 projection, the way the blocks look."""
    def draw(name, height, top, left, right, outline):
        t = Image(16)
        y0 = 1 + (7 - height) // 2 + 1
        for x in range(1, 15):
            # Rhombus from (1, y0+3) over (7.5, y0) to (14, y0+3).
            column = x - 1 if x < 8 else 14 - x
            upper, lower = y0 + 3 - column // 2, y0 + 3 + column // 2
            for y in range(upper, lower + 1):
                t.set(x, y, top(x, y - y0, column, y == upper, y == lower))
            for d in range(1, height + 1):
                t.set(x, lower + d, (left if x < 8 else right)(x, d))
            t.set(x, upper - 1, outline)
            t.set(x, lower + height + 1, outline)
        for y in range(y0 + 3, y0 + 4 + height):
            t.set(0, y, outline)
            t.set(15, y, outline)
        t.save(f"item/{name}")

    dough = ramp("a88754 cfb07a e6cf9d f4e4bd fdf5dc")
    baked = ramp("5c3216 8a5122 b57633 d79c50 efc27a")
    for name, colors in (("cake_base", dough), ("cake_base_baked", baked)):
        draw(name, 4, lambda x, y, c, first, last, k=colors: k[4 if first else 3 if (x * 3 + y * 5) % 9 else 2],
             lambda x, d, k=colors: k[2 if d < 4 else 1], lambda x, d, k=colors: k[1 if d < 4 else 0],
             ramp("6b5230")[0] if name == "cake_base" else ramp("3a1d0d")[0])

    drips = (0, 2, 3, 2, 1, 2, 3, 2, 2, 3, 2, 1, 2, 3, 2, 1)
    for name, icing, sponge, mid in (("chocolate_cake", CHOCOLATE, COCOA_SPONGE, 2), ("honey_cake", HONEY, SPONGE, 3)):
        def top(x, y, column, first, last, icing=icing, mid=mid, name=name):
            if name == "chocolate_cake":
                if (x, y) in ((7, 1), (8, 1), (4, 3), (3, 3), (11, 3), (12, 3), (7, 5), (8, 5)):
                    return CREAM[3 if x % 2 else 2]
                return icing[mid + 1 if first or (x + y) % 5 == 0 else mid]
            return icing[1] if (x + 2 * y) % 5 == 0 and not first and not last else icing[mid + 1 if (x + y) % 2 else mid + 2]

        def wall(dim, icing=icing, sponge=sponge, mid=mid):
            def paint(x, d):
                if d <= drips[x]:
                    return icing[mid - dim]
                if d == 4:
                    return CREAM[2 - dim]
                return sponge[len(sponge) - 1 - dim - (d == 5)]
            return paint

        draw(name, 5, top, wall(0), wall(1), ramp("1d0c08")[0] if name == "chocolate_cake" else ramp("5a2a0c")[0])


# --- models ---------------------------------------------------------------------------

SIDES = ("north", "east", "south", "west", "up", "down")


def clean(value):
    value = round(value, 4)
    return int(value) if value == int(value) else value


def box(low, high, faces, name):
    """faces: side -> (texture, uv[, rotation[, cullface]])"""
    result = {"name": name, "from": [clean(v) for v in low], "to": [clean(v) for v in high], "faces": {}}
    for side in SIDES:
        if side in faces:
            texture, uv, rotation, cull = (tuple(faces[side]) + (0, None))[:4] if len(faces[side]) < 4 else faces[side]
            face = {"uv": [clean(v) for v in uv], "texture": texture}
            if rotation:
                face["rotation"] = rotation
            if cull:
                face["cullface"] = cull
            result["faces"][side] = face
    return result


def shift(element, by):
    return element | {end: [clean(v + d) for v, d in zip(element[end], by)] for end in ("from", "to")}


def corners(element, side):
    """Corner order of a face in Minecraft's FaceInfo."""
    (a, b, c), (d, e, f) = element["from"], element["to"]
    return {"down": [(a, b, f), (a, b, c), (d, b, c), (d, b, f)], "up": [(a, e, c), (a, e, f), (d, e, f), (d, e, c)],
            "north": [(d, e, c), (d, b, c), (a, b, c), (a, e, c)], "south": [(a, e, f), (a, b, f), (d, b, f), (d, e, f)],
            "west": [(a, e, c), (a, b, c), (a, b, f), (a, e, f)], "east": [(d, e, f), (d, b, f), (d, b, c), (d, e, c)]}[side]


def uv_corners(uv, rotation):
    points = [(uv[0], uv[1]), (uv[0], uv[3]), (uv[2], uv[3]), (uv[2], uv[1])]
    return [points[(i + rotation // 90) % 4] for i in range(4)]


def rotate(element, point, sides):
    """Turn an element by quarter turns. point maps a position, sides maps old to new face names."""
    ends = [point(element["from"]), point(element["to"])]
    result = element | {"from": [clean(min(p)) for p in zip(*ends)], "to": [clean(max(p)) for p in zip(*ends)], "faces": {}}
    for old, face in element["faces"].items():
        new = sides.get(old, old)
        wanted = dict(zip((tuple(map(clean, point(p))) for p in corners(element, old)), uv_corners(face["uv"], face.get("rotation", 0))))
        u0, v0, u1, v1 = face["uv"]
        for uv in ([u0, v0, u1, v1], [u1, v0, u0, v1], [u0, v1, u1, v0], [u1, v1, u0, v0]):
            for rotation in (0, 90, 180, 270):
                if all(wanted[tuple(map(clean, p))] == q for p, q in zip(corners(result, new), uv_corners(uv, rotation))):
                    break
            else:
                continue
            break
        else:
            raise ValueError(f"cannot turn face {old} of {element['name']}")
        turned = {"uv": uv, "texture": face["texture"]}
        if rotation:
            turned["rotation"] = rotation
        if "cullface" in face:
            turned["cullface"] = sides.get(face["cullface"], face["cullface"])
        result["faces"][new] = turned
    return result


def turn_y(element, turns):
    for _ in range(turns):
        element = rotate(element, lambda p: (p[2], p[1], 16 - p[0]),
                         {"south": "east", "east": "north", "north": "west", "west": "south"})
    return element


def turn_z(element):
    """A quarter turn that takes east to up."""
    return rotate(element, lambda p: (16 - p[1], p[0], p[2]), {"east": "up", "up": "west", "west": "down", "down": "east"})


def model(name, textures, elements=None, parent=None, display=None, root=ASSETS):
    data = {}
    if parent:
        data["parent"] = parent
    data["textures"] = textures
    if display:
        data["display"] = display
    if elements:
        data["elements"] = elements
    path = root / f"models/{name}.json"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def load(name):
    return json.loads((ASSETS / f"models/block/{name}.json").read_text())


def shaft(low, high):
    """Shaft end along z. Create supplies the textures at runtime."""
    length = high - low
    side = (6, 0, 10, length)
    return box((6, 6, low), (10, 10, high), {
        "north": ("#axis_top", (6, 6, 10, 10)), "south": ("#axis_top", (6, 6, 10, 10)),
        "up": ("#axis", side), "down": ("#axis", side), "east": ("#axis", side, 90), "west": ("#axis", side, 90)}, "shaft")


def machine_items():
    axis = {"axis": "create:block/axis", "axis_top": "create:block/axis_top"}
    for name, low, high in (("electric_motor", 14, 16), ("alternator", 0, 16)):
        base = load(f"{name}/block")
        model(f"block/{name}/item", base["textures"] | axis, base["elements"] + [shaft(low, high)], parent="minecraft:block/block")

    # Servo: the four sides have to tell the maximum, the minimum and the mode sides apart.
    body = box((0, 0, 0), (16, 16, 12), {
        "north": ("#0", (8, 0, 16, 8), 0, "north"), "south": ("#0", (8, 0, 16, 8)),
        "east": ("#0", (0, 2, 8, 8), 90, "east"), "west": ("#0", (0, 2, 8, 8), 270, "west"),
        "up": ("#0", (8, 10, 16, 16), 0, "up"), "down": ("#0", (0, 10, 8, 16), 180, "down")}, "housing")
    textures = {"0": f"{MOD}:block/servo_motor/block", "particle": f"{MOD}:block/servo_motor/block"}
    model("block/servo_motor/block", textures, [body])
    model("block/servo_motor/block_rolled", textures, [turn_z(body)], root=ROOT / "src/generated/resources/assets/createaddition")
    table = box((0, 0, 12), (16, 16, 16), {
        "south": ("#table", (0, 0, 16, 16)), "up": ("#table_side", (0, 0, 16, 4), 180), "down": ("#table_side", (0, 0, 16, 4)),
        "east": ("#table_side", (0, 0, 16, 4), 90), "west": ("#table_side", (0, 0, 16, 4), 270)}, "table")
    model("block/servo_motor/item", textures | {"table": "create:block/bearing_top", "table_side": "create:block/mechanical_bearing_side"},
          [body, table], parent="minecraft:block/block", display={"gui": {"rotation": [30, 45, 0], "scale": [0.625] * 3}})

    # Foot that carries a connector across the gap to a metal girder.
    side = {s: ("#0", (4, 0, 12, 1)) for s in ("north", "east", "south", "west")}
    post = {s: ("#0", (5, 2, 11, 5)) for s in ("north", "east", "south", "west")}
    flange = ("#0", (4, 4, 12, 12))
    model("block/connector/girder_base", {"0": "create:block/industrial_iron_block", "particle": "create:block/industrial_iron_block"},
          [box((4, -1, 4), (12, 0, 12), side | {"up": flange, "down": flange}, "flange"),
           box((5, -4, 5), (11, -1, 11), post, "post")])


def icon():
    """Mod icon: a coil with a spark, 32x32 drawn at four times the size."""
    t = Image(32)
    t.plate(2, 2, 28, 28, BRASS, 3, 2)
    t.inset(5, 5, 22, 22, STEEL, 1)
    for x, y in ((3, 3), (28, 3), (3, 28), (28, 28)):
        t.set(x, y, BRASS[0])
    t.blit(winding(16, 12, wires=(5, 3, 1)), 8, 10)
    for y, h in ((8, 2), (22, 2)):
        t.plate(7, y, 18, h, STEEL, 4)
    bolt = """
......kkkkkk
.....kwyyyk.
....kwyyyk..
...kwyyyk...
..kwyyyk....
.kwyyyykkkk.
kwyyyyyyyyk.
.kkkkyyyyk..
....kyyyk...
...kyyok....
..kyyok.....
..kyok......
.kyok.......
.kok........
.kk.........
"""
    t.map(10, 8, {"k": BRASS[0], "w": ELECTRUM[5], "y": ramp("ffd93b")[0], "o": ramp("f2a51e")[0]}, bolt)
    large = Image(128)
    for y in range(128):
        for x in range(128):
            large.set(x, y, t.get(x // 4, y // 4))
    large.save(ASSETS / "icon.png")


def main():
    for draw in (alternator, electric_motor, electric_pump, servo_motor, tesla_coil, digital_adapter, redstone_relay,
                 modular_accumulator, copper_wire_casing, portable_energy_interface, liquid_hat, cakes,
                 biomass_pellet_block, festive_light, capacitor, small_items, cake_items, machine_items, icon):
        draw()
    fluid("seed_oil", ramp("b87d12 d99b1c edb62c f7cc4a ffe88c"))
    fluid("bioethanol", ramp("7f9a2c a0bb3c bcd355 d3e479 f0f8b4"))


if __name__ == "__main__":
    main()
