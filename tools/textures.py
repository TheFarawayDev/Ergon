"""Draws every Ergon texture from code. Run through generate.py.

Style rules, to sit next to vanilla: 16x16, five-step colour ramps lit from the top left, no gradients or blur.
"""
import os
import random
from PIL import Image

RAMPS = {  # dark -> light
    'pelos': ['4a3527', '6b4e3b', '8e6b52', 'ad8a6d', 'cdae90'],
    'chalkos': ['5e2718', '8f452c', 'c26a45', 'e58d63', 'fbbd95'],
    'sideros': ['3f3f47', '6c6c75', '9a9aa3', 'c6c6cd', 'f0f0f4'],
    'chrysos': ['74430c', 'b0741a', 'e0a92c', 'f9d849', 'fffa9e'],
    'adamas': ['0d4f55', '1b8488', '35c0bb', '7be9de', 'd6fff8'],
    'wood': ['3b2a17', '5a4125', '7b5c35', '9b7849', 'b8945e'],
    'gray': ['6a6a6a', '6a6a6a', 'b4b4b4', 'dadada', 'ffffff'],
    'steel': ['17191f', '262932', '383c48', '4f5463', '6f7687'],
    'copper': ['5e2718', '8f452c', 'c26a45', 'e58d63', 'fbbd95'],
    'glow': ['0e4a5a', '1a8aa0', '2fd0e0', '8ff5f5', 'e8ffff'],
    'dim': ['14222a', '1d323b', '28444e', '33545e', '426871'],
    'fire': ['7a1c08', 'c8430f', 'f2831c', 'ffc93f', 'fff2a8'],
    'violet': ['37194f', '5c2d82', '8a4cc0', 'b57be6', 'e2bdff'],
}


def rgb(h, a=255):
    return int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a


def ramp(name, i):
    return rgb(RAMPS[name][max(0, min(4, i))])


def new(w=16, h=16):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def art(rows, colors, size=16):
    """Pixel art from text. `colors` maps a character to an RGBA tuple; '.' is transparent."""
    img = new(size, size)
    assert len(rows) == size, len(rows)
    for y, row in enumerate(rows):
        assert len(row) == size, (y, row, len(row))
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), colors[c])
    return img


def shades(name, chars='12345'):
    return {c: ramp(name, i) for i, c in enumerate(chars)}


def noise(name, seed, weights=(0, 1, 5, 3, 0), w=16, h=16):
    rnd, img = random.Random(seed), new(w, h)
    for y in range(h):
        for x in range(w):
            img.putpixel((x, y), ramp(name, rnd.choices(range(5), weights)[0]))
    return img


def bevel(img, name, x0=0, y0=0, x1=15, y1=15):
    for i in range(x0, x1 + 1):
        img.putpixel((i, y0), ramp(name, 4))
        img.putpixel((i, y1), ramp(name, 0))
    for j in range(y0 + 1, y1):
        img.putpixel((x0, j), ramp(name, 3))
        img.putpixel((x1, j), ramp(name, 1))
    img.putpixel((x0, y1), ramp(name, 1))
    img.putpixel((x1, y0), ramp(name, 2))
    return img


def meander(img, y, dark):
    """A six-pixel-high Greek key that repeats every eight pixels."""
    for j, row in enumerate(['######..', '#....#..', '#.#..#..', '#.####..', '#.......', '########']):
        for x in range(16):
            if row[x % 8] == '#':
                img.putpixel((x, y + j), dark)
    return img


# ------------------------------------------------------------------ items
# Items use seven tones whose shadows lean cool and whose highlights lean warm, with outlines that are darkest on the
# side away from the light. That is what makes vanilla's items look solid.

TONES = {
    'pelos': '2e1d18 5a3a2c 7d5440 a07358 bf9274 dab595 f2dcc0',
    'chalkos': '3f140f 75301f a84d30 d06f45 ee9560 fdbd87 ffe6c4',
    'sideros': '23242c 4a4c58 747785 a0a3ae c8cbd2 e6e9ed ffffff',
    'chrysos': '4f260a 8f5410 c48318 ebb02a fbd74c fff08a fffdd8',
    'adamas': '06303a 0f5f69 1c9296 3dc4bd 7ae8da b5fbee f0fffb',
    'steel': '0d0e13 1c1e26 2e313c 454957 626879 868da0 b3bac9',
    'gray': '3c3c3c 6b6b6b 929292 b6b6b6 d6d6d6 f0f0f0 ffffff',
    'red': '3d0508 7a0b10 b3161a e0312a ff5f45 ff9a73 ffe0c0',
    'amber': '5a2a06 a05a0c d98a16 f9b92e ffdc5c fff29c ffffe6',
    'aether': '1c1a52 3a3a96 5a62d6 7f95f5 9fd0ff cdf2ff ffffff',
    'cork': '2f1c10 573820 7d5531 a5774a c79a68 e0bb8b f2d9b4',
    'patina': '14453f 1f6a5c 2f8f79 4fb396 7fd0b2 b0e8d0 e0fff0',
}
TONES = {k: [rgb(h) for h in v.split()] for k, v in TONES.items()}


