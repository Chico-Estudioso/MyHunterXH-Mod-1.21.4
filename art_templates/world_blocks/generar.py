"""Las texturas de los bloques del mundo: tablones, forja, bóveda, suelos, luces, cristales y lo de Pórpora.

16 x 16 como las de Minecraft, para que no desentonen al lado. Se ejecuta desde la raíz del repositorio:
    python3 art_templates/world_blocks/generar.py            # escribe las texturas
    python3 art_templates/world_blocks/generar.py lamina.png # y además una lámina con todas, puestas de cuatro en cuatro
"""
import math
import random
import sys
from PIL import Image

OUT = "src/main/resources/assets/myhunterxh/textures/block/"
N = 16
DONE = {}


def ramp(*hexes):
    return [tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in hexes]


# De oscuro a claro.
OAK = ramp("3a2613", "4f351b", "654625", "7b5730", "8f683b", "a37b49")
DARK = ramp("1f140c", "2b1c11", "382517", "46301e", "543b26")
CORK = ramp("8a5f35", "9c6e3f", "ad7e4b", "bd8e59", "cb9e6a")
STEEL = ramp("2c2f38", "3d414c", "525763", "6b717e", "878e9b", "a9b0bb")
GOLD = ramp("6b4510", "96661a", "c08a26", "e0ad3a", "f6d063", "fff0a8")
STONE = ramp("565656", "686868", "747474", "7f7f7f", "8c8c8c")
SLATE = ramp("23242b", "2d2f37", "383a44", "444651", "52555f")
SAND = ramp("8d8068", "a09278", "b1a387", "c1b498", "d0c5ab", "ded5bf")
BLACK = ramp("100d12", "18141b", "201b24", "2a242f", "372f3d")
TEAL = ramp("0c4a57", "137284", "1f9dac", "46c6cd", "8be9e6", "defffb")
FIRE = ramp("7a1608", "b02c0c", "dc5212", "f48322", "ffb545", "ffe69a")
GREEN = ramp("0f5a4a", "17876a", "2bb98a", "6fe3b4", "c9ffe2")
VIOLET = ramp("3f1f6b", "6230a4", "8a4bd8", "b17cf4", "dcbcff")
BURLAP = ramp("7a5f38", "8f7145", "a48453", "b79764", "c9ab78")
# Pórpora: la piedra tira a gris, la roca a vino, la tierra a ciruela; la madera es lo único cálido.
P_STONE = ramp("4a3a5c", "594770", "675480", "75618f", "85719e")
P_ROCK = ramp("2f1a3a", "3d2249", "4b2a57", "5a3466", "6a4076")
P_SOIL = ramp("3a2438", "482d44", "573750", "66425d", "754d6a")
P_GRASS = ramp("4a1c66", "5c2680", "703396", "8745ab", "a45fc6", "c98be0")
P_BARK = ramp("4a2a35", "6b4030", "8a5832", "a87038", "c48b46")
P_WOOD = ramp("b98848", "cb9b58", "dcaf6c", "e9c384", "f3d7a2")
P_LEAF = ramp("8d2f7d", "b0449a", "cf5fb4", "e681c9", "f5a8dc", "ffd2ee")


