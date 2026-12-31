#!/usr/bin/env python3
"""Paints every block, item and creature of the mod.

Usage: python3 tools/make_textures.py            (from anywhere; needs Pillow)

The creatures' boxes are read from Shapes.java, so that a box that is moved there takes its paint with it.
"""
import math
import pathlib
import random
import re

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "shared/src/main/resources/assets/redreaches/textures"
SHAPES = ROOT / "shared/src/client/java/io/redreaches/client/Shapes.java"
NONE = (0, 0, 0, 0)


def rgb(text):
    return tuple(int(text[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def shade(color, by):
    """Lighter or darker, and a little warmer in the light and cooler in the dark, as the game's own textures are."""
    r, g, b, a = color
    return tuple(max(0, min(255, round(v))) for v in (r + by * 1.05, g + by, b + by * 0.9)) + (a,)


def blend(a, b, t):
    return tuple(round(x + (y - x) * t) for x, y in zip(a, b))


def ramp(*colors):
    colors = [rgb(c) for c in colors]
    return lambda t: colors[max(0, min(len(colors) - 1, int(t * len(colors))))]


class Noise:
    """Soft noise that goes on seamlessly at the edges."""

    def __init__(self, seed, size=16):
        self.random = random.Random(seed)
        self.size = size
        self.grids = {}

    def __call__(self, x, y, cells=4, cells_y=None):
        cells_y = cells_y or cells
        key = cells, cells_y
        if key not in self.grids:
            self.grids[key] = [[self.random.random() for _ in range(cells)] for _ in range(cells_y)]
        grid = self.grids[key]
        fx, fy = x / self.size * cells, y / self.size * cells_y
        ix, iy = math.floor(fx), math.floor(fy)
        tx, ty = fx - ix, fy - iy
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        at = lambda a, b: grid[b % cells_y][a % cells]
        top = at(ix, iy) * (1 - tx) + at(ix + 1, iy) * tx
        low = at(ix, iy + 1) * (1 - tx) + at(ix + 1, iy + 1) * tx
        return top * (1 - ty) + low * ty


def block(name, paint, seed=None):
    image = Image.new("RGBA", (16, 16))
    noise = Noise(seed or name)
    dice = random.Random(name)
    for y in range(16):
        for x in range(16):
            image.putpixel((x, y), paint(x, y, noise, dice))
    save(image, f"block/{name}")
    return image


def save(image, path):
    to = OUT / f"{path}.png"
    to.parent.mkdir(parents=True, exist_ok=True)
    image.save(to, optimize=True)


# ---- Blocks

ADOBE = ramp("a8683f", "b3734a", "bd7e54", "c4875c", "cb9066", "d29a71")
RED = ramp("8a3f17", "98491b", "a75420", "b35d24", "bd672b", "c77336")
TERRACOTTA = ramp("8a533a", "935a40", "985e43", "9d6347", "a3694d")
GOLD = {"d": rgb("8f5a13"), "m": rgb("d99a26"), "l": rgb("f6cf57"), "w": rgb("fff3ae")}
SEA = {"k": rgb("1d5a5c"), "d": rgb("2b8481"), "m": rgb("3bb0a5"), "l": rgb("67d3c0"), "w": rgb("b8f3e2")}


def adobe(x, y, noise, dice):
    t = 0.18 + 0.5 * noise(x, y, 4) + 0.25 * noise(x, y, 8) + 0.14 * dice.random()
    return ADOBE(t)


def straw(image, seed, count=7):
    """Bits of straw in the clay, and the odd hole where one has fallen out."""
    dice = random.Random(seed)
    for i in range(count):
        x, y, slope = dice.randrange(16), dice.randrange(16), dice.choice((0, 0, 1, -1))
        color = rgb("e2b987") if i % 3 else rgb("95592f")
        for step in range(dice.choice((2, 2, 3))):
            image.putpixel(((x + step) % 16, (y + (step * slope) // 2) % 16), color)


def adobe_blocks():
    plain = block("adobe", adobe)
    straw(plain, 5)
    save(plain, "block/adobe")

    painted = plain.copy()
    cream, dark = rgb("ecd9b0"), rgb("7c2a1c")
    for x in range(16):
        wave = abs((x % 8) - 4) if x % 8 else 4
        for y in range(16):
            here = painted.getpixel((x, y))
            grain = (sum(here[:3]) / 3 - 130) * 0.5
            color = None
            if y in (1, 14):
                color = dark
            elif y in (2, 13):
                color = cream
            elif 3 <= y <= 12:
                up = 3 + wave
                if y == up + 1 or y == up + 5:
                    color = SEA["d"]
                elif y == up + 2 or y == up + 4:
                    color = SEA["m"]
                elif y == up + 3:
                    color = cream
            if color:
                painted.putpixel((x, y), shade(color, grain))
    save(painted, "block/painted_adobe")


def sandstone(x, y, noise, dice):
    return RED(0.2 + 0.45 * noise(x, y, 2, 8) + 0.25 * noise(x, y, 8) + 0.12 * dice.random())


SUN = """
................
................
.......##.......
...#...##...#...
....#......#....
......####......
.....######.....
..##.######.##..
..##.######.##..
.....######.....
......####......
....#......#....
...#...##...#...
.......##.......
................
................
"""


def sun(x, y):
    return SUN.strip("\n").split("\n")[y][x] == "#"


def sun_blocks():
    def frame(x, y):
        return min(x, y, 15 - x, 15 - y)

    def carving(x, y, noise, dice):
        color = sandstone(x, y, noise, dice)
        if frame(x, y) == 0:
            return shade(color, 14 if x == 0 or y == 0 else -26)
        if frame(x, y) == 1:
            return shade(color, -34 if x == 1 or y == 1 else 10)
        if sun(x, y):
            return shade(color, 34 if not sun(x, y - 1) or not sun(x - 1, y) else 12)
        return shade(color, -44 if sun(x - 1, y) or sun(x, y - 1) else -16)

    block("sun_carving", carving)

    def gold(x, y, lit, low, dice):
        return GOLD["w"] if lit and dice.random() < 0.3 else GOLD["l"] if lit else GOLD["d"] if low else GOLD["m"]

    def door(x, y, noise, dice):
        # Large enough to go on from one block of the door to the next.
        color = shade(sandstone(x, y, noise, dice), -16)
        out = math.hypot(x - 7.5, y - 7.5)
        angle = math.atan2(y - 7.5, x - 7.5)
        if out < 3.2:
            return gold(x, y, x + y < 13, x + y > 18, dice)
        if 3.2 <= out < 4.4:
            return shade(color, -40)
        if out < 10.8 and abs((angle / math.pi * 8 + 0.5) % 2 - 1) < 0.42 and out > 5:
            return gold(x, y, x + y < 10, x + y > 21, dice)
        if x in (0, 15) or y in (0, 15):
            return shade(color, -30)
        return color

    block("sun_door", door)

    def top(x, y, noise, dice):
        color = sandstone(x, y, noise, dice)
        out = math.hypot(x - 7.5, y - 7.5)
        angle = math.atan2(y - 7.5, x - 7.5)
        if out < 3.4:
            return shade(rgb("3a1608"), 10 * noise(x, y, 4) + (12 if x + y > 16 else 0))
        if out < 4.4:
            return gold(x, y, x + y > 15, x + y < 12, dice)
        if out < 7.2 and abs((angle / math.pi * 6 + 0.5) % 2 - 1) < 0.36:
            return gold(x, y, x + y < 12, x + y > 19, dice)
        return shade(color, 8 if frame(x, y) < 2 else -8)

    block("sun_seal_top", top)

    def side(x, y, noise, dice):
        color = sandstone(x, y, noise, dice)
        if 6 <= y <= 8:
            if y == 7 and x % 4 != 1:
                return GOLD["m"] if x % 4 != 2 else GOLD["l"]
            return shade(color, 16 if y == 6 else -20)
        return shade(color, -30 if x % 5 == 3 and 9 <= y <= 13 else 0)

    block("sun_seal_side", side)


def turquoise_blocks():
    ore = Image.new("RGBA", (16, 16))
    noise, dice = Noise("ore"), random.Random("ore")
    for y in range(16):
        for x in range(16):
            ore.putpixel((x, y), TERRACOTTA(0.15 + 0.6 * noise(x, y, 4) + 0.3 * dice.random()))
    nuggets = """
................
...kk...........
..kmlk.....kk...
..kmmdk...kmlk..
...kdk....kdmk..
.....k.....kk...
................
.......kk.......
..kk..kmlk......
.klmk.kmmdk..kk.
.kmdk..kdk..kmlk
..kk....k...kmdk
.............kk.
.....kk.........
....kmlk........
.....kk.........
"""
    for y, row in enumerate(nuggets.strip("\n").split("\n")):
        for x, c in enumerate(row):
            if c != ".":
                ore.putpixel((x, y), blend(TERRACOTTA(0), SEA["k"], 0.55) if c == "k" else SEA[c])
    save(ore, "block/turquoise_ore")

    def polished(x, y, noise, dice):
        edge = min(x, y, 15 - x, 15 - y)
        t = noise(x, y, 4) * 0.7 + noise(x, y, 8) * 0.3
        color = blend(SEA["d"], SEA["l"], 0.15 + 0.7 * t)
        # What runs through it is what it grew in.
        if abs(noise(x + 3, y, 3) - 0.5) < 0.045 and edge > 0:
            color = blend(color, rgb("6b3f2a"), 0.65)
        return shade(color, (26 if x == 0 or y == 0 else -34) if edge == 0 else 0)

    block("turquoise_block", polished)


def wood_blocks():
    bark = ramp("4b3b32", "5a483c", "695547", "786354", "877263", "978373")

    def log(x, y, noise, dice):
        # Long strips that come loose.
        strip = noise(x, y * 0.25, 8, 2)
        t = 0.1 + 0.62 * strip + 0.3 * noise(x, y, 8, 3)
        color = bark(t)
        if noise(x + 0.5, y, 16, 3) > 0.83:
            color = rgb("7f4f3a")
        return color

    block("juniper_log", log)

    ring = ramp("8f5038", "a5644a", "bd8160", "cf9a78", "d9ab8a", "cf9a78")

    def top(x, y, noise, dice):
        if min(x, y, 15 - x, 15 - y) == 0:
            return bark(0.2 + 0.7 * dice.random())
        out = max(abs(x - 7.5), abs(y - 7.5)) * 0.75 + math.hypot(x - 7.5, y - 7.5) * 0.25 + noise(x, y, 4) * 0.8
        color = ring(out / 7.2)
        return shade(color, -16 if int(out * 1.25) % 2 else 6)

    block("juniper_log_top", top)

    def planks(colors, gap, wear):
        def paint(x, y, noise, dice):
            board = y // 4
            seam = (x + (0, 9, 4, 13)[board]) % 16
            grain = noise(x, y * 4 + board * 7, 3, 16)
            color = colors(0.12 + 0.62 * grain + 0.24 * noise(x + board * 5, y, 8, 16) + wear * dice.random())
            if y % 4 == 3 or seam == 0:
                return gap(color)
            if y % 4 == 0:
                return shade(color, 9)
            return color
        return paint

    block("juniper_planks", planks(ramp("a06247", "ac6e51", "b87a5b", "c38767", "cd9474"), lambda c: shade(c, -46), 0.05))

    weathered = block("weathered_planks", planks(ramp("6c6259", "786e64", "857b70", "92887c", "a0968a"), lambda c: shade(c, -52), 0.16))
    for x, y in ((1, 1), (14, 5), (3, 9), (12, 13), (6, 1), (10, 9)):
        weathered.putpixel((x, y), rgb("4a4039"))
        weathered.putpixel((x, y + 1), rgb("7d5a43"))
    for x, y, long in ((8, 2, 4), (4, 6, 5), (11, 10, 3), (2, 14, 4)):
        for step in range(long):
            weathered.putpixel((x + step, y), shade(weathered.getpixel((x + step, y)), -30))
    save(weathered, "block/weathered_planks")

    green = ramp("3f5a47", "4c6951", "5a785c", "6a8867", "7d9a76", "93ad8b")

    def leaves(x, y, noise, dice):
        t = 0.5 * noise(x, y, 8) + 0.3 * noise(x, y, 4) + 0.3 * dice.random()
        if noise(x + 7, y + 3, 8) < 0.27:
            return rgb("2c4033")[:3] + (0,)  # seen where leaves are drawn without holes
        if dice.random() < 0.035:
            return rgb("5d6fa3")
        return green(t)

    block("juniper_leaves", leaves)


def saguaro_blocks():
    green = ramp("2f5a2c", "386834", "44773c", "528746", "639752", "77a861")

    def side(x, y, noise, dice):
        rib = (0.05, 0.42, 0.8, 0.55)[(x + 1) % 4]
        color = green(rib + 0.16 * noise(x, y, 4) - 0.08)
        if (x + 1) % 4 == 2 and (y + x // 4 * 2) % 4 == 1:
            return rgb("efe6c0")
        if (x + 1) % 4 == 3 and (y + x // 4 * 2) % 4 == 2:
            return rgb("b9ab7c")
        return color

    block("saguaro_side", side)

    def top(x, y, noise, dice):
        angle = math.atan2(y - 7.5, x - 7.5)
        out = math.hypot(x - 7.5, y - 7.5)
        rib = 0.5 + 0.45 * math.cos(angle * 8)
        color = green(min(0.95, 0.2 + 0.55 * rib - out * 0.02 + 0.12 * noise(x, y, 8)))
        if out < 1.6:
            return rgb("a9bb74")
        if rib > 0.8 and round(out) in (3, 6) and dice.random() < 0.7:
            return rgb("efe6c0")
        return color

    block("saguaro_top", top)


ART = {}


def art(path, picture, colors):
    """A picture made of letters."""
    rows = picture.strip("\n").split("\n")
    image = Image.new("RGBA", (max(map(len, rows)), len(rows)))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c not in ". ":
                image.putpixel((x, y), rgb(colors[c]))
    if image.size != (16, 16):
        raise ValueError(f"{path} is {image.size}")
    save(image, path)
    ART[path] = image


def plants():
    art("block/saguaro_flower", """
................
................
................
................
......ww........
..r..wWWw..r....
.rRr.WyyW.rRr...
.rRrwWyYWwrRr...
..rwWWyyWWwr.ww.
.wwWwwWWwwWwwWWw
wWyWwgwwgwWyWyYW
WyYywggggwyYyWyw
.wWwgGGGGgwWwwg.
..gGGGGGGGGGGg..
................
................
""", {"w": "d9d3c0", "W": "fdfaf0", "y": "f0c63e", "Y": "c78f1f", "r": "a32445", "R": "d8476a", "g": "44773c", "G": "528746"})
    art("block/juniper_sapling", """
................
................
.......lL.......
......lLLl......
.....dLLbLl.....
....dlLLLLl.....
.....dLlLLLl....
....dlLLLbLl....
...dLbLLLLLLl...
....dLLlLLLl....
...dlLLLLLbLl...
....ddLLLLld....
......dBbd......
.......Bt.......
.......Bt.......
......BBtt......
""", {"d": "3f5a47", "l": "5a785c", "L": "7d9a76", "b": "5d6fa3", "B": "4b3b32", "t": "786354"})
    art("block/agave", """
................
................
................
.......s........
.......L...s....
..s...lL...L....
..L...lL..Ll....
..lL..lLs.Ll..s.
...lL.lLL.Ld.LL.
s..dlLdLLLldLLd.
LL..dlLlLLdLLd..
dlLL.dlLLlLLd...
.ddlLLdLLLLdLLs.
...ddlLlLllLLdd.
.....ddlldddd...
......dddd......
""", {"d": "3d6660", "l": "5b8a80", "L": "86b3a2", "s": "d9b55a"})
    art("block/sagebrush", """
................
................
................
....w.....w.....
...wLw.w.wLw....
..wLlLwLwLLl.w..
...lLLLlLLlLwLw.
.wLwlLlLLLLwLl..
wLLLLwLLwlLLLLw.
.lLlLLlLLLlLlLl.
..lLLwLLlLLLLl..
.wLlLLlLLwLlLLw.
..ldLlLLlLldLl..
...tdltdltldt...
.....tttdtt.....
......tttt......
""", {"w": "c9d2b8", "L": "9fae91", "l": "7c8d74", "d": "5c6b58", "t": "6b5645"})
    art("block/desert_marigold", """
................
................
.....yy.........
....yYoy..yy....
....yoYy.yYoy...
.....yy..yoYy...
.yy...g...yy....
yYoy..g...g.....
yoYy..g...g..yy.
.yy...g..g..yYoy
..g...g..g..yoYy
...g..g.g....yy.
...g.gg.g...g...
.l..g.g.g..g.l..
..lLg.gLg.gLl...
...lLLggLLLl....
""", {"y": "f0c02c", "Y": "ffe066", "o": "c98612", "g": "7f9468", "l": "8fa67c", "L": "b2c49c"})


def items():
    art("item/saguaro_fruit", """
................
........w.w.....
.......wyWyw....
........dWd.....
.......dRrd.....
......dRPRrd....
.....dRPPRrd....
.....dRPRRrd....
....dRRRRRrrd...
....dRPRRRrrd...
....dRRRRrrDd...
....dRRRRrrDd...
.....dRRrrDd....
.....dDrrDd.....
......dddd......
................
""", {"w": "fdfaf0", "W": "d9d3c0", "y": "f0c63e", "d": "5e1024", "D": "7f1b34", "r": "a32445", "R": "c93559", "P": "ec7d96"})
    art("item/turquoise", """
................
................
.......kkk......
.....kkllmk.....
....kwllmmdk....
...kwwlmmmmdk...
...klwlmbmmdk...
..kmllmmmbmddk..
..kmlmmbmmbddk..
..kmmmbmmmmddk..
...kmmmmbmdddk..
...kdmmmmbddk...
....kddmddddk...
.....kkddddk....
.......kkkk.....
................
""", {"k": "164446", "d": "2b8481", "m": "3bb0a5", "l": "67d3c0", "w": "b8f3e2", "b": "6b4a35"})
    art("item/gold_pan", """
................
................
................
................
.....kkkkkk.....
...kkLLLLLLkk...
..kLLmmmmmmLLk..
.kLmddddddddmLk.
.kmdssssgsssdmk.
.klmsswsssgsmdk.
..klmmssssmmdk..
..kkllmmmmddkk..
....kklllldk....
......kkkk......
................
................
""", {"k": "2c2a2b", "L": "d6d3cd", "l": "a3a09b", "m": "87837f", "d": "5b5856", "s": "a8764a", "g": "f6cf57", "w": "6db3c4"})
    art("item/lasso", """
................
......kkkkk.....
....kkLLLLLkk...
...kLLmkkkmLLk..
..kLmk.....kmLk.
..kLk.......kLk.
.kLmk.......kLk.
.kLk.......kmLk.
.kLk......kmLk..
..kLkkk.kkmLk...
..kmLLLkLLLk....
...kkkmLmkk.....
.....kLmLk......
....kLmkkLk.....
...kLmk..kLk....
...kkk....kk....
""", {"k": "4a2f1a", "L": "d8b077", "m": "a87c48"})
    art("item/snake_rattle", """
................
...........kkk..
..........ksbbk.
.........ksbtbk.
........kLsbbk..
.......kLLlsk...
......kLlLlk....
......klLLlk....
.....kLLlLk.....
....kLlLlk......
....klLLlk......
...kLLlLk.......
...kLlLk........
...klLk.........
...kkk..........
................
""", {"k": "3b2a1c", "L": "efe0b4", "l": "c3aa77", "s": "8c6b45", "b": "b8956a", "t": "5b3f27"})
    art("item/drifters_iron", """
................
................
.k..............
kLkkkkkkkkkkk...
kmLLLLLLLmLmLk..
kdmmmmmmmdmdmmk.
.kkkkkdddkdkdmk.
.....kkkkkdkddbk
.........kgk.kbB
.........kgk.kbB
..........kkkbBk
.............kBk
..............k.
................
................
................
""".replace("kbB\n", "kbk\n"), {"k": "1d1a1c", "L": "b9b8c0", "m": "85848e", "d": "56555f", "b": "8a4f2c", "B": "6a3a1f", "g": "d99a26"})
    art("item/sun_disc", """
.......kk.......
..kk..klmk..kk..
..kmkkklmkkkmk..
...kmmllllmmk...
...kmlwwlllmk...
..kkllddddlmkk..
.kllwdRRRRdlmmk.
klllwdRooRdllmmk
kmmllRooooRlmddk
.kmmlRRooRRlmdk.
..kkmlRRRRlmkk..
...kmmlllmmdk...
...kmmmmmmddk...
..kmkkkmdkkkdk..
..kk..kmdk..kk..
.......kk.......
""", {"k": "5a3408", "d": "8f5a13", "m": "d99a26", "l": "f6cf57", "w": "fff3ae", "R": "b5401b", "o": "ff9d3c"})
    art("item/sunstone", """
................
.......kk.......
......kwYk......
.....kwYYok.....
....kwYYoook....
...kwYYYoorOk...
...kYYWYoorOk...
..kYYWWYYorrOk..
..kYYWWYoorrOk..
..kYYYYYoorOOk..
...kYYYooorOk...
...koYYoorOOk...
....kooorrOk....
.....koorOk.....
......kkkk......
................
""", {"k": "6b2408", "w": "fff8d2", "W": "ffffff", "Y": "ffe173", "o": "ffb13d", "r": "f0812a", "O": "c5511c"})


EGG = """
................
......kkkk......
.....kaaaak.....
....kaaaaaak....
...kaaaaaaaak...
...kaaaaaaaak...
..kaaaaaaaaaak..
..kaaaaaaaaaak..
..kaaaaaaaaaak..
..kaaaaaaaaaak..
..kaaaaaaaaaak..
..kaaaaaaaaaak..
...kaaaaaaaak...
....kaaaaaak....
.....kkkkkk.....
................
"""


def eggs():
    def egg(name, main, spots, spot):
        rows = EGG.strip("\n").split("\n")
        image = Image.new("RGBA", (16, 16))
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c == "k":
                    image.putpixel((x, y), shade(rgb(main), -75))
                elif c == "a":
                    kind = spots(x, y)
                    color = rgb(spot[kind - 1]) if kind else rgb(main)
                    light = 26 if x + y < 11 else -26 if x + y > 20 else 0
                    image.putpixel((x, y), shade(color, light))
        save(image, f"item/{name}_spawn_egg")

    egg("vulture", "3b2e29", lambda x, y: 2 if y < 5 else 1 if y in (5, 6) and (x + y) % 3 else 0, ("d8cfc4", "b5483c"))
    egg("rattlesnake", "b8956a", lambda x, y: 1 if abs((x + y) % 6 - 3) + abs((x - y) % 6 - 3) < 3 else 2 if abs((x + y) % 6 - 3) + abs((x - y) % 6 - 3) == 3 else 0, ("5b3f27", "e2cda0"))
    egg("drifter", "4c3a30", lambda x, y: 1 if 7 <= y <= 9 and (x // 2 + y) % 2 else 2 if y == 10 else 3 if y == 5 and x in (6, 9) else 0, ("a3382a", "e0c899", "ff8a2b"))
    egg("tumbleweed", "9c7a4d", lambda x, y: 1 if (x * 3 + y * 5) % 7 < 2 else 2 if (x * 5 - y * 3) % 8 < 2 else 0, ("6b4f2f", "c9a873"))


# ---- Creatures


class Box:
    def __init__(self, part, numbers):
        self.part = part
        self.u, self.v = int(numbers[0]), int(numbers[1])
        self.x, self.y, self.z = numbers[2:5]
        self.w, self.h, self.d = (int(n) for n in numbers[5:8])

    def faces(self):
        """Every pixel of every side, and where on the box it is, counted from its corner that is right, top and front."""
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        for i in range(w):
            for k in range(d):
                yield "top", u + d + i, v + k, i, 0, d - 1 - k
                yield "bottom", u + d + w + i, v + k, i, h - 1, d - 1 - k
        for j in range(h):
            for i in range(w):
                yield "front", u + d + i, v + d + j, i, j, 0
                yield "back", u + 2 * d + w + i, v + d + j, w - 1 - i, j, d - 1
            for k in range(d):
                yield "right", u + k, v + d + j, 0, j, d - 1 - k
                yield "left", u + d + w + k, v + d + j, w - 1, j, k


def read_shapes():
    shapes = {}
    for text in SHAPES.read_text().split("static LayerDefinition ")[1:]:
        name = re.sub(r"([A-Z])", lambda m: "_" + m[1].lower(), text[:text.index("(")])
        size = tuple(int(n) for n in re.search(r"LayerDefinition\.create\(mesh, (\d+), (\d+)\)", text).groups())
        boxes = {}
        for part, rest in re.findall(r'part\([^"\n]*"(\w+)"(.*)\);', text):
            for kind, numbers in re.findall(r"(box|mirror)\(([^)]*)\)", rest):
                box = Box(part, [float(n) for n in numbers.split(",")])
                boxes.setdefault(part, []).append(box)
        shapes[name] = size, boxes
    return shapes


SHAPE = read_shapes()


class Skin:
    def __init__(self, name):
        size, self.boxes = SHAPE[name]
        self.image = Image.new("RGBA", size)
        self.noise = Noise(name, 16)
        self.dice = random.Random(name)

    def paint(self, part, how, which=0):
        """how(side, x, y, z, box) says what colour a spot has; None leaves it as it is."""
        box = self.boxes[part][which]
        for side, u, v, x, y, z in box.faces():
            if box.w and box.h and box.d or u < self.image.width and v < self.image.height:
                color = how(side, x, y, z, box)
                if color is not None:
                    self.image.putpixel((u, v), color)

    def grain(self, x, y, z, rough=12, cells=8):
        return (self.noise(x + z * 1.7, y + z * 0.6, cells) - 0.5) * rough * 1.6 + (self.dice.random() - 0.5) * rough

    def save(self, name):
        save(self.image, f"entity/{name}")


def vulture():
    s = Skin("vulture")
    dark, brown, silver, skin, ruff = rgb("2b211d"), rgb("42342c"), rgb("a39a90"), rgb("b5483c"), rgb("cfc4b6")

    def body(side, x, y, z, box):
        color = blend(dark, brown, 0.7 if (z + y) % 3 == 0 else 0.2)
        return shade(color, s.grain(x, y, z, 8))

    def wing(side, x, y, z, box):
        tip = box.part.endswith("tip")
        out = box.w - 1 - x if box.part.startswith("right") else x  # how far from the body
        out = x if box.part.startswith("left") else box.w - 1 - x
        if tip and out > 4 and z in (2, 4) or tip and out > 8 and z in (0, 6) or tip and out > 6 and z == 6:
            return NONE
        if side == "bottom" and z > 2:
            return shade(silver, s.grain(x, y, z, 14) - 14 * (z % 2))
        if z > box.d - 4 and out % 3 == 0:
            return shade(dark, -8)
        return shade(blend(dark, brown, 0.35 + 0.4 * (z / box.d)), s.grain(x, y, z, 9))

    def head(side, x, y, z, box):
        if side in ("left", "right") and y == 1 and z == 1:
            return rgb("17100e")
        return shade(skin, s.grain(x, y, z, 16) + (12 if side == "top" else 0) - 5 * z)

    s.paint("body", body)
    s.paint("ruff", lambda side, x, y, z, box: shade(ruff, s.grain(x, y, z, 26) - 14 * (y % 2)))
    s.paint("head", head)
    s.paint("head", lambda side, x, y, z, box: shade(rgb("e8d9b0"), -60 if side == "front" and y == 1 else -8 * y), 1)
    s.paint("tail", lambda side, x, y, z, box: NONE if z == 5 and x in (0, 5) else shade(dark if x % 2 else brown, s.grain(x, y, z, 8)))
    for part in ("right_wing", "right_tip", "left_wing", "left_tip"):
        if part.startswith("right"):
            s.paint(part, wing)
    s.paint("right_leg", lambda side, x, y, z, box: shade(brown, 4) if y < 2 else shade(rgb("c2a58e"), -14 * (y % 2)))
    s.save("vulture")


def rattlesnake():
    s = Skin("rattlesnake")
    sand, dark, cream, belly = rgb("b8956a"), rgb("5b3f27"), rgb("e2cda0"), rgb("d9c79f")

    def body(side, x, y, z, box):
        if side == "bottom":
            return shade(belly, -8 * (z % 2))
        across = abs(x - 1) if side in ("top", "front", "back") else 1 + y + (0 if side != "top" else 0)
        along = abs(z - 1.5)
        far = across + along * 0.9
        color = dark if far < 1.6 else cream if far < 2.4 else sand
        return shade(color, s.grain(x, y, z, 12))

    def head(side, x, y, z, box):
        if side == "bottom":
            return shade(belly, 0)
        if side in ("left", "right"):
            if y == 1 and z == 1:
                return rgb("f2d64b")
            if y == 1:
                return dark
            return shade(sand if y == 0 else belly, s.grain(x, y, z, 8))
        if side == "front":
            return dark if y == 2 else shade(sand, s.grain(x, y, z, 8) + 8)
        return dark if side == "top" and x in (1, 2) and z > 1 else shade(sand, s.grain(x, y, z, 10) + 6)

    for part in ("body1", "body2"):
        s.paint(part, body)
    s.paint("head", head)
    s.paint("head", lambda side, x, y, z, box: rgb("b0243a") if z > 0 or side == "bottom" else rgb("5e1024"), 1)
    s.paint("rattle", lambda side, x, y, z, box: shade(rgb("efe0b4") if z % 2 else rgb("b0966a"), -4 * z - 10 * y))
    s.save("rattlesnake")


def drifter():
    s = Skin("drifter")
    bone, coat, leather, denim, red = rgb("b7a68d"), rgb("3a302c"), rgb("5a3d28"), rgb("4b5563"), rgb("9c3226")
    ember = rgb("ff8a2b")

    def head(side, x, y, z, box):
        color = shade(bone, s.grain(x, y, z, 14) - 2 * y)
        if side == "front":
            if y == 3 and x in (1, 2, 5, 6):
                return rgb("1a1210") if x in (1, 6) else ember
            if y == 4 and x in (1, 2, 5, 6) or y == 2 and 1 <= x <= 6:
                return shade(rgb("3b2f29"), 0)
            if y == 5 and x in (3, 4):
                return rgb("2a201c")
        if side in ("back", "left", "right") and y < 5 and not (side != "back" and z < 3):
            return shade(rgb("4a4039"), s.grain(x, y, z, 14))
        return shade(color, -26 if y < 2 else 0)

    def hat(side, x, y, z, box):
        far = max(abs(x - 6.5), abs(z - 6.5))
        corner = abs(x - 6.5) + abs(z - 6.5) > 10.6
        if corner:
            return NONE
        return shade(leather, s.grain(x, y, z, 10) + (16 if far > 6 else 0) - (24 if side == "bottom" else 0))

    def crown(side, x, y, z, box):
        if side in ("front", "back", "left", "right") and y == 3:
            return shade(rgb("c99a3a") if (x + z) % 4 == 1 else rgb("2b1c14"), 0)
        if side == "top" and 3 <= x <= 4 and 1 <= z <= 6:
            return shade(leather, -26)
        return shade(leather, s.grain(x, y, z, 10) + (8 if side == "top" else 0))

    def bandana(side, x, y, z, box):
        if side == "top":
            return NONE
        if side == "bottom":
            return shade(red, -40)
        # It hangs down to a point in front.
        if side in ("left", "right") and y == 0 and z > 5 or side == "back" and y < 2:
            return NONE
        dots = (x + z) % 4 == 1 and y % 2 == 1
        return shade(rgb("e3cfa8") if dots else red, s.grain(x, y, z, 10) - 6 * y)

    def body(side, x, y, z, box):
        if y == 11 or y == 10:
            if side == "front" and x in (3, 4):
                return GOLD["l"] if y == 10 else GOLD["m"]
            return shade(leather, s.grain(x, y, z, 8))
        return shade(coat, s.grain(x, y, z, 10) + (10 if side == "front" and x in (3, 4) else 0))

    stripes = [rgb("b08a58"), rgb("b08a58"), rgb("8f2f22"), rgb("e0c899"), rgb("8f2f22"), rgb("b08a58"), rgb("3f7f7a"), rgb("e0c899"), rgb("7a5a38")]

    def poncho(side, x, y, z, box):
        if side == "bottom":
            return NONE
        color = stripes[y] if side != "top" else stripes[min(abs(z - 3) + abs(x - 5) // 2, 8)]
        if y == 8 and (x + z) % 2:
            return NONE
        if y in (2, 4) and side != "top" and (x + z) % 4 == 0:
            color = stripes[0]
        return shade(color, s.grain(x, y, z, 14))

    def arm(side, x, y, z, box):
        if y >= 9:
            return shade(bone if y > 9 or side == "bottom" else leather, s.grain(x, y, z, 12))
        return shade(coat, s.grain(x, y, z, 10) + 6)

    def leg(side, x, y, z, box):
        if y >= 7:
            if y == 10 and side == "back":
                return GOLD["m"]
            return shade(leather, s.grain(x, y, z, 10) - (18 if y == 11 else 0) + (10 if y == 7 else 0))
        return shade(denim, s.grain(x, y, z, 12) + (14 if y in (4, 5) and side == "front" else 0))

    s.paint("head", head)
    s.paint("hat", hat)
    s.paint("hat", crown, 1)
    s.paint("bandana", bandana)
    s.paint("body", body)
    s.paint("poncho", poncho)
    s.paint("right_arm", arm)
    s.paint("right_leg", leg)
    s.paint("iron", lambda side, x, y, z, box: shade(rgb("85848e"), -20 * (z % 2) + 4 * (y % 3) - (50 if side == "bottom" else 0)))
    s.paint("iron", lambda side, x, y, z, box: shade(rgb("8a4f2c"), -10 * (z % 2)), 1)
    s.save("drifter")

    glow = Skin("drifter")
    glow.paint("head", lambda side, x, y, z, box: ember if side == "front" and y == 3 and x in (2, 5) else None)
    glow.save("drifter_eyes")


def cracks(seed, size, count, long):
    """Thin wandering lines, as a set of pixels."""
    dice, out = random.Random(seed), set()
    for _ in range(count):
        x, y = dice.randrange(size[0]), dice.randrange(size[1])
        dx, dy = dice.choice((-1, 0, 1)), dice.choice((-1, 1))
        for _ in range(long):
            out.add((x, y))
            if dice.random() < 0.35:
                dx = dice.choice((-1, 0, 1))
            if dice.random() < 0.2:
                dy = dice.choice((-1, 0, 1))
            x, y = x + dx, y + dy
    return out


def sun_warden():
    layers = [rgb("a75420"), rgb("b9682f"), rgb("c98a55"), rgb("a75420"), rgb("8a3f17"), rgb("d1a071"), rgb("b35d24"), rgb("984a1c")]
    size = SHAPE["sun_warden"][0]
    glow_colors = GOLD["w"], rgb("ffd15a"), rgb("ff9d3c")

    def make(suffix, broken):
        s, glow = Skin("sun_warden"), Skin("sun_warden")
        lines = cracks("warden", size, (0, 26, 60)[broken], (0, 11, 15)[broken])

        def stone(side, x, y, z, box, up=0):
            level = int((up + y + (1 if s.noise(x + z, up, 4) > 0.55 else 0)) / 2.4)
            color = shade(layers[level % len(layers)], s.grain(x, y, z, 16))
            across, deep = (x, box.w) if side in ("front", "back") else (z, box.d)
            if side not in ("top", "bottom") and (across in (0, deep - 1) or y in (0, box.h - 1)):
                color = shade(color, 14 if y == 0 or across == 0 else -26)
            return shade(color, 12 if side == "top" else -20 if side == "bottom" else 0)

        def body(side, x, y, z, box):
            color = stone(side, x, y, z, box)
            # Two bands of carving that run all the way round.
            if side not in ("top", "bottom") and y in (2, 3, 17, 18):
                along = x if side in ("front", "back") else z
                if (along + (y in (3, 18))) % 4 < 2:
                    return shade(SEA["m"] if y in (2, 18) else SEA["d"], s.grain(x, y, z, 12))
                return shade(color, -44)
            return color

        def disc(side, x, y, z, box):
            if side != "front":
                return GOLD["d"]
            out = math.hypot(x - 4.5, y - 4.5)
            if out > 5.2:
                return shade(rgb("8a3f17"), -20)
            if out < 2.3:
                return rgb("ffd15a")
            ray = abs((math.atan2(y - 4.5, x - 4.5) / math.pi * 4 + 0.5) % 2 - 1) < 0.5
            return GOLD["l"] if ray else GOLD["d"] if x + y > 11 else GOLD["m"]

        def disc_glow(side, x, y, z, box):
            if side == "front" and math.hypot(x - 4.5, y - 4.5) < 2.3:
                return glow_colors[0 if math.hypot(x - 4.5, y - 4.5) < 1.2 else 1]

        eyes = {(2, 4), (3, 4), (6, 4), (7, 4)}

        def head(side, x, y, z, box):
            color = stone(side, x, y, z, box, 5)
            if side == "front":
                if (x, y) in eyes:
                    return glow_colors[1]
                if y == 3 and 1 <= x <= 8 or y in (4, 5, 6) and x in (4, 5):
                    return shade(color, 30)
                if y in (4, 5) and x in (1, 2, 3, 6, 7, 8):
                    return shade(color, -60)
                if y == 8 and 2 <= x <= 7:
                    return shade(color, -66)
                if y == 7 and 2 <= x <= 7 and x % 2:
                    return shade(rgb("ecd9b0"), -10)
                if y in (0, 1):
                    return shade(GOLD["m"] if (x + y) % 2 else GOLD["d"], 0)
            if side not in ("top", "bottom") and y in (0, 1):
                return shade(GOLD["m"] if (x + z + y) % 2 else GOLD["d"], 0)
            return color

        def halo(side, x, y, z, box):
            # Half a sun behind the head.
            if side not in ("front", "back"):
                return NONE
            out = math.hypot(x - 8.5, y - 12.5)
            angle = math.atan2(12.5 - y, x - 8.5) / math.pi * 10
            if y > 12 or out > 13:
                return NONE
            if out < 7.2:
                return GOLD["d"] if out > 6.2 else shade(rgb("a75420"), s.grain(x, y, z, 14))
            reach = 12.4 if int(angle + 0.5) % 2 == 0 else 9.6
            wide = abs((angle + 0.5) % 1 - 0.5)
            return (GOLD["l"] if wide < 0.2 else GOLD["m"]) if out < reach and wide < 0.36 else NONE

        def arm(side, x, y, z, box):
            color = stone(side, x, y, z, box, 2)
            if side not in ("top", "bottom") and y in (14, 15):
                return shade(GOLD["l"] if y == 14 else GOLD["m"], s.grain(x, y, z, 10))
            return shade(color, -14) if y > 19 else color

        s.paint("body", body)
        s.paint("body", disc, 1)
        s.paint("body", lambda side, x, y, z, box: shade(GOLD["m"] if y in (0, 3) else SEA["d"] if (x + z) % 3 else GOLD["l"], s.grain(x, y, z, 10)), 2)
        s.paint("head", head)
        s.paint("head", halo, 1)
        s.paint("right_arm", arm)
        s.paint("right_arm", lambda side, x, y, z, box: shade(stone(side, x, y, z, box, 9), 8), 1)
        s.paint("right_leg", lambda side, x, y, z, box: stone(side, x, y, z, box, 12))

        glow.paint("body", disc_glow, 1)
        glow.paint("head", lambda side, x, y, z, box: glow_colors[1] if side == "front" and (x, y) in eyes else None)
        for x, y in lines:
            if 0 <= x < size[0] and 0 <= y < size[1] and s.image.getpixel((x, y))[3]:
                s.image.putpixel((x, y), rgb("4a1a08"))
                if (x * 7 + y * 3) % 5 < (2 if broken == 1 else 4):
                    s.image.putpixel((x, y), rgb("ff9d3c"))
                    glow.image.putpixel((x, y), rgb("e0661c") if broken == 1 else glow_colors[2])
        s.save("sun_warden" + suffix)
        glow.save("sun_warden" + suffix + "_glow")

    make("", 0)
    make("_cracked", 1)
    make("_broken", 2)
    save(Image.new("RGBA", (16, 16)), "entity/none")


def tumbleweed():
    size = SHAPE["tumbleweed"][0]
    image = Image.new("RGBA", size)
    dice = random.Random("tumbleweed")
    colors = [rgb(c) for c in ("6b4f2f", "7f6039", "967446", "ad8a57", "c4a26c", "d6b985")]

    def twig(x0, y0, w, h, light):
        x, y = x0 + dice.random() * w, y0 + dice.random() * h
        angle, bend = dice.random() * math.tau, dice.uniform(-0.35, 0.35)
        for _ in range(dice.randrange(7, 15)):
            if x0 <= x < x0 + w and y0 <= y < y0 + h:
                image.putpixel((int(x), int(y)), colors[max(0, min(5, light + dice.randrange(-1, 2)))])
            x, y, angle = x + math.cos(angle), y + math.sin(angle), angle + bend

    sides = [(10, 0), (20, 0), (0, 10), (10, 10), (20, 10), (30, 10)]
    for light in range(5):
        for x, y in sides:
            for _ in range(4):
                twig(x, y, 10, 10, light)
        for _ in range(3):
            for x in (0, 13):
                # A round one, or its corners would stick out.
                twig(x, 20, 13, 13, light)
    for x in range(13):
        for y in range(13):
            if math.hypot(x - 6, y - 6) > 6.6:
                image.putpixel((x, 20 + y), NONE)
                image.putpixel((13 + x, 20 + y), NONE)
    save(image, "entity/tumbleweed")


def dust_devil():
    size, boxes = SHAPE["dust_devil"]
    image = Image.new("RGBA", size)
    dice = random.Random("dust")
    colors = [rgb(c) for c in ("a8683f", "b97a4e", "c98d61", "d8a47a", "e6bd97")]
    for i in range(6):
        box = boxes[f"ring{i}"][0]
        around = 2 * (box.w + box.d)
        filled = 0.8 - i * 0.07
        for y in range(box.h):
            for _ in range(int(around * filled / 5)):
                start, long, color = dice.randrange(around), dice.randrange(3, 9), dice.choice(colors)
                for step in range(long):
                    # Up a little as it goes round, as a screw does.
                    x, at = (start + step) % around, y - step // 5
                    if at >= 0:
                        image.putpixel((box.u + x, box.v + box.d + at), color)
    save(image, "entity/dust_devil")


def sheet(path, scale=6):
    """Everything on one page, to look at. Not part of the mod."""
    pictures = sorted(OUT.rglob("*.png"))
    small = [p for p in pictures if p.parent.name != "entity"]
    big = [p for p in pictures if p.parent.name == "entity"]
    page = Image.new("RGBA", (12 * 17 * scale, (math.ceil(len(small) / 12) * 17) * scale + 1100), (90, 110, 120, 255))
    for i, p in enumerate(small):
        picture = Image.open(p).convert("RGBA").resize((16 * scale, 16 * scale), Image.NEAREST)
        page.alpha_composite(picture, (i % 12 * 17 * scale, i // 12 * 17 * scale))
    x, y, row = 0, math.ceil(len(small) / 12) * 17 * scale, 0
    for p in big:
        picture = Image.open(p).convert("RGBA")
        picture = picture.resize((picture.width * 3, picture.height * 3), Image.NEAREST)
        if x + picture.width > page.width:
            x, y, row = 0, y + row + 6, 0
        if y + picture.height <= page.height:
            page.alpha_composite(picture, (x, y))
        x, row = x + picture.width + 6, max(row, picture.height)
    page.save(path)


if __name__ == "__main__":
    import sys

    for paint in (adobe_blocks, sun_blocks, turquoise_blocks, wood_blocks, saguaro_blocks, plants, items, eggs, vulture, rattlesnake, drifter, sun_warden, tumbleweed, dust_devil):
        paint()
    print(sum(1 for _ in OUT.rglob("*.png")), "textures")
    if len(sys.argv) > 1:
        sheet(sys.argv[1])