def tones(name, chars='0123456'):
    return {c: TONES[name][i] for i, c in enumerate(chars)}


def outlined(img, t, soft=1):
    """Adds a one-pixel outline: tone `soft` on the lit side, the darkest tone on the shaded side."""
    out = img.copy()
    for y in range(16):
        for x in range(16):
            if img.getpixel((x, y))[3]:
                continue
            near = [(a, b) for a, b in ((1, 0), (0, 1), (-1, 0), (0, -1)) if 0 <= x + a < 16 and 0 <= y + b < 16 and img.getpixel((x + a, y + b))[3]]
            if near:
                lit = all(a > 0 or b > 0 for a, b in near)
                out.putpixel((x, y), t[soft] if lit else t[0])
    return out


def sheet_metal(tier):
    """A stack-of-one plate: skewed top face with an engraved key, and a two-tone front edge."""
    t, img = TONES[tier], new()
    put = img.putpixel
    # top face: 9 rows, each row shifted; drawn as a diamond-ish parallelogram
    left = [7, 5, 3, 1, 1, 2, 3, 4]
    right = [12, 13, 14, 14, 14, 12, 10, 8]
    for i in range(8):
        y = 3 + i
        for x in range(left[i], right[i] + 1):
            put((x, y), t[4 if x + 2 * y < 19 else 3])
    for i in range(8):          # rim: bright at the back-left, shaded at the front-right
        y = 3 + i
        if i < 4:
            put((left[i], y), t[6 if i in (1, 2) else 5]), put((left[i] + 1, y), t[5])
            put((right[i], y), t[4 if i < 2 else 2])
        else:
            put((left[i], y), t[5 if i < 6 else 4])
            put((right[i], y), t[2]), put((right[i] - 1, y), t[2])
    for x in range(7, 13):
        put((x, 3), t[5])
    face = img.copy()           # front edge, two pixels thick
    for x in range(1, 15):
        ys = [y for y in range(16) if face.getpixel((x, y))[3]]
        low = max(ys)
        put((x, low + 1), t[2 if x < 6 else 1])
        put((x, low + 2), t[1])
    # per-tier finish on the top face
    if tier == 'pelos':         # fired clay: pits and a hairline crack
        for x, y, c in ((6, 5, 2), (10, 5, 2), (9, 5, 5), (4, 7, 2), (11, 7, 2), (7, 7, 2), (8, 8, 2), (8, 9, 1), (6, 8, 5), (9, 7, 5)):
            put((x, y), t[c])
    elif tier == 'chalkos':     # patina creeping in from the edge
        p = TONES['patina']
        for x, y, c in ((12, 5, 3), (13, 6, 2), (12, 6, 4), (11, 6, 3), (12, 7, 2), (11, 7, 3), (4, 8, 3), (5, 8, 2), (5, 9, 3), (3, 7, 4)):
            put((x, y), p[c])
        for x, y in ((7, 5), (8, 5), (6, 6)):
            put((x, y), t[5])
    elif tier == 'sideros':     # four rivets
        for x, y in ((8, 4), (12, 6), (4, 6), (8, 9)):
            put((x, y), t[6]), put((x + 1, y), t[1])
    elif tier == 'chrysos':     # a polished streak
        for x, y in ((9, 4), (8, 5), (7, 6), (6, 7), (5, 8), (10, 4), (9, 5), (8, 6), (7, 7), (6, 8)):
            put((x, y), t[6 if x + y == 13 else 5])
        for x, y in ((12, 5), (11, 6), (10, 7), (9, 8)):
            put((x, y), t[5])
    else:                       # cut facets
        for x, y, c in ((7, 5, 6), (8, 5, 5), (9, 5, 5), (6, 6, 5), (7, 6, 6), (8, 6, 2), (9, 6, 2), (10, 6, 3), (7, 7, 5), (8, 7, 2), (9, 7, 1), (8, 8, 2), (11, 5, 5), (12, 5, 6), (4, 7, 6), (5, 7, 5)):
            put((x, y), t[c])
    return outlined(img, t)


