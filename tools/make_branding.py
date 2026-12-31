"""Draws the Red Reaches banner, logo and headings, still and moving. Run from anywhere: python3 tools/make_branding.py (needs Pillow and numpy).

Everything is drawn small, pixel by pixel, and only then made larger by whole numbers. One loop is LOOP steps long; the banner is drawn twice as often.
"""
import math, os, random, sys
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
OUT = os.path.join(ROOT, 'branding')
RES = os.path.join(ROOT, 'shared', 'src', 'main', 'resources')
TEXTURES = os.path.join(RES, 'assets', 'redreaches', 'textures')
LOOP = 80
TAU = math.pi * 2


def rgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], dtype=np.float64)


def mix(a, b, k):
    return np.round(a + (b - a) * k)


SKY = [rgb(c) for c in ['130e2a', '1c1337', '2c1a47', '432253', '612b59', '853a58', 'ab4c50', 'cc6845', 'e48a47', 'f2ae5c']]
# The layers of the rock, from the top down, as if one had cut through the land.
ROCK = [rgb(c) for c in ['b8542c', 'a8482a', 'c9824a', '96402c', 'd9b896', '8a3a2c', '7a3428', 'b06a3c', '6b2c28', 'a08a80', '5e2826', '7c4a34', '4c2124', '64362c', '3c1b20', '4a2826', '2e151b', '241118']]
SAND = [rgb('d8763a'), rgb('c4622f'), rgb('a94e2a')]
GOLD, PALE = rgb('ffcf6e'), rgb('fff1c4')
CREAM, TAN, SHADE = rgb('fbe6c2'), rgb('e6b884'), rgb('b07a62')
INK = rgb('150b1c')
TURQ, TURQ_D, TURQ_L = rgb('35b3a4'), rgb('1f7a78'), rgb('9cf0de')
CACTUS = (rgb('5d8a4a'), rgb('3c6a44'), rgb('274a3c'))

BAYER = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]) / 16.0 + 1 / 32