class Tile:
    """Una textura. Las coordenadas dan la vuelta: así lo que se sale por un lado entra por el otro y no se nota la junta."""

    def __init__(self, name):
        self.name = name
        self.rng = random.Random(name)
        self.px = [[(0, 0, 0, 0)] * N for _ in range(N)]
        DONE[name] = self

    def set(self, x, y, c):
        self.px[y % N][x % N] = tuple(c) + ((255,) if len(c) == 3 else ())

    def get(self, x, y):
        return self.px[y % N][x % N]

    def shade(self, x, y, k):
        c = self.get(x, y)
        if c[3]:
            self.set(x, y, tuple(max(0, min(255, round(v * k))) for v in c[:3]))

    def rect(self, x0, y0, x1, y1, c):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.set(x, y, c)

    def grain(self, pal, x0=0, y0=0, x1=15, y1=15, sx=1.0, sy=1.0, low=0, high=None, points=26):
        """Manchas suaves que casan por los cuatro lados: cada punto cae cerca de un centro y toma su tono."""
        high = len(pal) - 1 if high is None else high
        spots = [(self.rng.uniform(0, N), self.rng.uniform(0, N), self.rng.uniform(low - .3, high + .3)) for _ in range(points)]
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                best, tone = 1e9, 0
                for cx, cy, t in spots:
                    dx, dy = abs(x + .5 - cx), abs(y + .5 - cy)
                    dx, dy = min(dx, N - dx) / sx, min(dy, N - dy) / sy
                    d = dx * dx + dy * dy
                    if d < best:
                        best, tone = d, t
                tone += self.rng.uniform(-.55, .55)
                self.set(x, y, pal[max(low, min(high, round(tone)))])

    def art(self, rows, key, x0=0, y0=0):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch in key:
                    self.set(x0 + x, y0 + y, key[ch])

    def planks(self, pal, heights=(4, 4, 4, 4), low=1, high=4):
        """Tablas tumbadas, con su veta, su canto claro y su junta."""
        y = 0
        for n, h in enumerate(heights):
            base = self.rng.choice([low + 1, low + 2, low + 1])
            joint = (5 + n * 7) % N
            for x in range(N):
                for r in range(h):
                    t = base + (1 if r == 0 else 0) + self.rng.choice([0, 0, 0, -1, 1]) * (r != 0)
                    self.set(x, y + r, pal[max(low, min(high, t))])
                self.set(x, y + h - 1, pal[max(0, low - 1)])
            for r in range(h - 1):
                self.set(joint, y + r, pal[max(0, low - 1)])
            for _ in range(3):
                vx, vy, ln = self.rng.randrange(N), y + 1 + self.rng.randrange(max(1, h - 2)), self.rng.randint(2, 5)
                for i in range(ln):
                    self.set(vx + i, vy, pal[max(low, base - 1)])
            y += h

    def frame(self, pal, light, mid, dark, inner=None):
        """Marco de un píxel de grueso con la luz arriba a la izquierda, y otro por dentro si se pide."""
        for i in range(N):
            self.set(i, 0, pal[light]); self.set(0, i, pal[light])
            self.set(i, 15, pal[dark]); self.set(15, i, pal[dark])
        self.set(15, 0, pal[mid]); self.set(0, 15, pal[mid])
        if inner:
            for i in range(1, 15):
                self.set(i, 1, pal[inner[0]]); self.set(1, i, pal[inner[0]])
                self.set(i, 14, pal[inner[1]]); self.set(14, i, pal[inner[1]])

    def disc(self, cx, cy, r, fill):
        for y in range(N):
            for x in range(N):
                d = math.hypot(x + .5 - cx, y + .5 - cy)
                if d <= r:
                    c = fill(x, y, d)
                    if c:
                        self.set(x, y, c)

    def image(self):
        im = Image.new("RGBA", (N, N))
        for y in range(N):
            for x in range(N):
                im.putpixel((x, y), self.px[y][x])
        return im


# ── Tablones ────────────────────────────────────────────────────────────────