def shard(img, t, x0, y0, x1, y1, width):
    """One crystal from its foot (x0, y0) to its tip (x1, y1): lit facet, bright ridge, shaded facet, sharp point."""
    length = ((x1 - x0) ** 2 + (y1 - y0) ** 2) ** 0.5
    ax, ay = (x1 - x0) / length, (y1 - y0) / length
    for y in range(16):
        for x in range(16):
            along = (x - x0) * ax + (y - y0) * ay
            across = (x - x0) * -ay + (y - y0) * ax      # negative = the lit, left-hand side
            left = length - along
            half = min(width / 2, 0.45 + left * 0.45)    # taper to the point
            if along < -0.5 or left < -0.3 or abs(across) > half:
                continue
            f = across / half
            c = 4 if f < -0.35 else 5 if f < 0.05 else 3 if f < 0.5 else 2
            if left < 1.2:
                c = 6
            elif along < 1.5:
                c = max(1, c - 2)                        # the foot sits in shadow
            elif along < 3:
                c -= 1
            img.putpixel((x, y), t[c])


# Every tier grows a bigger cluster: (foot x, foot y, tip x, tip y, width), back to front.
CLUSTERS = {
    'pelos': [(9, 12, 12, 7, 3), (6, 12, 5, 5, 4)],
    'chalkos': [(10, 12, 13, 6, 3), (5, 12, 2, 7, 3), (8, 13, 8, 3, 4)],
    'sideros': [(9, 12, 12, 3, 4), (5, 12, 2, 8, 3), (6, 13, 5, 3, 4), (10, 13, 13, 9, 3)],
    'chrysos': [(5, 12, 2, 5, 3), (10, 12, 13, 4, 4), (7, 12, 7, 1, 4), (4, 13, 2, 10, 3), (9, 13, 11, 8, 3)],
    'adamas': [(4, 12, 1, 5, 3), (11, 12, 14, 4, 4), (7, 12, 7, 0, 5), (4, 13, 4, 7, 3), (11, 13, 14, 10, 3), (8, 13, 10, 7, 3)],
}


def crystal(tier):
    t, img = TONES[tier], new()
    for s in CLUSTERS[tier]:
        layer = new()
        shard(layer, t, *s)
        for y in range(16):     # a dark seam where a front crystal overlaps one behind it
            for x in range(16):
                if layer.getpixel((x, y))[3] or not img.getpixel((x, y))[3]:
                    continue
                if x > 0 and layer.getpixel((x - 1, y))[3] or x < 15 and layer.getpixel((x + 1, y))[3] or y < 15 and layer.getpixel((x, y + 1))[3]:
                    img.putpixel((x, y), t[1])
        img.alpha_composite(layer)
    return outlined(img, t)


WRENCH = [  # 0-6 steel, a-f copper grip, G/H gold collar
    '..........000...',
    '.........0540...',
    '........0540..0.',
    '........0530.050',
    '........05300540',
    '........05555430',
    '.......054444430',
    '......0HG433320.',
    '.....0dHGG2000..',
    '....0eca0G0.....',
    '...0edba00......',
    '..0fcba0........',
    '.0edbb0.........',
    '0ecba0..........',
    '0dbb0...........',
    '.000............']

MODULE = [  # k-q steel body, 1-5 screen, y/Y gold
    '................',
    '..kkkkkkkkkkkk..',
    '.kpqqppppppoonk.',
    '.kpYonnnnnnmYnk.',
    '.konk000000konk.',
    '.konk01100 0onk.',
    '.konk0153000nmk.',
    '.konk1300313nmk.',
    '.konk3000151nmk.',
    '.konk0000010nmk.',
    '.kom6nnnnnnnnmk.',
    '.koYnRnGnnnnYmk.',
    '.kmmmmmmmmmmmlk.',
    '..kkkkkkkkkkkk..',
    '...Yy.Yy.Yy.Yy..',
    '...Yy.Yy.Yy.Yy..']

FLASK = [  # round flask, for flux that is still mostly powder
    '................',
    '......CDDB......',
    '......CDBA......',
    '......gWgg......',
    '......gW.g......',
    '......gW.g......',
    '.....gW...g.....',
    '....gW.....g....',
    '...gW3445433g...',
    '...gW2356432g...',
    '...g23455321g...',
    '...g12344321g...',
    '....g123321Wg...',
    '....gg1221gg....',
    '......gggg......',
    '................']
FLASK = [r[:16] for r in FLASK]

JAR = [  # six-sided lantern jar in a copper collar
    '................',
    '.....CDDDBA.....',
    '.....cdddba.....',
    '....0edccba0....',
    '....gWgggggg....',
    '...gW......gg...',
    '..gW..4554..gg..',
    '..gW.456654.Wg..',
    '..gW34566543Wg..',
    '..gW34555443Wg..',
    '..g.23444332Wg..',
    '..gg12333221gg..',
    '...gg122221gg...',
    '...0edccccba0...',
    '....00000000....',
    '................']

VESSEL = [  # tall two-handled vessel, gold fittings, starlight inside
    '......HYYG......',
    '.......YG.......',
    '......HYYG......',
    '......gWgg......',
    '..HYY.gW.g.YYG..',
    '.H..YYgW6gYY..G.',
    '.Y...gW.5.g...G.',
    '.Y..gW.456.g..G.',
    '..Y.gW45643g.G..',
    '...YgW56542gG...',
    '....g456532g....',
    '....g.3432.g....',
    '.....g2321g.....',
    '......g22g......',
    '......HYYG......',
    '.....HYYYGG.....']