def bayer(w, h):
    return np.tile(BAYER, (h // 4 + 1, w // 4 + 1))[:h, :w]


class Canvas:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.px = np.zeros((h, w, 3))
        self.dither = bayer(w, h)
        self.ys, self.xs = np.mgrid[0:h, 0:w]

    def dot(self, x, y, c, k=1.0):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[y, x] = c if k == 1 else mix(self.px[y, x], c, k)

    def line(self, x0, y0, x1, y1, c, k=1.0):
        n = int(max(abs(x1 - x0), abs(y1 - y0), 1))
        for i in range(n + 1):
            self.dot(x0 + (x1 - x0) * i / n, y0 + (y1 - y0) * i / n, c, k)

    def art(self, x, y, rows, colours):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in colours:
                    self.dot(x + i, y + j, colours[ch])

    def light(self, amount, colour, steps=(0.16, 0.34, 0.56)):
        """Lifts the picture towards a colour, in a few flat steps with a dithered edge."""
        level = np.clip(np.floor(amount * len(steps) + self.dither), 0, len(steps)).astype(int)
        k = np.array((0,) + steps)[level][..., None]
        self.px = np.round(self.px + (colour - self.px) * k)

    def halo(self, x, y, r, colour, strength=1.0, steps=(0.14, 0.3, 0.5)):
        d = np.hypot(self.xs - x, self.ys - y)
        self.light(np.clip(1 - d / r, 0, 1) * strength, colour, steps)

    def bands(self, top, bottom, ramp, soft=0.45):
        """A flat step from colour to colour, with just enough dither between them."""
        v = np.clip((self.ys - top) / (bottom - top), 0, 0.9999) * len(ramp)
        i = np.floor(v)
        f = (v - i - (1 - soft)) / soft
        i = np.clip(i + (f > self.dither * 0.999), 0, len(ramp) - 1).astype(int)
        rows = (self.ys >= top) & (self.ys < bottom)
        self.px[rows] = np.array(ramp)[i][rows]
        return i


# ---- Letters, drawn by hand

BIG = {
    'A': ['.....###.....', '.....###.....', '....#####....', '....#####....', '....#.###....', '...##.###....', '...##..###...', '...##..###...',
          '..##...###...', '..#########..', '..#########..', '..##....###..', '.##......###.', '.##......###.', '####....#####', '####....#####'],
    'R': ['##########...', '###########..', '.###....####.', '.###.....###.', '.###.....###.', '.###.....###.', '.###....####.', '.##########..',
          '.#########...', '.###..###....', '.###...###...', '.###...###...', '.###....###..', '.###....###..', '#####...#####', '#####....####'],
    'S': ['...#####.##', '..#########', '.###....###', '.###.....##', '.###......#', '.####......', '.#######...', '..########.',
          '...########', '......#####', '#.......###', '##......###', '##......###', '###....###.', '#########..', '##.#####...'],
    'H': ['#####....#####', '#####....#####', '.###......###.', '.###......###.', '.###......###.', '.###......###.', '.###......###.', '.############.',
          '.############.', '.###......###.', '.###......###.', '.###......###.', '.###......###.', '.###......###.', '#####....#####', '#####....#####'],
    'E': ['###########', '###########', '.###....###', '.###.....##', '.###......#', '.###...#...', '.###..##...', '.#######...',
          '.#######...', '.###..##...', '.###...#...', '.###......#', '.###.....##', '.###....###', '###########', '###########'],
    'D': ['#########....', '###########..', '.###....####.', '.###.....###.', '.###......###', '.###......###', '.###......###', '.###......###',
          '.###......###', '.###......###', '.###......###', '.###......###', '.###.....###.', '.###....####.', '###########..', '#########....'],
    'C': ['....#####.##', '..##########', '.####...####', '.###.....###', '###.......##', '###........#', '###.........', '###.........',
          '###.........', '###.........', '###........#', '###.......##', '.###.....###', '.####...####', '..#########.', '....#####...'],
}


def words(text, font, gap=2, space=8):
    """The letters of a text as one mask."""
    parts, x, high = [], 0, len(next(iter(font.values())))
    for ch in text:
        if ch == ' ':
            x += space - gap
            continue
        parts.append((x, font[ch]))
        x += len(font[ch][0]) + gap
    mask = np.zeros((high, x - gap), dtype=bool)
    for x0, rows in parts:
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                mask[j, x0 + i] |= ch == '#'
    return mask


def grown(mask, by):
    out = mask.copy()
    for dx, dy in by:
        out |= np.roll(np.roll(mask, dy, 0), dx, 1)
    return out


def title(c, x, y, shine):
    """The name, cut from sandstone. Once a loop the last light runs over it."""
    mask = words('RED REACHES', BIG)
    h, w = mask.shape
    full = np.zeros((c.h, c.w), dtype=bool)
    full[y:y + h, x:x + w] = mask
    edge = grown(full, [(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (0, 2), (1, 2), (-1, 2)])
    c.px[edge] = INK
    c.px[np.roll(full, 1, 0) & ~full] = rgb('7a2f33')
    for j in range(h):
        base = PALE if j < 3 else CREAM if j < 7 else rgb('f6c98c') if j < 11 else rgb('e79a5c')
        for i in np.nonzero(full[y + j])[0]:
            tone = mix(base, PALE, 0.65) if not full[y + j - 1, i] else base
            near = abs(i - j * 0.6 - shine)
            c.px[y + j, i] = rgb('ffffff') if near < 2 else mix(tone, PALE, 0.75) if near < 5 else tone
    return full


# ---- Things in the picture

def stars(c, f, n, bottom, seed, keep=lambda x, y: True):
    r = random.Random(seed)
    for _ in range(n):
        x, y = r.randrange(c.w), int(r.random() ** 1.5 * bottom)
        phase, speed, size = r.random(), r.choice([1, 1, 2, 3]), r.random()
        if not keep(x, y):
            continue
        v = 0.5 + 0.5 * math.sin(TAU * (f / LOOP * speed + phase))
        tone = rgb('e8d8ef') if size > 0.35 else rgb('f3c9a0')
        c.dot(x, y, tone, 0.75 if v > 0.55 else 0.48 if v > 0.2 else 0.25)
        if size > 0.93 and v > 0.7:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                c.dot(x + dx, y + dy, tone, 0.28)


def sun(c, x, y, r, f):
    """Low and very large. The haze over the land cuts strips out of it."""
    d = np.hypot(c.xs - x, c.ys - y)
    c.halo(x, y, r * 2.5, rgb('ffb45e'), 0.8, (0.1, 0.22, 0.38))
    disc = d < r
    k = np.clip((c.ys - (y - r)) / (2 * r), 0, 0.999)
    ramp = np.array([rgb('fff0bd'), rgb('ffe09a'), rgb('ffc872'), rgb('ffa557'), rgb('f47d48')])
    tone = np.clip(np.floor(k * 5 + (c.dither - 0.5) * 0.7), 0, 4).astype(int)
    c.px[disc] = ramp[tone][disc]
    for n, dy in enumerate((3, 8, 12, 15)):
        slip = round(1.6 * math.sin(TAU * (f / LOOP + n * 0.27)))
        strip = disc & (c.ys == y + dy) & ((c.xs + slip) % (23 + n * 5) > 3 + n)
        c.px[strip] = SKY[8]


def mesas(c, base, seed, tone, lit, high, count, wide):
    """A row of flat-topped hills, far away."""
    r = random.Random(seed)
    top = np.full(c.w, float(base))
    for _ in range(count):
        x, half, h = r.randrange(-6, c.w + 6), r.randrange(*wide), r.randrange(*high)
        for i in range(c.w):
            off = abs(i - x) - half
            top[i] = min(top[i], base - h * (1.0 if off <= 0 else max(0, 0.62 - off * 0.09) if off < 7 else 0))
    for i in range(c.w):
        for j in range(int(round(top[i])), base + 1):
            up = j - int(round(top[i]))
            c.px[j, i] = lit if up == 0 or (up in (4, 5) and (i * 7 + j) % 11 > 2) else tone


def rock(x, y, dark=0.0):
    """The colour of the layered land at one place: gently folded, darker the deeper it lies."""
    fold = 1.6 * math.sin(x / 31 + 1) + 0.9 * math.sin(x / 13.0)
    k = (y - 70 + fold) / 2.9
    i = int(np.clip(math.floor(k), 0, len(ROCK) - 1))
    return mix(ROCK[i], INK, dark) if dark else ROCK[i]


def saguaro(c, x, base, high, arms, small=False):
    lit, mid, dim = CACTUS
    half = 1 if small else 2

    def stem(cx, y0, y1, w):
        for y in range(y0, y1 + 1):
            for i in range(-w, w + 1):
                if y == y0 and abs(i) == w and w > 0:
                    continue
                c.dot(cx + i, y, lit if i == w else dim if i == -w else mid if (i + y % 2) else mix(mid, lit, 0.3))

    stem(x, base - high, base, half)
    for side, at, up in arms:
        reach = 4 if small else 6
        for i in range(half + 1, reach + 1):
            for k in range(-1, 1 if small else 2):
                c.dot(x + side * i, base - at + k, mid if k < 1 else dim)
        stem(x + side * reach, base - at - up, base - at, 1)
    c.dot(x, base - high - 1, rgb('f6e7e0'))
    if not small:
        c.dot(x + 1, base - high - 1, rgb('e56b7d'))


def brush(c, x, base, seed):
    r = random.Random(seed)
    for _ in range(16):
        a, l = r.uniform(-1.35, 1.35), r.uniform(1.5, 4.8)
        c.line(x, base, x + math.sin(a) * l, base - math.cos(a) * l * 0.8, r.choice([rgb('8fa07c'), rgb('6f8468'), rgb('4f6354')]))


TOWN = [
    '..........................................................',
    '.......rrrrrrr............................................',
    '.......wwwwwww.......................rrrr.................',
    'rrrrrr.wdddddw..........rrrrrrrrr...rwwwwr................',
    'wwwwww.wwwwwww..rrrrr...wwwwwwwww..rwwwwwwr...............',
    'wddddw.wwyywww.rwwwwwr..wdddddddw.rwwwwwwwwr..............',
    'wwwwww.wwyywwwrwwwwwwwr.wwwwwwwww..wwwwwwww...............',
    'wyywww.wwwwwww.wwyywww..wwyywyyww..wwwddwww...............',
    'wyywwwppppppppppwyywwwppppppppppp..wwwddwww...............',
    'wwwddwpwwwddwwp.wwwddw.pwwwddwwwp..wwwddwww...............',
    'wwwddwpwwwddwwp.wwwddw.pwwwddwwwp..wwwddwww...............',
]


def town(c, x, base, f):
    tones = {'r': rgb('4a2640'), 'w': rgb('b27a5e'), 'd': rgb('4f2c3c'), 'p': rgb('7c4a48'), 'y': PALE, 'W': rgb('8f5a50')}
    # Boards: every other row a little darker, and the side away from the sun as well
    rows = [''.join('W' if ch == 'w' and (j % 2 and (i * 3 + j) % 5 or row[i - 1:i] in ('.', 'r', '')) else ch for i, ch in enumerate(row)) for j, row in enumerate(TOWN)]
    c.art(x, base - len(TOWN) + 1, rows, tones)
    # One of the lamps has never quite gone out.
    if f % 40 in (3, 4, 9, 17, 18, 31):
        for i, j in ((25, 7), (26, 7)):
            c.dot(x + 1 + i, base - len(TOWN) + 1 + j, rgb('c9804a'))
    # A water tower, and a wheel that still turns
    wood, dark = rgb('7a4a48'), rgb('3c2338')
    tx = x + 52
    for i in range(-4, 5):
        for j in range(0, 7):
            c.dot(tx + i, base - 17 + j, dark if abs(i) == 4 or j in (1, 5) else wood)
    for i in range(-3, 4):
        c.dot(tx + i, base - 18, dark)
    c.line(tx, base - 20, tx, base - 19, dark)
    for side in (-1, 1):
        c.line(tx + side * 3, base - 10, tx + side * 4, base, dark)
    c.line(tx - 4, base - 3, tx + 3, base - 9, dark)
    wx, wy = x - 8, base - 20
    c.line(wx, wy, wx - 3, base, dark)
    c.line(wx, wy, wx + 3, base, dark)
    c.line(wx - 2, base - 7, wx + 2, base - 7, dark)
    c.line(wx - 1, base - 13, wx + 1, base - 13, dark)
    c.line(wx + 1, wy, wx + 6, wy, dark)
    c.line(wx + 6, wy - 1, wx + 6, wy + 1, wood)
    for n in range(6):
        a = TAU * (n / 6 + f / LOOP / 2)
        c.line(wx, wy, wx + math.cos(a) * 5, wy + math.sin(a) * 5, rgb('d9a884') if n % 2 else rgb('a06a60'))
    c.dot(wx, wy, PALE)


def arch(c, x, base, wide, high, thick):
    """A gate of rock with the evening in it."""
    for j in range(high + 3):
        for i in range(-wide - 6, wide + 7):
            h = j / high
            outer = (i / (wide + 2.5 * (1 - h) + 0.6 * math.sin(j * 0.9))) ** 2 + h ** 2
            inner = (i / (wide - thick - 1.5 * (1 - h))) ** 2 + (j / (high - thick * 0.75)) ** 2
            if outer < 1 and inner >= 1:
                y = base - j
                lit = i < 0 and inner < 1.35 or i > 0 and outer > 0.86
                tone = ROCK[(j // 3 + 2) % 7]
                c.dot(x + i, y, mix(tone, rgb('ffc27a'), 0.32) if lit else mix(tone, rgb('3a1a3a'), 0.42))


def mesa(c, x, base, half, high, f):
    """The hollow one, with houses under its overhang."""
    tops = {}
    for i in range(-half - 9, half + 10):
        flute = 1.4 * math.sin(i * 0.9) + 0.9 * math.sin(i * 2.3 + 1)
        for j in range(high):
            edge = half + flute * 0.7 - (j // 9) * 1.4 + (max(0, 9 - j) * 0.9 if j < 9 else 0)
            if abs(i) < edge:
                tone = ROCK[[1, 0, 3, 2, 4, 1, 5, 0, 2, 3, 1, 4, 0][(j // 3) % 13]]
                side = i / edge
                shade = 0.12 if side > 0.45 else 0.3 if side > -0.2 else 0.46
                if (i + int(flute * 2)) % 5 == 0:
                    shade += 0.12
                c.dot(x + i, base - j, mix(tone, rgb('2c1433'), shade))
                tops[i] = j
    for i, j in tops.items():
        c.dot(x + i, base - j, mix(SAND[0], rgb('ffc27a'), 0.35))
    # The alcove and the village in it
    for i in range(-15, 16):
        roof = 13 - (i / 15) ** 2 * 6
        for j in range(3, int(roof) + 3):
            c.dot(x + i, base - j, rgb('240f22') if j > roof - 1 else rgb('34162a'))
    walls = [(-12, 5, 5), (-6, 6, 9), (1, 5, 7), (7, 5, 5)]
    for wx, w, h in walls:
        for i in range(w):
            for j in range(h):
                c.dot(x + wx + i, base - 3 - j, rgb('c98a62') if i == w - 1 or j == h - 1 else rgb('9c5f4c'))
        for j in range(1, h, 4):
            c.dot(x + wx + 1 + (j // 4) % 2, base - 4 - j, GOLD if (wx + j) % 3 else rgb('4a2030'))
            c.dot(x + wx + 3, base - 4 - j, rgb('4a2030') if j % 8 else GOLD)
        for i in range(w):
            if i % 2:
                c.dot(x + wx + i, base - 3 - h + 2, TURQ)


WARDEN = [
    '........y..y..y.........',
    '.......yy.yyy.yy........',
    '........yyyyyyy.........',
    '.......yhhhhhhhy........',
    '.......hhhhhhhhh........',
    '.......heehhheeh........',
    '.......hhhhhhhhh........',
    '..aaaa.hhddddhhh.aaaa...',
    '.aaaaaabbbbbbbbbaaaaaa..',
    '.aaaaabbbbbybbbbbaaaaa..',
    '.cccccbbbyyyyybbbccccc..',
    '.aaaaabbbyyoyybbbaaaaa..',
    '.aaaaabbbyyyyybbbaaaaa..',
    '.ccccc.bbbbybbbb.ccccc..',
    '.aaaaa.bbbbbbbbb.aaaaa..',
    '.aaaaa.ttttttttt.aaaaa..',
    '.ccccc.ggggggggg.ccccc..',
    '.aaaaa.bbb...bbb.aaaaa..',
    '.yyyyy.bbb...bbb.yyyyy..',
    '.aaaaa.ccc...ccc.aaaaa..',
    '.aaaa..bbb...bbb..aaaa..',
    '.......bbbb..bbbb.......',
]


def warden(c, x, base, glow):
    tones = {'h': rgb('b0623e'), 'e': mix(rgb('4a2028'), rgb('ffd98a'), glow), 'd': rgb('7c4032'), 'a': rgb('94502f'), 'b': rgb('a35a38'), 'c': rgb('d9b08a'),
             'y': mix(rgb('b88632'), rgb('ffdf86'), glow), 'o': mix(rgb('d99a3a'), rgb('fff6d0'), glow), 't': TURQ, 'g': rgb('c9983c')}
    c.art(x - 12, base - len(WARDEN) + 1, WARDEN, tones)


def hall(c, x0, x1, top, base, f):
    """What lies under it all, and has for a very long time."""
    mid = (x0 + x1) // 2
    breath = 0.5 + 0.5 * math.sin(TAU * f / LOOP)
    dark, wall, brick = rgb('1c0c1a'), rgb('2e1522'), rgb('42202a')
    for y in range(top, base + 1):
        for x in range(x0, x1 + 1):
            round_ = min(x - x0, x1 - x)
            if y < top + max(0, 5 - round_) ** 1.2:
                continue
            c.px[y, x] = wall if (y - top) % 6 and (x + (y - top) // 6 * 5) % 11 else brick if y > top + 3 else dark
    for y in range(base - 1, base + 3):
        for x in range(x0 - 1, x1 + 2):
            c.px[y, x] = rgb('8a4a30') if y == base - 1 else rgb('6b3428') if (x // 5) % 2 else rgb('5a2c26')
    # A painted band, and pillars
    for x in range(x0 + 2, x1 - 1):
        k = (x - x0) % 8
        c.dot(x, top + 9 - (k if k < 4 else 8 - k) // 2, TURQ_D)
        c.dot(x, top + 12, rgb('7a4030'))
    for px in (x0 + 9, x0 + 25, x1 - 25, x1 - 9):
        for y in range(top + 2, base - 1):
            for i in range(-2, 3):
                c.dot(px + i, y, rgb('a0522f') if i == 1 else rgb('7c3c2a') if i > -2 else rgb('55282a'))
        for i in range(-3, 4):
            c.dot(px + i, top + 3, rgb('b8663a'))
            c.dot(px + i, base - 2, rgb('b8663a'))
        c.dot(px, top + 14, GOLD)
    c.halo(mid, base - 11, 34, rgb('ffb14e'), 0.35 + 0.5 * breath, (0.1, 0.2, 0.32))
    warden(c, mid, base - 2, 0.15 + 0.85 * breath)
    # The seal before him waits for its disc.
    for side in (-1, 1):
        sx = mid + side * 21
        for i in range(-2, 3):
            c.dot(sx + i, base - 2, rgb('c9983c'))
            c.dot(sx + i // 2, base - 3, rgb('8a5a30'))
        flame = (f // 3 + (side > 0) * 2) % 4
        c.dot(sx, base - 5, rgb('ff9a3c'))
        c.dot(sx, base - 6, GOLD if flame else rgb('ff9a3c'))
        c.dot(sx + (flame == 1) - (flame == 3), base - 7, PALE if flame % 2 else GOLD)
        c.halo(sx, base - 5, 8 + flame % 2, rgb('ffb14e'), 0.7, (0.1, 0.2, 0.32))
    r = random.Random(4)
    for _ in range(16):
        x, y, s = r.randrange(x0 + 4, x1 - 4), r.random(), r.choice([1, 1, 2])
        yy = top + 4 + (y + f / LOOP * s) % 1 * (base - top - 8)
        c.dot(x + 1.5 * math.sin(TAU * (f / LOOP * s + y)), yy, GOLD, 0.42)


def mine(c, x0, x1, base, f):
    """Someone dug here for gold, and stopped a little too close."""
    for x in range(x0, x1 + 1):
        for y in range(base - 9, base + 1):
            if min(x - x0, x1 - x) + (y - base + 9) > 1:
                c.px[y, x] = rgb('26111c') if (x * 5 + y * 3) % 7 else rgb('341824')
        c.px[base + 1, x] = rgb('5b3a2e') if x % 3 else rgb('8a5c42')
        c.px[base, x] = rgb('9a8f96') if x % 9 else rgb('b9b0b4')
    for px in range(x0 + 4, x1 - 2, 12):
        c.line(px, base - 9, px, base - 1, rgb('7a5138'))
        c.line(px + 1, base - 9, px + 1, base - 1, rgb('55362c'))
        c.line(px - 2, base - 9, px + 3, base - 9, rgb('8f6244'))
    lx = x0 + 15
    c.line(lx, base - 8, lx, base - 7, rgb('3a2430'))
    c.dot(lx, base - 6, PALE)
    c.dot(lx, base - 5, GOLD if f % 14 < 11 else rgb('ff9f4f'))
    c.halo(lx, base - 5, 11 + (f % 14 > 10), rgb('ffb14e'), 0.8, (0.12, 0.24, 0.4))
    # A cart with what he found
    cart = ['.gGgg..', 'mmmmmmm', 'mnnnnnm', '.mnnnm.', '.o...o.']
    c.art(x1 - 12, base - 5, cart, {'g': GOLD, 'G': PALE, 'm': rgb('8d8590'), 'n': rgb('5d5664'), 'o': rgb('3a3440')})


def river(c, x, wide, top, bottom, f):
    """A slot canyon, cut right down through every layer."""
    for y in range(top, bottom + 1):
        k = (y - top) / (bottom - top)
        lean = 2.4 * math.sin(y / 7.0)
        half = wide * (1 - 0.35 * k) + 0.8 * math.sin(y / 2.7)
        for i in range(-9, 10):
            if abs(i) < half:
                c.dot(x + i + lean, y, mix(SKY[5], INK, min(0.75, 0.2 + k * 0.75)))
            elif abs(i) < half + 1.2:
                c.dot(x + i + lean, y, mix(rock(x + i, y), rgb('ffc27a'), max(0, 0.4 - k * 0.5)) if i < 0 else rock(x + i, y, 0.35))
    for y in range(bottom - 5, bottom + 1):
        lean = 2.4 * math.sin(y / 7.0)
        for i in range(-6, 7):
            if abs(i) < wide * 0.68:
                wave = (i * 2 + y * 3 + f // 4) % 9
                c.dot(x + i + lean, y, TURQ_L if y == bottom - 5 and wave < 4 else TURQ if y < bottom - 3 else TURQ_D)


def vulture(c, x, y, f, big=True):
    beat = f % 40
    lift = (0, 1, 2, 1, 0, -1, -1, 0)[beat // 2] if beat < 16 else 0
    dark, edge = rgb('1c0f1e'), rgb('4a2a38')
    span = 8 if big else 5
    for i in range(1, span + 1):
        up = round((i / span) * (2 + lift) - (0.8 if i == span else 0))
        for side in (-1, 1):
            c.dot(x + side * i, y - up, dark)
            if i < span - 1:
                c.dot(x + side * i, y - up + 1, dark if i < span - 3 else edge)
    c.dot(x, y, dark)
    c.dot(x, y + 1, dark)
    c.dot(x, y + 2, edge)
    c.dot(x, y - 1, rgb('b8443a') if big else dark)


def tumbleweed(c, x, y, r, turn, dark=rgb('5b3a26')):
    lit, mid = rgb('d9a35c'), rgb('a8703a')
    for i in range(-r, r + 1):
        for j in range(-r, r + 1):
            d = math.hypot(i, j)
            if d > r + 0.2:
                continue
            a = math.atan2(j, i) + turn
            v = math.sin(a * 3 + d * 1.7) + math.sin(a * 5 - d * 2.3)
            if d > r - 0.9 or v > 0.5:
                c.dot(x + i, y + j, lit if j < -r * 0.2 and v > -0.4 else mid)
            elif v > -0.9:
                c.dot(x + i, y + j, dark)


def devil(c, x, base, high, f):
    """A whirl of dust, thin at the foot."""
    t = f / LOOP
    for j in range(high):
        k = j / high
        cx = x + 3.4 * math.sin(TAU * (t + k * 0.45)) * k + 0.8 * math.sin(TAU * (3 * t - k))
        half = 0.8 + 5.2 * k ** 1.25
        for i in range(-7, 8):
            if abs(i) > half:
                continue
            v = math.sin(TAU * (i / 7 - 6 * t + j * 0.21))
            if v > -0.1 + k * 0.35:
                c.dot(cx + i, base - j, rgb('f0b47c') if v > 0.72 else rgb('c97b52'), 0.72 - 0.35 * k)


GROUND = 73


def ground(x):
    return GROUND + round(1.3 * math.sin(x / 23.0 + 0.6) + 0.8 * math.sin(x / 9.0))


def backdrop():
    """All that stands still."""
    c = Canvas(256, 120)
    c.bands(0, 68, SKY, 0.5)
    sun(c, 181, 53, 21, 0)
    sky = c.px.copy()
    mesas(c, 68, 11, rgb('8d3f55'), rgb('b85a55'), (5, 12), 9, (7, 20))
    mesas(c, 70, 5, rgb('6a2f4e'), rgb('94464f'), (3, 9), 10, (6, 16))
    far = c.px.copy()
    return sky, far


SKYLINE = None


def banner(f):
    global SKYLINE
    if SKYLINE is None:
        SKYLINE = backdrop()
    c = Canvas(256, 120)
    t = f / LOOP
    c.bands(0, 68, SKY, 0.5)
    stars(c, f, 120, 46, 3, lambda x, y: math.hypot(x - 181, y - 53) > 30)
    sun(c, 181, 53, 21, f)
    changed = (SKYLINE[0] != SKYLINE[1]).any(-1)
    c.px[changed] = SKYLINE[1][changed]
    # The plain in between
    for y in range(66, 76):
        c.px[y] = mix(rgb('94464f'), rgb('b9552f'), (y - 66) / 7 if y < 73 else 1)
        c.px[y, (c.xs[0] * 5 + y * 11) % 37 < 9] = mix(rgb('b85a55'), rgb('cf6a38'), min(1, (y - 66) / 7))
    vulture(c, 41 + 17 * math.cos(TAU * t), 20 + 5 * math.sin(TAU * t), int(f))
    vulture(c, 226 - 13 * math.cos(TAU * t + 1), 24 + 4 * math.sin(TAU * t + 1), int(f) + 13)
    vulture(c, 128 + 12 * math.cos(TAU * t + 3), 45 + 3 * math.sin(TAU * t + 3), int(f) + 27, False)
    devil(c, 148 + 5 * math.sin(TAU * t), 71, 19, f)
    mesa(c, 30, 74, 26, 39, f)
    town(c, 78, 72, int(f))
    arch(c, 226, 73, 21, 28, 8)

    # The land, cut open
    for x in range(c.w):
        g = ground(x)
        for y in range(g, c.h):
            up = y - g
            c.px[y, x] = SAND[0] if up == 0 else SAND[1] if up < 3 and (x + y) % 5 else SAND[2] if up < 4 else rock(x, y, min(0.5, max(0, (y - 84) / 70)))
            if up == 0 and (x * 13) % 17 < 5:
                c.px[y, x] = mix(SAND[0], rgb('ffc27a'), 0.5)
            if up > 5 and (x * 31 + y * 17) % 97 == 0:
                c.px[y, x] = mix(c.px[y, x], INK, 0.35)
    # Turquoise, where the dark begins
    r = random.Random(21)
    for n in range(17):
        x, y = r.randrange(6, 250), r.randrange(84, 118)
        v = 0.5 + 0.5 * math.sin(TAU * (t * r.choice([1, 2]) + r.random()))
        for i, j in ((0, 0), (1, 0), (0, 1), (2, 1), (-1, 1)):
            c.dot(x + i, y + j, TURQ_L if v > 0.86 and (i, j) == (0, 0) else TURQ if (i + j) % 2 == 0 else TURQ_D)
    river(c, 66, 6.2, ground(66) - 1, 117, int(f))
    hall(c, 88, 172, 82, 114, int(f))
    mine(c, 194, 250, 98, int(f))
    for x, high, arms, small in ((10, 17, ((1, 7, 4), (-1, 9, 3)), False), (76, 9, ((1, 4, 2),), True), (160, 13, ((-1, 5, 4), (1, 7, 2)), True), (248, 20, ((-1, 8, 5),), False)):
        saguaro(c, x, ground(x), high, arms, small)
    for x, seed in ((22, 1), (52, 2), (134, 3), (176, 4), (196, 5), (238, 6)):
        brush(c, x, ground(x), seed)
    # It rolls through once a loop, and nobody knows where it goes.
    k = t
    x = -9 + 274 * k
    hop = abs(math.sin(math.pi * 9 * k)) * (5 + 3 * math.sin(TAU * 2 * k + 1))
    tumbleweed(c, x, ground(int(np.clip(x, 0, 255))) - 5 - hop, 4, x / 4.2)
    c.halo(181, 60, 60, rgb('ff9d4e'), 0.22, (0.05, 0.1, 0.16))
    title(c, 55, 9, -30 + 250 * min(1, max(0, (t - 0.12) * 2.6)))
    return c.px


# ---- The logo: the same evening, through the seal of the sun

def logo(f, size=80):
    c = Canvas(size, size)
    t = f / LOOP
    mid = (size - 1) / 2
    c.bands(4, 56, SKY, 0.5)
    stars(c, f, 60, 34, 8)
    sun(c, 40, 41, 18, f)
    c.px[55:62] = rgb('94464f')
    mesas(c, 58, 2, rgb('8d3f55'), rgb('b85a55'), (4, 11), 5, (6, 12))
    # An arch with the sun in it
    arch(c, 40, 60, 25, 34, 9)
    for x in range(size):
        g = 59 + round(1.2 * math.sin(x / 11.0) + 0.6 * math.sin(x / 5.0))
        for y in range(g, size):
            up = y - g
            c.px[y, x] = SAND[0] if up == 0 else SAND[1] if up < 2 else rock(x * 1.4, y + 12, 0.1)
    saguaro(c, 18, 60, 15, ((1, 6, 4),), True)
    saguaro(c, 62, 60, 11, ((-1, 4, 3), (1, 6, 2)), True)
    brush(c, 51, 60, 7)
    vulture(c, 40 + 13 * math.cos(TAU * t), 17 + 3 * math.sin(TAU * t), int(f))
    x = -4 + 88 * t
    tumbleweed(c, x, 56 - abs(math.sin(math.pi * 5 * t)) * 5, 3, x / 3.2)
    # The rim: carved sandstone, with rays of gold and stones of turquoise
    d, a = np.hypot(c.xs - mid, c.ys - mid), np.arctan2(c.ys - mid, c.xs - mid)
    lit = -(c.xs - mid) - (c.ys - mid)
    ring = (d > 30.6) & (d <= 39.6)
    stone = np.array([rgb('6b2f2a'), rgb('8f4430'), rgb('b05c38'), rgb('cf7c4a')])
    tone = np.clip(np.floor((lit / 58 + 0.5) * 3.4 + (c.dither - 0.5) * 0.8), 0, 3).astype(int)
    c.px[ring] = stone[tone][ring]
    teeth = np.abs(((a / TAU * 24) % 1) - 0.5)
    ray = ring & (d > 32.4) & (d < 32.6 + 5.4 * (1 - teeth * 2.4))
    gleam = np.cos(a - TAU * t) > 0.9
    c.px[ray] = np.where((lit > 0)[..., None], rgb('f2c25c'), rgb('b9822f'))[ray]
    c.px[ray & gleam] = PALE
    c.px[(d > 30.6) & (d <= 31.8)] = rgb('3c1a22')
    c.px[(d > 38.7) & (d <= 39.6)] = rgb('3c1a22')
    c.px[(d > 29.4) & (d <= 30.6)] = mix(INK, rgb('5a2f3d'), 0.3)
    for n in range(8):
        b = TAU * (n + 0.5) / 8
        bx, by = mid + math.cos(b) * 35.4, mid + math.sin(b) * 35.4
        near = np.abs(c.xs - bx) + np.abs(c.ys - by)
        c.px[near < 4.2] = rgb('3c1a22')
        c.px[near < 3.2] = TURQ_D
        c.px[(near < 3.2) & (c.xs + c.ys < bx + by + 0.4)] = TURQ
        c.dot(bx - 1, by - 1, TURQ_L)
        if math.cos(b - TAU * t) > 0.9:
            c.dot(bx, by - 1, rgb('ffffff'))
    return c.px


def seal(size=80):
    ys, xs = np.mgrid[0:size, 0:size]
    return (np.hypot(xs - (size - 1) / 2, ys - (size - 1) / 2) <= 39.6).astype(np.uint8) * 255


# ---- Headings: a strip of the same evening, with something from the mod at either end

SMALL = {
    'A': ['..###..', '..###..', '.##.##.', '.##.##.', '.##.##.', '##...##', '#######', '##...##', '##...##'],
    'B': ['######.', '##...##', '##...##', '##...##', '######.', '##...##', '##...##', '##...##', '######.'],
    'C': ['.#####.', '##...##', '##.....', '##.....', '##.....', '##.....', '##.....', '##...##', '.#####.'],
    'D': ['#####..', '##..##.', '##...##', '##...##', '##...##', '##...##', '##...##', '##..##.', '#####..'],
    'E': ['######', '##....', '##....', '##....', '#####.', '##....', '##....', '##....', '######'],
    'F': ['######', '##....', '##....', '##....', '#####.', '##....', '##....', '##....', '##....'],
    'G': ['.#####.', '##...##', '##.....', '##.....', '##.####', '##...##', '##...##', '##...##', '.#####.'],
    'H': ['##...##', '##...##', '##...##', '##...##', '#######', '##...##', '##...##', '##...##', '##...##'],
    'I': ['####', '.##.', '.##.', '.##.', '.##.', '.##.', '.##.', '.##.', '####'],
    'L': ['##....', '##....', '##....', '##....', '##....', '##....', '##....', '##....', '######'],
    'M': ['##....##', '###..###', '########', '##.##.##', '##.##.##', '##....##', '##....##', '##....##', '##....##'],
    'N': ['##...##', '###..##', '###..##', '####.##', '##.#.##', '##.####', '##..###', '##..###', '##...##'],
    'O': ['.#####.', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '.#####.'],
    'P': ['######.', '##...##', '##...##', '##...##', '######.', '##.....', '##.....', '##.....', '##.....'],
    'Q': ['.#####.', '##...##', '##...##', '##...##', '##...##', '##...##', '##.#.##', '##..##.', '.###.##'],
    'R': ['######.', '##...##', '##...##', '##...##', '######.', '##.##..', '##..##.', '##...##', '##...##'],
    'S': ['.#####.', '##...##', '##.....', '###....', '.#####.', '....###', '.....##', '##...##', '.#####.'],
    'T': ['########', '...##...', '...##...', '...##...', '...##...', '...##...', '...##...', '...##...', '...##...'],
    'U': ['##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '##...##', '.#####.'],
    'V': ['##...##', '##...##', '##...##', '##...##', '.##.##.', '.##.##.', '.##.##.', '..###..', '..###..'],
    'W': ['##....##', '##....##', '##....##', '##....##', '##.##.##', '##.##.##', '########', '###..###', '##....##'],
    'Y': ['##...##', '##...##', '.##.##.', '.##.##.', '..###..', '..###..', '..###..', '..###..', '..###..'],
}
BEATS = 24
STRIP = (208, 26)


def thing(name):
    img = np.array(Image.open(os.path.join(TEXTURES, name + '.png')).convert('RGBA')).astype(np.float64)
    return img[:16, :16]


def strip_shape(w, h):
    shape = np.full((h, w), 255, dtype=np.uint8)
    for j, cut in enumerate((3, 2, 1)):
        shape[[j, h - 1 - j], :cut] = 0
        shape[[j, h - 1 - j], w - cut:] = 0
    return shape


def dune(x, h, t):
    return h - 6 + 0.9 * math.sin(x / 17.0 + 1) + 0.6 * math.sin(x / 7.0)


def heading(f, text, left, right):
    w, h = STRIP
    c = Canvas(w, h)
    t = f / BEATS
    c.bands(0, h, SKY[1:9], 0.45)
    r = random.Random(text)
    for _ in range(22):
        x, y, p = r.randrange(w), r.randrange(h - 12), r.random()
        c.dot(x, y, rgb('f0dcd8'), 0.6 if math.sin(TAU * (t + p)) > 0.3 else 0.28)
    # Low hills, in an order of their own on every strip
    for _ in range(7):
        x, half, high = r.randrange(w), r.randrange(6, 20), r.randrange(3, 8)
        for i in range(-half - 3, half + 4):
            top = h - 6 - (high if abs(i) <= half else high * 0.5)
            for y in range(int(top), h - 4):
                c.dot(x + i, y, rgb('b85a55') if y == int(top) else rgb('863c53'))
    for x in range(w):
        g = int(round(dune(x, h, t)))
        for y in range(g, h):
            c.px[y, x] = mix(SAND[0], rgb('ffc27a'), 0.4) if y == g else SAND[1] if y < g + 2 else ROCK[(y - g + x // 40) % 4]
    # Dust that the wind takes along
    for n in range(9):
        x, y = (r.random() + t * r.choice([1, 1, 2])) % 1 * w, h - 7 - r.random() * 5
        c.dot(x, y, rgb('ffcf9a'), 0.45)
    mask = words(text, SMALL, 2, 7)
    mh, mw = mask.shape
    x0, y0 = (w - mw) // 2, 6
    full = np.zeros((h, w), dtype=bool)
    full[y0:y0 + mh, x0:x0 + mw] = mask
    c.px[grown(full, [(1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, 1), (0, 2)])] = INK
    for j in range(mh):
        c.px[y0 + j, full[y0 + j]] = PALE if j < 2 else CREAM if j < 5 else rgb('f3bd7c')
    for n, (name, x) in enumerate(((left, 9), (right, w - 25))):
        img = thing(name)
        solid = img[..., 3] > 60
        bottom = int(np.nonzero(solid.any(1))[0][-1])
        y = round(dune(x + 8, h, 0)) - 15 - (1 if math.sin(TAU * (t + n * 0.5)) > 0.2 else 0)
        for j in range(16):
            for i in range(16):
                if solid[j, i]:
                    c.dot(x + i, y + j + 15 - bottom, img[j, i, :3], img[j, i, 3] / 255)
    c.px[0, :], c.px[-1, :], c.px[:, 0], c.px[:, -1] = INK, INK, INK, INK
    for a, b in ((1, 2), (2, 1), (1, 1)):
        for y in (a, h - 1 - a):
            c.px[y, b] = c.px[y, w - 1 - b] = INK
    return c.px


HEADINGS = {
    'features': ('WHAT AWAITS YOU', 'item/sun_disc', 'item/drifters_iron'),
    'land': ('THE LAND', 'block/desert_marigold', 'block/agave'),
    'town': ('THE GHOST TOWN', 'item/drifters_iron', 'item/gold_pan'),
    'mesa': ('THE HOLLOW MESA', 'item/sun_disc', 'item/sunstone'),
    'wildlife': ('CREATURES', 'item/snake_rattle', 'item/lasso'),
    'things': ('THINGS TO FIND', 'item/turquoise', 'item/gold_pan'),
    'versions': ('VERSIONS', 'item/turquoise', 'item/turquoise'),
    'install': ('GETTING STARTED', 'item/lasso', 'item/saguaro_fruit'),
    'ride': ('YOUR FIRST DAYS', 'item/gold_pan', 'item/sun_disc'),
    'recipes': ('RECIPES', 'item/lasso', 'item/gold_pan'),
    'commands': ('COMMANDS', 'item/snake_rattle', 'item/sunstone'),
    'questions': ('QUESTIONS', 'block/sagebrush', 'block/juniper_sapling'),
    'building': ('BUILDING', 'item/turquoise', 'block/desert_marigold'),
}


def divider(f, w=208, h=13):
    """A line of sand, with a tumbleweed going along it. Clear above and below."""
    c = Canvas(w, h)
    c.px[:] = -1
    t = f / BEATS / 2
    for x in range(w):
        y = 9 + 0.9 * math.sin(x / 17.0) + 0.5 * math.sin(x / 7.0)
        edge = min(x, w - 1 - x)
        if edge < 40 and (x * 7) % 13 > edge * 13 / 40:
            continue
        top = int(round(y))
        c.dot(x, top, mix(SAND[0], rgb('ffc27a'), 0.4))
        c.dot(x, top + 1, SAND[1])
        if edge > 60:
            c.dot(x, top + 2, SAND[2])
    x = 14 + (w - 28) * t
    tumbleweed(c, x, 5 - round(abs(math.sin(math.pi * 8 * t)) * 2), 3, x / 3.2)
    return c.px


# ---- Making files of it

def scaled(px, by):
    return np.repeat(np.repeat(px, by, 0), by, 1).astype(np.uint8)


def still(px, by, path, alpha=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = Image.fromarray(scaled(px, by), 'RGB') if alpha is None else Image.fromarray(np.dstack([scaled(px, by), scaled(alpha[..., None], by)[..., 0]]), 'RGBA')
    colours = img.getcolors(256)
    if alpha is None and colours:
        flat = Image.new('P', img.size)
        flat.putpalette(sum((list(c) for _, c in colours), []))
        img = img.quantize(palette=flat, dither=Image.Dither.NONE)
    img.save(path, optimize=True)
    return os.path.getsize(path)


def moving(frames, by, path, ms, alpha=None):
    """One palette for all pictures, and in each only what has changed since the last."""
    os.makedirs(os.path.dirname(path), exist_ok=True)
    stack = np.stack(frames).astype(np.uint8)
    codes = stack[..., 0].astype(np.uint32) << 16 | stack[..., 1].astype(np.uint32) << 8 | stack[..., 2]
    colours, index = np.unique(codes, return_inverse=True)
    index = index.reshape(codes.shape)
    if len(colours) > 255:
        # Fold the rarest colours into their nearest neighbours.
        count = np.bincount(index.ravel())
        keep = np.argsort(-count)[:255]
        table = np.stack([colours >> 16 & 255, colours >> 8 & 255, colours & 255], 1).astype(int)
        to = np.array([np.argmin(((table[keep] - t) ** 2 * [3, 4, 2]).sum(1)) for t in table])
        index = to[index]
        table = table[keep]
        lost = len(colours) - 255
    else:
        table, lost = np.stack([colours >> 16 & 255, colours >> 8 & 255, colours & 255], 1), 0
    clear = len(table)
    palette = [int(v) for v in table.ravel()] + [0, 0, 0]
    images, before = [], None
    for picture in index:
        shown = picture.copy()
        if before is not None:
            shown[picture == before] = clear
        if alpha is not None:
            shown[alpha == 0] = clear
        before = picture
        img = Image.fromarray(np.repeat(np.repeat(shown.astype(np.uint8), by, 0), by, 1), 'P')
        img.putpalette(palette)
        img.info['transparency'] = clear
        images.append(img)
    images[0].save(path, save_all=True, append_images=images[1:], duration=ms, loop=0, transparency=clear, disposal=1, optimize=False)
    return os.path.getsize(path), len(table), lost


def moving_clear(frames, by, path, ms):
    """For pictures with holes that move: every one whole, and wiped before the next."""
    colours = sorted({tuple(int(v) for v in px) for p in frames for px in p.reshape(-1, 3) if px[0] >= 0})
    look = {c: i for i, c in enumerate(colours)}
    images = []
    for p in frames:
        index = np.array([[look.get(tuple(int(v) for v in px), len(colours)) for px in row] for row in p], dtype=np.uint8)
        img = Image.fromarray(np.repeat(np.repeat(index, by, 0), by, 1), 'P')
        img.putpalette([v for c in colours for v in c] + [0, 0, 0])
        images.append(img)
    images[0].save(path, save_all=True, append_images=images[1:], duration=ms, loop=0, transparency=len(colours), disposal=2, optimize=False)
    return os.path.getsize(path), len(colours)


# Pictures from the game for the pages, out of screenshots/. The numbers cut out a part: left, top, width.
SHOTS = {
    'canyon': ('canyon-over',), 'canyon-river': ('canyon-river',), 'arch': ('arch',), 'hoodoos': ('hoodoos',),
    'ghost-town': ('town-street',), 'ghost-town-above': ('town-above',), 'drifter': ('drifter', 317, 215, 640),
    'hollow-mesa': ('mesa',), 'cliff-village': ('village',), 'hall': ('hall',), 'sun-warden': ('warden',),
    'creatures': ('creatures', 0, 160, 992), 'vultures': ('vultures',),
}


def shots():
    os.makedirs(os.path.join(OUT, 'shots'), exist_ok=True)
    for name, (source, *part) in SHOTS.items():
        image = Image.open(os.path.join(ROOT, 'screenshots', source + '.png')).convert('RGB')
        if part:
            left, top, wide = part
            image = image.crop((left, top, left + wide, top + wide * 9 // 16)).resize((1280, 720), Image.NEAREST)
        image.save(os.path.join(OUT, 'shots', name + '.jpg'), quality=86, optimize=True, progressive=True)


def main(what):
    if 'banner' in what:
        frames = [banner(f / 2) for f in range(LOOP * 2)]
        print('banner.gif', moving(frames, 4, os.path.join(OUT, 'banner.gif'), 50))
        print('banner.png', still(frames[50], 4, os.path.join(OUT, 'banner.png')))
        # For the mod lists of Forge and NeoForge: the name and the land.
        for name in ('redreaches_banner.png', 'redreaches_logo.png'):
            print(name, still(frames[50][:78, 10:246], 2, os.path.join(RES, name)))
    if 'logo' in what:
        frames, shape = [logo(f) for f in range(LOOP)], seal()
        print('logo.gif', moving(frames, 6, os.path.join(OUT, 'logo.gif'), 100, shape))
        print('logo.png', still(frames[70], 6, os.path.join(OUT, 'logo.png'), shape))
        for path in (os.path.join(RES, 'redreaches_icon.png'), os.path.join(RES, 'assets', 'redreaches', 'icon.png')):
            print(os.path.basename(path), still(frames[70], 2, path, shape))
    if 'headings' in what:
        for name, (text, left, right) in HEADINGS.items():
            print(name, moving([heading(f, text, left, right) for f in range(BEATS)], 3, os.path.join(OUT, 'headings', name + '.gif'), 120, strip_shape(*STRIP)))
        print('divider', moving_clear([divider(f) for f in range(BEATS * 2)], 3, os.path.join(OUT, 'divider.gif'), 100))
    if 'shots' in what:
        shots()


if __name__ == '__main__':
    main(sys.argv[1:] or ['banner', 'logo', 'headings', 'shots'])