def paper(t, x, y, w, h, tone, pin, lines=(), torn=False):
    """Una hoja clavada, con su sombra, su chincheta y sus renglones."""
    light, mid, ink = tone
    t.rect(x + 1, y + 1, x + w, y + h, tuple(int(v * .62) for v in t.get(x, y)[:3]))
    t.rect(x, y, x + w - 1, y + h - 1, light)
    for i in range(w):
        t.set(x + i, y + h - 1, mid)
    if torn:
        t.set(x + w - 1, y + h - 1, tuple(int(v * .62) for v in mid))
    for ly, a, b in lines:
        for i in range(a, b + 1):
            t.set(x + i, y + ly, ink)
    t.set(x + w // 2, y, pin)


CREAM = (ramp("efe3c2")[0], ramp("d6c69c")[0], ramp("8a7650")[0])
WHITE = (ramp("f7f2e4")[0], ramp("d9d2bf")[0], ramp("7d7a74")[0])
YELLOW = (ramp("f2d47a")[0], ramp("d4b257")[0], ramp("8a6a28")[0])
RED_PIN, BLUE_PIN, GREEN_PIN = ramp("d83a34", "3a74d8", "3fae5a")


def mission_board():
    t = Tile("mission_board")
    t.grain(CORK, points=40)
    t.frame(OAK, 5, 4, 1, inner=(3, 2))
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        t.set(x, y, OAK[0])
    paper(t, 3, 3, 5, 5, WHITE, RED_PIN, ((2, 1, 3), (3, 1, 2)))
    paper(t, 9, 2, 4, 6, YELLOW, BLUE_PIN, ((2, 1, 2), (3, 1, 2), (4, 1, 1)))
    paper(t, 3, 9, 4, 4, YELLOW, GREEN_PIN, ((2, 1, 2),))
    paper(t, 8, 9, 5, 5, CREAM, RED_PIN, ((2, 1, 3), (3, 1, 3)), torn=True)
    top = Tile("mission_board_top")
    top.planks(OAK, (4, 4, 4, 4), 1, 4)
    top.frame(OAK, 5, 4, 1)


def reinforced_mission_board():
    t = Tile("reinforced_mission_board")
    t.grain(DARK, points=40, low=1)
    t.frame(STEEL, 5, 4, 1, inner=(3, 1))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.set(x, y, GOLD[4])
    for i in (7, 8):
        for y in (0, 15):
            t.set(i, y, STEEL[2])
        for x in (0, 15):
            t.set(x, i, STEEL[2])
    # El cartel de «se busca», con la cara en sombra, y dos avisos sellados.
    paper(t, 3, 3, 6, 9, CREAM, RED_PIN, ((7, 1, 4),))
    t.rect(4, 5, 7, 8, ramp("b59f72")[0])
    t.art(["-##-", "####", "-##-", "####"], {"#": DARK[1]}, 4, 5)
    paper(t, 10, 3, 3, 4, WHITE, RED_PIN, ((2, 0, 1),))
    paper(t, 10, 8, 3, 5, WHITE, BLUE_PIN, ((1, 0, 1),))
    t.set(11, 11, ramp("c23a30")[0])
    t.set(12, 11, ramp("8d231d")[0])
    top = Tile("reinforced_mission_board_top")
    top.grain(STEEL, low=2, high=3, points=20)
    top.frame(STEEL, 5, 4, 1, inner=(3, 2))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        top.set(x, y, STEEL[5])
        top.set(x, y + 1, STEEL[1])


# ── Forja y bóveda ──────────────────────────────────────────────────────────

def bricks(t, pal, low=1, high=3, h=4, w=8):
    for y in range(N):
        row = y // h
        for x in range(N):
            bx = (x + (row % 2) * w // 2) % w
            tone = low + 1 + ((row * 5 + ((x + (row % 2) * w // 2) % N) // w * 3) % 3 - 1) * .5 + t.rng.choice([0, 0, 0, 1, -1]) * .6
            if y % h == h - 1 or bx == w - 1:
                t.set(x, y, pal[0])
            else:
                if y % h == 0 or bx == 0:
                    tone += .8
                t.set(x, y, pal[max(low, min(high, round(tone)))])


def nen_forge():
    t = Tile("nen_forge")
    bricks(t, SLATE, 1, 4)
    # La boca, en arco, con las brasas dentro.
    mouth = ["---######---", "--#oooooo#--", "-#o......o#-", "-#........#-", "-#........#-", "-#........#-", "-##########-"]
    t.art(mouth, {"#": STEEL[1], "o": STEEL[3], ".": BLACK[0]}, 2, 7)
    heat = [(5, 4), (4, 3), (3, 2)]
    for y, (a, b) in zip((12, 11, 10), heat):
        for x in range(4, 12):
            if y == 10 and (x * 7) % 5 > 1:
                continue
            t.set(x, y, FIRE[a if (x * 3 + y) % 3 else b])
    # Dos runas de aura a los lados de la campana.
    for x in (3, 12):
        t.set(x, 2, TEAL[4]); t.set(x, 3, TEAL[3]); t.set(x, 4, TEAL[2]); t.set(x - 1, 3, TEAL[2]); t.set(x + 1, 3, TEAL[2])
    for x in range(6, 10):
        t.set(x, 2, STEEL[4]); t.set(x, 3, STEEL[2])
    top = Tile("nen_forge_top")
    top.grain(SLATE, low=1, high=3, points=22)
    top.frame(STEEL, 4, 3, 1, inner=(2, 1))
    top.disc(8, 8, 5.2, lambda x, y, d: STEEL[4] if d > 4.3 and x + y < 15 else STEEL[2] if d > 4.3 else FIRE[5] if d < 1.3 else FIRE[4] if d < 2.4 else FIRE[3] if d < 3.4 else FIRE[2])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        top.set(x, y, TEAL[4])


def jenny_vault():
    t = Tile("jenny_vault")
    t.grain(STEEL, low=2, high=3, points=18)
    t.frame(STEEL, 5, 4, 0, inner=(4, 1))
    for i in range(3, 13, 3):
        for x, y in ((i, 1), (i, 14), (1, i), (14, i)):
            t.set(x, y, STEEL[5])
    t.disc(8, 8, 5.4, lambda x, y, d: STEEL[1] if d > 4.6 else STEEL[4] if x + y < 14 else STEEL[2])
    # El volante, de oro.
    t.disc(8, 8, 3.6, lambda x, y, d: (GOLD[4] if x + y < 15 else GOLD[2]) if d > 2.5 else None)
    for i in range(4, 12):
        t.set(i, 7, GOLD[3]); t.set(i, 8, GOLD[1])
        t.set(7, i, GOLD[4]); t.set(8, i, GOLD[2])
    t.rect(7, 7, 8, 8, GOLD[5]); t.set(8, 8, GOLD[3])
    for y in (4, 11):
        t.set(14, y, GOLD[2]); t.set(15, y, GOLD[1])
    top = Tile("jenny_vault_top")
    top.grain(STEEL, low=2, high=3, points=18)
    top.frame(STEEL, 5, 4, 0, inner=(4, 1))
    top.art(["#----#", "-#--#-", "--##--", "--##--", "-#--#-", "#----#"], {"#": GOLD[3]}, 5, 5)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        top.set(x, y, STEEL[5]); top.set(x, y + 1, STEEL[1])


# ── Entrenamiento ───────────────────────────────────────────────────────────

def training_dummy():
    t = Tile("training_dummy")
    for y in range(N):
        for x in range(N):
            weave = 2 + ((x + y) % 2) * .8 - (1.4 if x in (0, 15) else .5 if x in (1, 14) else 0) + t.rng.choice([0, 0, .7, -.7])
            t.set(x, y, BURLAP[max(0, min(4, round(weave)))])
    for y in (1, 14):  # las cuerdas que lo atan
        for x in range(N):
            t.set(x, y, OAK[4] if x % 3 else OAK[1])
            t.set(x, y + 1, OAK[1])
    red, white = ramp("c4352c", "9a231e"), ramp("efe6cf", "d3c7a8")
    t.disc(8, 8, 4.9, lambda x, y, d: red[(x + y) % 2] if d > 3.7 or d < 1.4 else white[(x + y) % 2])
    # Los golpes: un corte cosido y la paja que asoma.
    for i in range(3):
        t.set(11 + i, 3 + i, DARK[1])
    t.set(12, 3, BURLAP[4]); t.set(12, 5, BURLAP[4]); t.set(3, 12, GOLD[4]); t.set(2, 12, GOLD[3]); t.set(3, 11, DARK[1])
    top = Tile("training_dummy_top")
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5), abs(y - 7.5))
            top.set(x, y, BURLAP[max(0, min(4, round(3.4 - d * .28 + top.rng.choice([0, 0, .8, -.8]))))])
    for i in range(N):
        top.set(i, 7, OAK[4] if i % 3 else OAK[1]); top.set(7, i, OAK[4] if i % 3 else OAK[1])
        if i != 7:
            top.shade(i, 8, .74); top.shade(8, i, .74)
    top.rect(6, 6, 8, 8, OAK[3]); top.set(6, 6, OAK[5]); top.set(8, 8, OAK[1])


def meditation_stone():
    t = Tile("meditation_stone")
    t.grain(SLATE, low=2, high=4, points=24)
    t.frame(SLATE, 4, 3, 0)
    # El círculo de un solo trazo, que no se cierra.
    for a in range(0, 312, 3):
        r, ang = 5.2, math.radians(a - 60)
        thick = 1.7 if 40 < a < 230 else .9
        for k in range(3):
            x, y = 8 + math.cos(ang) * (r - k * thick / 2), 8 + math.sin(ang) * (r - k * thick / 2)
            if (r - k * thick / 2) >= r - thick:
                t.set(int(x), int(y), VIOLET[3 if a < 150 else 2 if a < 250 else 1])
    t.set(7, 7, VIOLET[4]); t.set(8, 7, VIOLET[3]); t.set(7, 8, VIOLET[3]); t.set(8, 8, VIOLET[2])
    s = Tile("meditation_stone_side")
    s.grain(SLATE, low=1, high=3, points=24)
    for x in range(N):
        s.set(x, 0, SLATE[4]); s.set(x, 1, SLATE[3]); s.set(x, 15, SLATE[0]); s.set(x, 4, SLATE[0]); s.set(x, 7, SLATE[4])
        s.set(x, 5, VIOLET[2 if x % 4 else 3]); s.set(x, 6, VIOLET[1] if x % 4 else VIOLET[2])
    for y in range(8, 15):
        s.set(0, y, SLATE[3]); s.set(15, y, SLATE[0])
    s.art(["-#-", "#o#", "-#-"], {"#": SLATE[0], "o": VIOLET[3]}, 7, 10)


# ── Suelos ──────────────────────────────────────────────────────────────────

def exam_arena_tile():
    t = Tile("exam_arena_tile")
    t.grain(SAND, low=2, high=4, points=22)
    t.frame(SAND, 5, 3, 0)
    # Un rombo hundido: cuatro losas juntas hacen una estrella.
    for i in range(6):
        for sx, sy in ((1, 1), (1, -1), (-1, 1), (-1, -1)):
            x, y = (7 if sx < 0 else 8) + sx * i, (7 if sy < 0 else 8) + sy * (5 - i)
            t.set(x, y, SAND[1] if sy < 0 else SAND[5])
            if 0 < i < 5:
                t.set(x, y + 1, SAND[5] if sy < 0 else SAND[1])
    t.rect(7, 7, 8, 8, GOLD[3]); t.set(7, 7, GOLD[4]); t.set(8, 8, GOLD[2])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        t.set(x, y, SAND[1])


def mafia_floor():
    t = Tile("mafia_floor")
    t.grain(BLACK, low=1, high=3, points=20)
    # Mármol negro: dos vetas y un filo de oro que se junta con el de al lado.
    for x0, y0, ln, s in ((2, 13, 9, -1), (8, 5, 6, 1)):
        y = y0
        for i in range(ln):
            t.set(x0 + i, y, BLACK[4])
            if i % 2:
                y += s if t.rng.random() < .8 else 0
    for i in range(N):
        t.set(i, 0, GOLD[1]); t.set(0, i, GOLD[1]); t.set(i, 15, BLACK[0]); t.set(15, i, BLACK[0])
    for i in range(3):
        t.set(i, 0, GOLD[3]); t.set(0, i, GOLD[3]); t.set(15 - i, 0, GOLD[2]); t.set(0, 15 - i, GOLD[2])
    t.set(0, 0, GOLD[4]); t.set(1, 1, GOLD[2])


# ── Luces ───────────────────────────────────────────────────────────────────

def lamp_top(name, metal, glow):
    t = Tile(name)
    t.grain(metal, low=1, high=3, points=18)
    t.frame(metal, 4, 3, 0, inner=(3, 1))
    t.rect(5, 5, 10, 10, metal[0])
    t.rect(6, 6, 9, 9, glow[3]); t.rect(7, 7, 8, 8, glow[4])
    for i in (3, 12):
        for j in (3, 12):
            t.set(i, j, metal[4])


def aura_lantern():
    t = Tile("aura_lantern")
    for y in range(N):
        for x in range(N):
            d = math.hypot((x - 7.5) * .95, (y - 8.5) * .85)
            t.set(x, y, GREEN[max(1, min(4, round(4.3 - d * .42 + t.rng.choice([0, 0, .3, -.3]))))])
    for y in (4, 8, 12):  # las varillas del papel
        for x in range(1, 15):
            t.shade(x, y, .78)
    for x in range(N):
        t.set(x, 0, DARK[4]); t.set(x, 1, DARK[2]); t.set(x, 14, DARK[3]); t.set(x, 15, DARK[1])
    for y in range(N):
        t.set(0, y, DARK[3]); t.set(15, y, DARK[1])
    t.art(["-##-", "#--#", "#--#", "-##-"], {"#": GREEN[0]}, 6, 7)
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        t.set(x, y, GOLD[3])
    lamp_top("aura_lantern_top", DARK, GREEN)


def hunter_association_lamp():
    t = Tile("hunter_association_lamp")
    for y in range(N):
        for x in range(N):
            d = math.hypot(x - 7.5, y - 7.5)
            t.set(x, y, FIRE[4] if d > 7.4 else FIRE[5] if (d > 4.2 or t.rng.random() < .25) else (255, 246, 214))
    t.frame(GOLD, 4, 3, 0, inner=(2, 1))
    # La inicial de Cazador, en hierro, con los pies abiertos.
    t.art(["##--##", "-#--#-", "-#--#-", "-####-", "-####-", "-#--#-", "-#--#-", "##--##"], {"#": DARK[1]}, 5, 4)
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15), (7, 0), (8, 0), (7, 15), (8, 15), (0, 7), (0, 8), (15, 7), (15, 8)):
        t.set(x, y, GOLD[5] if x + y < 15 else GOLD[2])
    lamp_top("hunter_association_lamp_top", GOLD, FIRE)


# ── Cristales y mena ────────────────────────────────────────────────────────

def facets(t, pal, cells, low=1, edge=0):
    """Caras de cristal: cada una de un tono, más claras hacia su esquina de arriba, con el filo marcado."""
    owner = {}
    for y in range(N):
        for x in range(N):
            best, who = 1e9, 0
            for i, (cx, cy, _) in enumerate(cells):
                dx, dy = abs(x + .5 - cx), abs(y + .5 - cy)
                d = min(dx, N - dx) * .9 + min(dy, N - dy) * 1.15
                if d < best:
                    best, who = d, i
            owner[x, y] = who
    for (x, y), i in owner.items():
        cx, cy, tone = cells[i]
        dx, dy = (x + .5 - cx + 8) % 16 - 8, (y + .5 - cy + 8) % 16 - 8
        v = tone - (dx * .16 + dy * .24)
        if owner[(x + 1) % N, y] != i or owner[x, (y + 1) % N] != i:
            v = edge
        elif owner[(x - 1) % N, y] != i or owner[x, (y - 1) % N] != i:
            v = tone + 1.3
        t.set(x, y, pal[max(edge, min(len(pal) - 1, round(v)))])


def crystals():
    t = Tile("nen_crystal_block")
    facets(t, TEAL, [(3, 3, 3), (10, 2, 2), (14, 8, 3.4), (7, 8, 3.6), (2, 11, 2.2), (9, 14, 2.6)], edge=1)
    for x, y in ((6, 6), (2, 1), (13, 6)):
        t.set(x, y, TEAL[5])
    r = Tile("refined_nen_crystal_block")
    # Pulido: una gran cara tallada con cuatro biseles y las esmeraldas engastadas.
    for y in range(N):
        for x in range(N):
            a, b = min(x, 15 - x), min(y, 15 - y)
            if x + y < 15 and x > y: c = 4
            elif x + y < 15: c = 3
            elif x > y: c = 2
            else: c = 1
            if min(a, b) >= 4:
                c = 4 if x + y < 14 else 3
                if (x - y) % 7 == 2:
                    c = 5
            r.set(x, y, FIRE[c])
    for i in range(4, 12):
        r.set(i, 4, FIRE[5]); r.set(4, i, FIRE[5]); r.set(i, 11, FIRE[1]); r.set(11, i, FIRE[1])
    for i in range(N):
        r.set(i, 15, FIRE[0]); r.set(15, i, FIRE[0])
        r.set(i, 0, FIRE[5]); r.set(0, i, FIRE[4])
    for x, y in ((6, 6),):
        r.art(["-oo-", "ooo#", "oo##", "-##-"], {"o": GREEN[3], "#": GREEN[1]}, x, y)
        r.set(x + 1, y + 1, GREEN[4])
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        r.art(["o#", "##"], {"o": GREEN[4], "#": GREEN[2]}, x, y)


def nen_ore():
    t = Tile("nen_ore")
    t.grain(STONE, points=30)
    for x, y, rows in ((2, 2, ["-o--", "oab-", "aabc", "-bc-"]), (9, 1, ["-oa", "oab", "abc", "-c-"]), (6, 7, ["--oa-", "-oaab", "oaabc", "aabc-", "-bc--"]),
                       (1, 10, ["-o-", "oab", "abc", "-c-"]), (12, 11, ["oa-", "abc", "-bc"])):
        key = {"o": FIRE[5], "a": FIRE[3], "b": FIRE[2], "c": FIRE[1]}
        for yy, row in enumerate(rows):  # la sombra en la piedra
            for xx, ch in enumerate(row):
                if ch != "-":
                    t.set(x + xx + 1, y + yy + 1, STONE[0])
        for xx in range(-1, 1):
            t.set(x + 1 + xx, y - 1, STONE[1])
    for x, y, rows in ((2, 2, ["-o--", "oab-", "aabc", "-bc-"]), (9, 1, ["-oa", "oab", "abc", "-c-"]), (6, 7, ["--oa-", "-oaab", "oaabc", "aabc-", "-bc--"]),
                       (1, 10, ["-o-", "oab", "abc", "-c-"]), (12, 11, ["oa-", "abc", "-bc"])):
        t.art(rows, {"o": FIRE[5], "a": FIRE[3], "b": FIRE[2], "c": FIRE[1]}, x, y)


# ── Pórpora ─────────────────────────────────────────────────────────────────

def cobble(t, pal, cells, low=1):
    """Piedra partida en lajas anchas: la luz por arriba y la grieta por abajo."""
    pts = [(t.rng.uniform(0, N), t.rng.uniform(0, N), t.rng.uniform(low + .4, len(pal) - 2 + .2)) for _ in range(cells)]
    own = {}
    for y in range(N):
        for x in range(N):
            best, who = 1e9, 0
            for i, (cx, cy, _) in enumerate(pts):
                dx, dy = abs(x + .5 - cx), abs(y + .5 - cy)
                d = min(dx, N - dx) ** 2 * .45 + min(dy, N - dy) ** 2 * 1.5
                if d < best:
                    best, who = d, i
            own[x, y] = who
    for (x, y), i in own.items():
        v = pts[i][2] + t.rng.choice([0, 0, 0, .6, -.6])
        if own[x, (y + 1) % N] != i:
            v = low - .8
        elif own[x, (y - 1) % N] != i:
            v += 1
        t.set(x, y, pal[max(0, min(len(pal) - 1, round(v)))])


def porpora():
    s = Tile("porpora_stone")
    s.grain(P_STONE, sx=1.9, points=26, low=1, high=3)
    for x, y, ln in ((1, 3, 5), (9, 6, 6), (3, 10, 4), (11, 13, 5)):
        for i in range(ln):
            s.set(x + i, y, P_STONE[0 if i % 3 else 1]); s.set(x + i, y + 1, P_STONE[4 if i % 4 else 3])
    r = Tile("porpora_rock")
    cobble(r, P_ROCK, 9)

    def soil(t, y0=0):
        t.grain(P_SOIL, y0=y0, low=1, high=3, points=34)
        for x, y in ((3, 6), (11, 9), (6, 13), (14, 5), (1, 11), (9, 12)):
            t.set(x, y, P_SOIL[0]); t.set(x, y - 1, P_SOIL[4])

    soil(Tile("porpora_soil"))
    g = Tile("porpora_grass_top")
    g.grain(P_GRASS, low=1, high=3, points=46)
    for _ in range(15):  # briznas sueltas, con la punta clara
        x, y = g.rng.randrange(N), g.rng.randrange(N)
        g.set(x, y, P_GRASS[4]); g.set(x, y + 1, P_GRASS[0 if g.rng.random() < .4 else 2])
    for x, y in ((3, 4), (12, 10), (7, 13)):
        g.set(x, y, P_GRASS[5])
    side = Tile("porpora_grass_side")
    soil(side)
    drop = [3, 4, 3, 2, 3, 5, 4, 3, 2, 3, 4, 3, 5, 3, 2, 4]
    for x in range(N):
        for y in range(drop[x]):
            side.set(x, y, P_GRASS[max(1, min(5, round(4 - y * .7 + side.rng.choice([0, 0, .8, -.8]))))])
        side.set(x, drop[x], P_SOIL[0])
    b = Tile("porpora_log")
    for x in range(N):
        base = [2, 3, 1, 2, 4, 2, 1, 3, 2, 3, 1, 2, 3, 4, 2, 1][x]
        for y in range(N):
            b.set(x, y, P_BARK[max(0, min(4, base + b.rng.choice([0, 0, 0, 0, 1, -1])))])
    for x, y0, ln in ((2, 1, 7), (6, 9, 6), (10, 3, 8), (15, 10, 9)):  # las grietas de la corteza
        for i in range(ln):
            b.set(x, y0 + i, P_BARK[0])
    for x, y in ((4, 5), (13, 12)):  # y por donde asoma la savia
        b.set(x, y, P_LEAF[3]); b.set(x, y + 1, P_LEAF[1]); b.set(x, y - 1, P_LEAF[4])
    e = Tile("porpora_log_top")
    for y in range(N):
        for x in range(N):
            d = max(abs(x - 7.5), abs(y - 7.5)) * .55 + math.hypot(x - 7.5, y - 7.5) * .5
            e.set(x, y, P_BARK[1 + (x + y) % 2] if max(abs(x - 7.5), abs(y - 7.5)) > 7 else P_WOOD[max(0, min(4, (3 if int(d) % 2 else 1) + e.rng.choice([0, 0, 0, 1])))])
    e.rect(7, 7, 8, 8, P_LEAF[1]); e.set(7, 7, P_LEAF[3])
    v = Tile("porpora_leaves")
    v.grain(P_LEAF, low=0, high=2, points=90)
    spots = [(x * 4 + (y % 2) * 2 + v.rng.randint(-1, 1), y * 3 + v.rng.randint(0, 1)) for y in range(5) for x in range(4)]
    v.rng.shuffle(spots)
    for i, (x, y) in enumerate(spots):  # racimos: la hoja de arriba clara y su sombra, en cualquiera de las cuatro posturas
        rows = [["-o-", "oa-", "-b-"], ["oo", "ab"], ["-oo", "oab", "-b-"], ["o-", "ao", "ba"]][i % 4]
        v.art(rows, {"o": P_LEAF[4], "a": P_LEAF[3], "b": P_LEAF[1]}, x, y)
    for x, y in ((3, 3), (11, 6), (6, 12), (14, 14)):
        v.set(x, y, P_LEAF[5])


for make in (mission_board, reinforced_mission_board, nen_forge, jenny_vault, training_dummy, meditation_stone, exam_arena_tile, mafia_floor,
             aura_lantern, hunter_association_lamp, crystals, nen_ore, porpora):
    make()

for name, tile in DONE.items():
    tile.image().save(OUT + name + ".png")

if len(sys.argv) > 1:
    k, cols = 5, 6
    rows = (len(DONE) + cols - 1) // cols
    sheet = Image.new("RGB", (cols * (N * 2 * k + 10) + 10, rows * (N * 2 * k + 10) + 10), (24, 22, 30))
    for i, tile in enumerate(DONE.values()):
        four = Image.new("RGBA", (N * 2, N * 2))
        for a in range(2):
            for b in range(2):
                four.paste(tile.image(), (a * N, b * N))
        sheet.paste(four.resize((N * 2 * k, N * 2 * k), Image.NEAREST).convert("RGB"), (10 + i % cols * (N * 2 * k + 10), 10 + i // cols * (N * 2 * k + 10)))
    sheet.save(sys.argv[1])