# What each stat module shows on its 6x6 screen, and in which tone.
STAT_ICONS = {
    'speed': ('8ff5f5', '2fd0e0', ['1.2...', '.1.2..', '..1.2.', '..1.2.', '.1.2..', '1.2...']),
    'output': ('b6ff8a', '4fc04a', ['..11..', '.1111.', '111111', '..22..', '..22..', '..22..']),
    'efficiency': ('fff29c', 'f0c02c', ['...11.', '..11..', '.1111.', '..22..', '.22...', '.2....']),
    'luck': ('ffb0f5', 'd45fd0', ['.11.11', '.11.11', '...2..', '.11.11', '.11.11', '..2...']),
    'potency': ('ff9a73', 'e0312a', ['..1...', '..11..', '.112..', '.1221.', '.2221.', '..22..']),
    'stability': ('a9c4ff', '4a72e0', ['111111', '1....1', '1.22.1', '1.22.1', '.1..1.', '..11..']),
}


def stat_module(stat):
    light, dark, icon = STAT_ICONS[stat]
    gold, body = TONES['chalkos'], dict(zip('klmnopq', TONES['steel']))
    img = art([r.replace(' ', '0') for r in MODULE], {**body, **{c: rgb('0b1218') for c in '012345'}, '6': TONES['steel'][1], 'y': gold[2], 'Y': gold[4], 'R': rgb(light), 'G': rgb(dark)})
    for y, row in enumerate(icon):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((5 + x, 4 + y), rgb(light if c == '1' else dark))
    return img


def core_layers():
    """The core in four layers. The crystal, etching and contacts are gray because the game tints them."""
    import math
    g, st = TONES['gray'], TONES['steel']
    crystal_, frame, contacts = new(), new(), new()
    etch = {k: new() for k in ('plain', 'barred', 'speckled', 'ringed')}
    level = {}
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            if d < 5.2:
                nz = math.sqrt(max(0, 1 - (d / 5.6) ** 2))
                light = -0.52 * dx / 5.6 - 0.60 * dy / 5.6 + 0.62 * nz
                c = 5 if light > 0.86 else 4 if light > 0.66 else 3 if light > 0.40 else 2 if light > 0.12 else 1
                if d > 4.3 and dx + dy > 5:
                    c = 3   # light passing through and pooling on the far rim, as in an ender pearl
                level[(x, y)] = c
                crystal_.putpixel((x, y), g[c])
            elif d < 7.2:
                facing = -(dx + dy) / d
                outer = any(math.hypot(dx + i, dy + j) >= 7.2 for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                c = (4 if facing > 0.7 else 3 if facing > 0 else 2) if not outer else (2 if facing > 0.7 else 1 if facing > -0.2 else 0)
                frame.putpixel((x, y), st[c])
    for x, y in ((5, 4), (4, 5), (5, 5)):
        crystal_.putpixel((x, y), g[6])
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):     # clamps
        frame.putpixel((x, y), st[6 if x + y < 15 else 5])
    for i in (6, 7, 8, 9):      # contacts: two pixels deep, bevelled
        end = i in (6, 9)
        for (x, y), c in (((i, 0), 5 if i < 9 else 3), ((i, 1), 3 if not end else 2), ((0, i), 5 if i < 9 else 3), ((1, i), 3 if not end else 2),
                          ((i, 15), 1), ((i, 14), 4 if i < 9 else 2), ((15, i), 1), ((14, i), 4 if i < 9 else 2)):
            contacts.putpixel((x, y), g[c])
            frame.putpixel((x, y), (0, 0, 0, 0))
    for (x, y), c in level.items():
        dx, dy = x - 7.5, y - 7.5
        d = math.hypot(dx, dy)
        marks = {
            'plain': d < 1.0,
            'barred': (x - y) % 4 == 0 and d < 4.6,
            'speckled': (x, y) in {(7, 5), (10, 6), (5, 8), (8, 8), (9, 8), (11, 9), (6, 10), (9, 11), (8, 9), (7, 12), (4, 10)},
            'ringed': 2.2 < d < 3.3,
        }
        for k, on in marks.items():
            if on:
                etch[k].putpixel((x, y), g[6 if c >= 3 else 4])
    return crystal_, frame, contacts, etch


def items(save):
    for tier in ('pelos', 'chalkos', 'sideros', 'chrysos', 'adamas'):
        save(f'item/{tier}_plate', sheet_metal(tier))
        save(f'item/{tier}_crystal', crystal(tier))
    gold = TONES['chrysos']
    save('item/wrench', art(WRENCH, {**tones('sideros'), **dict(zip('abcdef', TONES['chalkos'][1:])), 'G': gold[2], 'H': gold[5]}))
    glow = [rgb(h) for h in ('071a20', '0e4a5a', '1a8aa0', '2fd0e0', '8ff5f5', 'e8ffff')]
    save('item/tuning_module', art([r.replace(' ', '0') for r in MODULE], {
        **dict(zip('klmnopq', TONES['steel'])), **dict(zip('012345', glow)), '6': TONES['steel'][1], 'y': gold[2], 'Y': gold[4], 'R': rgb('ff5a3c'), 'G': rgb('7cf06a')}))
    for stat in STAT_ICONS:
        save(f'item/{stat}_module', stat_module(stat))
    glass = {'g': rgb('8fb3c4', 235), 'W': rgb('f2fcff', 250), **dict(zip('ABCD', TONES['cork'][1:])), 'G': gold[2], 'Y': gold[4], 'H': gold[5], **dict(zip('abcde', TONES['chalkos'][1:]))}
    for name, shape, tone in (('charged_flux', FLASK, 'red'), ('luminous_flux', JAR, 'amber'), ('aether', VESSEL, 'aether')):
        save('item/' + name, art(shape, {**tones(tone), **glass, **({'0': TONES['chalkos'][0]} if shape is JAR else {})}))
    crystal_, frame, contacts, etch = core_layers()
    save('item/core/crystal', crystal_)
    save('item/core/frame', frame)
    save('item/core/contacts', contacts)
    for k, img in etch.items():
        save('item/core/' + k, img)


# ------------------------------------------------------------------ blocks

def brushed(name, seed, dark=3, light=3, w=16, h=16):
    """Metal: a flat middle tone with short horizontal scratches, calmer than per-pixel noise."""
    rnd, img = random.Random(seed), new(w, h)
    for y in range(h):
        for x in range(w):
            img.putpixel((x, y), ramp(name, 2))
    for tone, n in ((1, dark), (3, light)):
        for _ in range(n * 3):
            y, x, run = rnd.randrange(h), rnd.randrange(w), rnd.randint(2, 5)
            for i in range(run):
                img.putpixel(((x + i) % w, y), ramp(name, tone))
    return img


def rivets(img, name, at=((2, 2), (12, 2), (2, 12), (12, 12))):
    for x, y in at:
        for a, b, c in ((0, 0, 4), (1, 0, 3), (0, 1, 3), (1, 1, 0)):
            img.putpixel((x + a, y + b), ramp(name, c))
    return img


def ring(img, name, inner, outer):
    """A lit ring, brighter towards the top left."""
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5)) * 0.6 + (abs(x - 7.5) + abs(y - 7.5)) * 0.4
            if inner <= d < outer:
                img.putpixel((x, y), ramp(name, 4 if x + y < 9 else 3 if x + y < 17 else 2))
    return img


def frame_rect(img, name, x0, y0, x1, y1, sunk=True):
    """A one-pixel bevel around a rectangle, pushed in or standing out."""
    a, b = (0, 4) if sunk else (4, 0)
    for x in range(x0, x1 + 1):
        img.putpixel((x, y0), ramp(name, a))
        img.putpixel((x, y1), ramp(name, b))
    for y in range(y0 + 1, y1):
        img.putpixel((x0, y), ramp(name, 1 if sunk else 3))
        img.putpixel((x1, y), ramp(name, 3 if sunk else 1))
    return img


def blocks(save):
    for n, tier in enumerate(('pelos', 'chalkos', 'sideros', 'chrysos', 'adamas')):
        # Casing: riveted plate with an embossed Greek key in a sunken band.
        img = bevel(brushed(tier, 10 + n), tier)
        key = meander(new(), 5, ramp(tier, 0))
        for x in range(16):     # runs edge to edge, so the key carries on from block to block
            img.putpixel((x, 4), ramp(tier, 1))
            img.putpixel((x, 11), ramp(tier, 4))
            for y in range(5, 11):
                if key.getpixel((x, y))[3]:
                    img.putpixel((x, y), ramp(tier, 0))
                else:           # a lit lip below each groove
                    img.putpixel((x, y), ramp(tier, 4 if y > 5 and key.getpixel((x, y - 1))[3] else 3))
        for x, y in ((2, 2), (13, 2), (2, 13), (13, 13), (7, 2), (8, 13)):
            img.putpixel((x, y), ramp(tier, 4))
            img.putpixel((x + (1 if x < 13 else -1), y), ramp(tier, 0))
        save(f'block/{tier}_casing', img)

        # Top: a vent under a cross brace.
        top = rivets(bevel(brushed(tier, 50 + n), tier), tier)
        frame_rect(top, tier, 4, 4, 11, 11)
        for y in range(5, 11):
            for x in range(5, 11):
                top.putpixel((x, y), ramp('steel', 0 if y % 2 else 3 if x < 8 else 2))
        for i in range(5, 11):
            top.putpixel((i, 7), ramp(tier, 3))
            top.putpixel((i, 8), ramp(tier, 1))
        save(f'block/{tier}_machine_top', top)

        # Machine sides: tier metal at the edges, dark steel between, status lamps in the lower band.
        for lit in (False, True):
            glow = 'glow' if lit else 'dim'
            side = brushed('steel', 60, 3, 2)
            metal = brushed(tier, 70 + n)
            for y in range(16):
                for x in range(16):
                    if y <= 2 or y >= 12 or x <= 1 or x >= 14:
                        side.putpixel((x, y), metal.getpixel((x, y)))
            for x in range(16):
                for y, c in ((0, 4), (1, 3), (2, 0), (12, 4), (15, 0)):
                    side.putpixel((x, y), ramp(tier, c))
            for y in range(3, 12):
                for x, c in ((0, 4), (1, 1), (14, 3), (15, 0)):
                    side.putpixel((x, y), ramp(tier, c))
            for y in (13, 14):
                side.putpixel((0, y), ramp(tier, 3)), side.putpixel((15, y), ramp(tier, 1))
            for x in (2, 13):                       # screws at both ends of the lower band
                side.putpixel((x, 13), ramp(tier, 4)), side.putpixel((x, 14), ramp(tier, 0))
            for x in range(5, 11):                  # one recessed strip of lamps
                side.putpixel((x, 13), ramp(tier, 0))
                side.putpixel((x, 14), ramp(tier, 3))
            for x, c in ((5, 2), (6, 4), (7, 3), (8, 3), (9, 4), (10, 2)):
                side.putpixel((x, 13), ramp(glow, c))
            for x in (4, 11):
                side.putpixel((x, 13), ramp(tier, 0))
            for x in (7, 8):                        # a notch in the upper band
                side.putpixel((x, 1), ramp(tier, 1))
            save(f'block/{tier}_machine_side' + ('_lit' if lit else ''), side)

    for lit in (False, True):
        glow, end = ('glow', '_lit') if lit else ('dim', '')
        pad = bevel(brushed('steel', 80), 'steel')
        ring(ring(ring(pad, 'steel', 4.6, 5.2), glow, 3.6, 4.6), glow, 0, 1.3)
        for x, y in ((7, 1), (8, 1), (7, 14), (8, 14), (1, 7), (1, 8), (14, 7), (14, 8)):   # feed lines
            pad.putpixel((x, y), ramp(glow, 2))
        for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
            pad.putpixel((x, y), ramp('steel', 4))
        save('block/work_pad' + end, pad)
        twin = bevel(brushed('steel', 81), 'steel')
        for cx in (4, 12):
            for y in range(5, 11):
                for x in range(cx - 3, cx + 3):
                    corner = x in (cx - 3, cx + 2) and y in (5, 10)
                    if corner:
                        continue
                    if x in (cx - 3, cx + 2) or y in (5, 10):
                        twin.putpixel((x, y), ramp(glow, 4 if x + y < cx + 4 else 3 if x + y < cx + 8 else 2))
                    elif x in (cx - 1, cx) and y in (7, 8):
                        twin.putpixel((x, y), ramp(glow, 3))
        for y in (7, 8):
            for x in (7, 8):
                twin.putpixel((x, y), ramp(glow, 2))
        save('block/twin_pad' + end, twin)
        helix = new()       # two strands winding around each other
        for y in range(16):
            for x in range(16):
                helix.putpixel((x, y), ramp('steel', 1 if x % 8 < 7 else 0))
        for y in range(16):
            a = (0, 1, 3, 5, 6, 5, 3, 1)[y % 8]
            for cell in (0, 8):
                if y % 4 == 0:
                    for x in range(7):
                        helix.putpixel((cell + x, y), ramp(glow, 1))
                helix.putpixel((cell + 6 - a, y), ramp(glow, 2))
                helix.putpixel((cell + a, y), ramp(glow, 4))
        save('block/helix' + end, helix)
        lamp = new()
        for y in range(16):
            for x in range(16):
                lamp.putpixel((x, y), ramp(glow, 1 if x % 4 == 3 or y % 4 == 3 else 4 if x % 4 == 0 and y % 4 == 0 else 3 if x % 4 < 2 or y % 4 < 2 else 2))
        save('block/lamp' + end, lamp)

        front = brushed('steel', 83)
        for x in range(2, 14):
            for y in range(3, 13):
                if x in (2, 13) and y in (3,):
                    continue
                edge = x in (2, 13) or y in (3, 12)
                front.putpixel((x, y), ramp('steel', 4 if y == 3 or x == 2 else 1) if edge else rgb('0b0c10'))
        for x in range(3, 13):
            h = 3 + (x * 5 % 7) // 2 + (1 if 5 < x < 10 else 0)
            for k in range(h):
                y = 11 - k
                heat = 4 if k < 1 else 3 if k < h - 2 else 2 if k < h - 1 else 1
                front.putpixel((x, y), ramp('fire', heat) if lit else ramp('steel', 2 if k == 1 and x % 3 == 0 else 1) if k < 2 else rgb('0b0c10'))
        for x in (5, 8, 11):  # grate
            for y in range(4, 12):
                front.putpixel((x, y), ramp('steel', 3 if y < 8 else 2))
        for x in range(3, 13):
            front.putpixel((x, 8), ramp('steel', 3 if x % 3 else 4))
        save('block/firebox' + end, front)

    winding = new()         # copper turns: each one round, broken up by two insulating bands
    for y in range(16):
        for x in range(16):
            c = (4, 3, 1, 0)[y % 4]
            if (x + y // 4 * 3) % 7 == 0 and c:
                c -= 1
            winding.putpixel((x, y), ramp('copper', c))
    for x0 in (3, 11):
        for y in range(16):
            winding.putpixel((x0, y), ramp('steel', 4))
            winding.putpixel((x0 + 1, y), ramp('steel', 1))
    save('block/winding', winding)
    bottom = rivets(bevel(brushed('steel', 84), 'steel'), 'steel')
    for i in range(4, 12):
        bottom.putpixel((i, 7), ramp('steel', 0)), bottom.putpixel((i, 8), ramp('steel', 4))
    save('block/machine_bottom', bottom)
    mouth = rivets(bevel(brushed('steel', 85), 'steel'), 'steel', ((1, 1), (13, 1), (1, 13), (13, 13)))
    frame_rect(mouth, 'steel', 3, 2, 12, 13)
    for y in range(3, 13):
        for x in range(4, 12):   # louvres
            mouth.putpixel((x, y), (ramp('steel', 4), ramp('steel', 2), rgb('0b0c10'))[y % 3])
    save('block/intake', mouth)
    # Compactor: two jaws closing on a block
    jaws = rivets(bevel(brushed('steel', 86), 'steel'), 'steel', ((1, 1), (13, 1), (1, 13), (13, 13)))
    for y in range(3, 13):
        for x in range(2, 14):
            jaws.putpixel((x, y), rgb('0b0c10'))
    for y in range(4, 12):
        for x in (2, 3, 4):
            jaws.putpixel((x, y), ramp('copper', (3, 2, 4)[x - 2] if y < 11 else 0))
            jaws.putpixel((15 - x, y), ramp('copper', (1, 2, 3)[x - 2] if y < 11 else 0))
    for y in range(5, 11):
        for x in range(6, 10):
            edge = x == 6 or y == 5
            jaws.putpixel((x, y), ramp('chrysos', 4 if edge else 1 if x == 9 or y == 10 else 3))
    save('block/jaws', jaws)


# ------------------------------------------------------------------ gui

CORE_HINT = ['.' * 16] + ['.' * 16] + [
    '.....111111.....', '...11......11...', '...1........1...', '..1..........1..', '..1....22....1..', '..1...2222...1..', '..1...2222...1..', '..1....22....1..',
    '..1..........1..', '...1........1...', '...11......11...', '.....111111.....'] + ['.' * 16] * 2


def gui(save):
    img = new(256, 256)

    def fill(x, y, w, h, c):
        for j in range(h):
            for i in range(w):
                img.putpixel((x + i, y + j), c)

    k, w, g, d = rgb('000000'), rgb('ffffff'), rgb('c6c6c6'), rgb('555555')
    panel = ['..kkkkkkkk..', '.kwwwwwwwwk.', 'kwwwwwwwwgdk', 'kwwwggggggdk', 'kwwggggggddk', 'kwwggggggddk', 'kwwggggggddk', 'kwwggggggddk',
             'kwwgggggdddk', 'kwgddddddddk', '.kddddddddk.', '..kkkkkkkk..']
    for y, row in enumerate(panel):  # 12x12, used in 4px pieces
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, y), {'k': k, 'w': w, 'g': g, 'd': d}[c])
    # Slot
    fill(16, 0, 18, 18, rgb('8b8b8b'))
    fill(16, 0, 17, 1, rgb('373737'))
    fill(16, 0, 1, 17, rgb('373737'))
    fill(17, 17, 17, 1, w)
    fill(33, 1, 1, 17, w)
    # Slot hints: core, catalyst, sample, blank core
    hint = rgb('6f6f6f')

    def outline(rows, ox, extra=''):
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                edge = c != '.' and any(not (0 <= x + a < 16 and 0 <= y + b < 16) or rows[y + b][x + a] == '.' for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                if edge or c in extra and c != '.':
                    img.putpixel((ox + x, y), hint)

    outline(CORE_HINT, 36, '12')
    outline(FLASK, 52, 'g')
    for i in range(6):  # a diamond around a point of light: "anything"
        for x, y in ((7 - i, 2 + i), (8 + i, 2 + i), (7 - i, 13 - i), (8 + i, 13 - i)):
            img.putpixel((68 + x, y), hint)
    for x, y in ((7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)):
        img.putpixel((68 + x, y), hint)
    outline([r.replace('2', '.') for r in CORE_HINT], 84, '1')
    # Progress arrow, empty then full
    for ox, c in ((0, rgb('8b8b8b')), (24, w)):
        for y in range(17):
            for x in range(24):
                reach = 8 - abs(y - 8)
                if x < 15 and 6 <= y <= 10 or 14 <= x < 15 + reach:
                    img.putpixel((ox + x, 24 + y), c)
    fill(0, 44, 7, 1, rgb('373737', 160))
    # Flame, empty then lit
    flame = ['......1.......', '.....11..1....', '..1..121.11...', '..11.1221.1...', '.121122321.1..', '.1222233211...', '.12323343221..', '.123344443221.',
             '1233444443321.', '12344555443321', '12344555544321', '.1234555544321', '..12344443321.', '....1111111...']
    for y, row in enumerate(flame):
        for x, c in enumerate(row):
            if c != '.':
                img.putpixel((x, 48 + y), rgb('8b8b8b') if c != '1' else rgb('7a7a7a'))
                img.putpixel((14 + x, 48 + y), ramp('fire', int(c) - 1))
    # Energy: 8x52 of stacked red bars
    for y in range(52):
        for x in range(8):
            c = ('ff6a4d', 'e0321f', 'b01610')[1 if y % 3 == 1 else 0 if y % 3 == 0 else 2]
            img.putpixel((64 + x, 24 + y), rgb(c))
    # Title bar switches, 12x12: raised at v=80, pressed and lit at v=92. Then the info mark.
    icons = [
        ['..#..#..', '..#..#..', '........', '##.##.##', '##.##.##', '........', '..#..#..', '..#..#..'],
        ['####....', '#.......', '#..#.#..', '#..#####', '#..#####', '#..#.#..', '#.......', '####....'],
        ['#......#', '.#....#.', '...##...', '..####..', '..####..', '...##...', '.#....#.', '#......#'],
        ['.######.', '..#..#..', '.######.', '.#.##.#.', '.#.##.#.', '.#.##.#.', '.#.##.#.', '..####..'],
        ['...##...', '...##...', '........', '..###...', '...##...', '...##...', '...##...', '..####..']]
    for i, icon in enumerate(icons):
        for on in ((False, True) if i < 4 else (False,)):
            ox, oy = i * 12, 92 if on else 80
            fill(ox, oy, 12, 12, rgb('373737'))
            fill(ox + 1, oy + 1, 10, 10, rgb('3d6b46') if on else rgb('8b8b8b'))
            hi, lo = (rgb('23422a'), rgb('6fb07c')) if on else (w, d)
            fill(ox + 1, oy + 1, 10, 1, hi), fill(ox + 1, oy + 1, 1, 10, hi)
            fill(ox + 1, oy + 10, 10, 1, lo), fill(ox + 10, oy + 1, 1, 10, lo)
            for y, row in enumerate(icon):
                for x, c in enumerate(row):
                    if c == '#':
                        img.putpixel((ox + 2 + x, oy + 2 + y), rgb('b9ffc6') if on else rgb('2b2b2b'))
    save('gui/widgets', img)


def logo(root):
    """The picture shown in the mods list: a core on a steel tile with a Greek key border."""
    img = noise('steel', 4, (0, 2, 6, 1, 0), 32, 32)
    for y in range(32):
        for x in range(32):
            if x in (0, 31) or y in (0, 31):
                img.putpixel((x, y), ramp('chrysos', 1))
    for y0 in (1, 25):
        band = meander(new(), 0, ramp('chrysos', 3))
        for y in range(6):
            for x in range(1, 31):
                if band.getpixel(((x - 1) % 16, y))[3]:
                    img.putpixel((x, y0 + y), ramp('chrysos', 3))
    crystal_, frame, contacts, _ = core_layers()
    for y in range(16):
        for x in range(16):
            for layer, tone in ((crystal_, 'adamas'), (contacts, 'chrysos')):
                p = layer.getpixel((x, y))
                if p[3]:
                    layer.putpixel((x, y), TONES[tone][TONES['gray'].index(p)])
    for layer in (crystal_, frame, contacts):
        img.paste(layer, (8, 8), layer)
    img.resize((256, 256), 0).save(os.path.join(root, 'ergon_logo.png'))


def write_all(root):
    def save(name, img):
        path = os.path.join(root, 'assets/ergon/textures', name + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)

    items(save)
    blocks(save)
    gui(save)
    logo(root)
