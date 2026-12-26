#!/usr/bin/env python3
"""Genera los iconos de la fusión: los de la barra (32x32) y los de sus estados (18x18).

Uso:  python3 art_templates/fusion_icons/generar.py
Usa los pinceles de art_templates/hatsu_icons/generar.py. Para usar un dibujo propio, sustituye el PNG y no vuelvas a generarlo.
"""
import importlib.util, os
from math import sin, cos, pi
from PIL import Image

here = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('pinceles', os.path.join(here, '..', 'hatsu_icons', 'generar.py'))
h = importlib.util.module_from_spec(spec); spec.loader.exec_module(h)
C, mix, lt, dk, rays = h.C, h.mix, h.lt, h.dk, h.rays
WHITE, DARK, STEEL, GREY, GOLD, RED = h.WHITE, h.DARK, h.STEEL, h.GREY, h.GOLD, h.RED

def rgb(x): return (x >> 16 & 255, x >> 8 & 255, x & 255)
FENIX, KUKULKAN, KRAKEN, BLOOP, DRAGON, GRIFO, CERBERO, HIDRA, PEGASO = map(rgb, (0xFF7A2A, 0x2BC6A4, 0x8A4FE0, 0x3F86D8, 0xE0402A, 0xE8C04A, 0xB0305A, 0x5FB83A, 0xBFE4FF))
YELLOW = (255, 225, 110)
I = {}
def icon(f): I[f.__name__] = f; return f

def feather(c, x, y, z, a, col):
    """Una pluma con la punta hacia el ángulo a."""
    ux, uy = cos(a), sin(a); vx, vy = -uy, ux
    p = lambda f, s: (x + ux * f * z + vx * s * z, y + uy * f * z + vy * s * z)
    c.P([p(9, 0), p(4, 3.2), p(-4, 3), p(-6, 0), p(-4, -3), p(4, -3.2)], dk(col, .35))
    c.P([p(7.6, 0), p(3.6, 2.2), p(-3.6, 2), p(-3.6, -2), p(3.6, -2.2)], col)
    c.L([p(-9, 0), p(6, 0)], 1.1 * z, WHITE)
def drop(c, x, y, r, col):
    c.P([(x, y - r * 2.1), (x + r, y), (x - r, y)], col); c.E(x, y, r, col); c.E(x - r * .3, y - r * .1, r * .3, WHITE)
def tentacle(c, pts, col, w=5):
    c.L(pts, w + 1.8, dk(col, .4)); c.L(pts, w, col)
    for x, y in pts[1::2]: c.E(x, y, w * .22, lt(col, .6))
def jaws(c, x, y, z, col, gap=3):
    for s in (-1, 1):
        c.P([(x - 12 * z, y + s * gap * z), (x - 10 * z, y + s * (gap + 7) * z), (x + 8 * z, y + s * (gap + 7) * z), (x + 13 * z, y + s * gap * z)], dk(col, .15))
        for i in range(4): c.P([(x + (-9 + i * 5.4) * z, y + s * (gap + .6) * z), (x + (-5 + i * 5.4) * z, y + s * (gap + .6) * z), (x + (-7 + i * 5.4) * z, y + s * (gap - 4.4) * z)], WHITE)

# ── De todas ──
@icon
def agarrar(c): c.L([(2, 30), (10, 21)], 7, dk(h.SKIN, .3)); c.L([(2, 30), (10, 21)], 5, h.SKIN); [c.L([(12, 18), (14 + i * 4.6, 9 + abs(i - 1) * 2), (17 + i * 5, 12 + i * 2)], 3.4, h.SKIN) for i in range(3)]; c.R(8, 15, 20, 25, h.SKIN, 4); c.R(20, 15, 30, 25, GREY, 2); c.R(21.4, 16.4, 26, 19, WHITE, 1)
@icon
def rafaga(c):
    for x, y, z, t in ((7, 8, .62, .45), (25, 9, .62, .45), (8, 25, .7, .25), (24, 24, .8, .1)): c.fist(x, y, z, mix(h.SKIN, DARK, t))
    c.fist(16, 16, 1.15); rays(c, 16, 16, 11, 15, 8, 1.3, GOLD, .4)
# ── Fénix ──
@icon
def corona(c):
    c.O(16, 16, 11, 2, FENIX)
    for x, y in ((16, 5.5), (27, 17), (16, 28), (5, 17)): c.flame(x, y, .62, FENIX, YELLOW)
    c.ball(16, 16, 4, YELLOW)
@icon
def lazo(c): c.L([(3, 29), (9, 22), (8, 15), (15, 10)], 4.4, dk(FENIX)); c.L([(3, 29), (9, 22), (8, 15), (15, 10)], 2.8, FENIX); c.O(21, 11, 8, 3, FENIX); c.O(21, 11, 8, 1.2, YELLOW); c.person(21, 11, .72, DARK)
@icon
def chispas(c):
    for x, y, z in ((25, 7, .8), (16, 15, .7), (8, 23, .6)): c.L([(x - 7, y + 6), (x, y)], 3, dk(FENIX, .1)); c.ball(x, y, 6 * z, FENIX); c.E(x, y, 2.4 * z, YELLOW)
@icon
def rescoldo(c): c.R(5, 17, 27, 29, (110, 80, 66), 1.5); c.L([(5, 23), (27, 23)], 1.2, (70, 48, 42)); c.L([(13, 17), (13, 23)], 1.2, (70, 48, 42)); c.L([(20, 23), (20, 29)], 1.2, (70, 48, 42)); c.L([(16, 17), (14, 21), (18, 25), (16, 29)], 1.6, YELLOW); c.flame(16, 11, 1.05, FENIX, YELLOW)
@icon
def brasas(c):
    for x, y, z in ((6, 23, .7), (12.6, 18, .9), (20, 16, 1.15), (27, 21, .8)): c.flame(x, y, z, FENIX, YELLOW)
    c.R(1, 26, 31, 30, (90, 40, 30), 1.4); [c.E(x, 28, 1.1, YELLOW) for x in (5, 12, 18, 26)]
# ── Kukulkán ──
@icon
def torbellino(c):
    for i, (y, w) in enumerate(((5, 13), (11, 10), (17, 7.4), (22.6, 5), (27.6, 2.8))): c.E(16 + sin(i * 1.7) * 1.8, y, w, dk(KUKULKAN, .3), 3.3); c.E(16 + sin(i * 1.7) * 1.8, y - .5, w - 1.2, mix(KUKULKAN, WHITE, i * .1), 2); c.E(16 + sin(i * 1.7) * 1.8, y - 1, w * .5, WHITE, .8)
@icon
def caida(c): c.P([(16, 27), (5, 14), (11.6, 14), (11.6, 3), (20.4, 3), (20.4, 14), (27, 14)], dk(KUKULKAN, .3)); c.P([(16, 24.6), (8.6, 15.6), (13.4, 15.6), (13.4, 4.6), (18.6, 4.6), (18.6, 15.6), (23.4, 15.6)], KUKULKAN); c.L([(3, 29.6), (12, 29.6)], 2, WHITE); c.L([(20, 29.6), (29, 29.6)], 2, WHITE)
@icon
def cortina(c):
    for i, x in enumerate((5, 12, 19, 26)): [drop(c, x, y + (i % 2) * 5, 2.5, mix(KUKULKAN, (120, 200, 255), .5)) for y in (7, 17, 26)]
@icon
def trueque(c):
    for s in (0, 1):
        f = (lambda p: [(32 - x, 32 - y) for x, y in p]) if s else (lambda p: p); k = KUKULKAN if s else WHITE
        c.O(16, 16, 12, 3.4, k, 190 + s * 180, 330 + s * 180); c.P(f([(27.6, 6), (30, 15.4), (21, 12.6)]), k)
    c.ball(11, 16, 3.4, KUKULKAN); c.ball(21, 16, 3.4, WHITE)
@icon
def retorno(c):
    for i in range(6): a = i * pi / 3 + .3; c.needle(16 + 15 * cos(a), 16 + 15 * sin(a), 16 + 7 * cos(a), 16 + 7 * sin(a), KUKULKAN)
    c.ball(16, 16, 4.6, RED)
# ── Kraken ──
@icon
def arpon(c): tentacle(c, [(2, 29), (8, 24), (10, 17), (17, 14), (22, 9)], KRAKEN); c.P([(30, 2), (27, 12), (19.6, 5)], WHITE); c.L([(23, 8), (28, 4)], 1.4, GREY)
@icon
def bajo_la_arena(c):
    for x, y in ((6, 17), (13, 11), (21, 5)): tentacle(c, [(x, 27), (x + 1.4, (y + 27) / 2 + 2), (x - .6, y + 3), (x + 3.4, y)], KRAKEN, 4)
    c.R(0, 25, 32, 31, (214, 184, 120), 2); [c.E(x, 27.6, 1, (170, 140, 86)) for x in (4, 11, 18, 27)]
@icon
def emboscada(c): c.E(16, 24, 14, dk((120, 110, 100), .3), 6); c.E(16, 23, 12, (60, 50, 60), 4.4); tentacle(c, [(16, 24), (13, 18), (17, 12), (12, 7)], KRAKEN, 4.4); c.eye(24, 10, 6, WHITE, KRAKEN)
@icon
def ocho_manos(c):
    for i in range(8): a = i * pi / 4 + .2; tentacle(c, [(16, 16), (16 + 7 * cos(a + .3), 16 + 7 * sin(a + .3)), (16 + 13 * cos(a), 16 + 13 * sin(a))], KRAKEN, 2.6)
    c.ball(16, 16, 5, KRAKEN); c.L([(10, 26), (26, 8)], 2.4, STEEL); c.L([(9, 21), (14.6, 26.6)], 2, GOLD)
@icon
def las_ocho(c):
    c.star(16, 16, 15, dk(KRAKEN, .5), 8, .5)
    for i in range(8): a = i * pi / 4; c.P([(16 + 15 * cos(a - .2), 16 + 15 * sin(a - .2)), (16 + 15 * cos(a + .2), 16 + 15 * sin(a + .2)), (16 + 4 * cos(a), 16 + 4 * sin(a))], lt(KRAKEN, .2))
    c.E(16, 16, 4.4, WHITE); c.E(16, 16, 2.6, RED)
# ── Bloop ──
@icon
def tragar(c): c.E(12, 16, 12, dk(BLOOP, .3)); c.E(12, 16, 9, DARK); [c.P([(12 + 9.4 * cos(a - .2), 16 + 9.4 * sin(a - .2)), (12 + 9.4 * cos(a + .2), 16 + 9.4 * sin(a + .2)), (12 + 5.4 * cos(a), 16 + 5.4 * sin(a))], WHITE) for a in (i * pi / 4 for i in range(8))]; [c.L([(30, y), (22, 16 + (y - 16) * .5)], 1.6, lt(BLOOP)) for y in (5, 11, 16, 21, 27)]
@icon
def desde_abajo(c): c.P([(16, 2), (25, 13), (20, 13), (20, 21), (12, 21), (12, 13), (7, 13)], lt(BLOOP, .3)); c.E(16, 24, 14, dk(BLOOP, .2), 5); c.E(16, 23.4, 10, BLOOP, 3); c.E(16, 23, 5, WHITE, 1.4)
@icon
def eco(c): [c.O(16, 16, r, 1.8, mix(BLOOP, WHITE, i * .2)) for i, r in enumerate((14.6, 10.4, 6.2))]; c.person(16, 16, .74, WHITE)
@icon
def silencio(c): c.O(16, 16, 14.4, 2, BLOOP); c.P([(6, 12), (11, 12), (17, 7), (17, 25), (11, 20), (6, 20)], WHITE); c.L([(21, 12), (27, 20)], 2.4, RED); c.L([(27, 12), (21, 20)], 2.4, RED)
@icon
def sonido_guardado(c): c.ball(8, 16, 7, BLOOP); [c.O(8, 16, r, 2.6, mix(WHITE, BLOOP, i * .25), -46, 46) for i, r in enumerate((11, 16, 21))]
# ── Dragón ──
@icon
def llamarada(c): c.P([(2, 13), (10, 12), (20, 5), (31, 4), (26, 11), (31, 16), (26, 21), (31, 28), (20, 27), (10, 20), (2, 19)], DRAGON); c.P([(4, 15), (12, 14), (22, 9), (20, 16), (23, 23), (12, 18), (4, 17)], (255, 150, 40)); c.P([(5, 15.6), (13, 15), (17, 16), (13, 17), (5, 16.4)], YELLOW)
@icon
def lluvia(c):
    for x, y, r in ((8, 22, 5), (21, 12, 5.6), (24, 27, 4)): c.P([(x - r * .8, y - r * .5), (x + r * 2, y - r * 2.6), (x + r * .7, y + r * .7)], DRAGON); c.P([(x - r * .3, y - r * .3), (x + r * 1.2, y - r * 1.8), (x + r * .3, y + r * .4)], YELLOW); c.ball(x, y, r, (110, 76, 66))
@icon
def fuego_enterrado(c): c.R(0, 18, 32, 31, (110, 80, 66), 2); c.L([(3, 28), (9, 23), (15, 27), (22, 22)], 3.4, DRAGON); c.L([(3, 28), (9, 23), (15, 27), (22, 22)], 1.4, YELLOW); c.flame(23, 12, 1.05, DRAGON, YELLOW)
@icon
def tesoro(c): c.P([(6, 11), (26, 11), (30, 28), (2, 28)], dk(GREY, .5)); c.P([(7.4, 12.4), (24.6, 12.4), (28, 26.6), (4, 26.6)], GREY); c.O(16, 8, 5, 2.6, STEEL); c.star(16, 19.6, 6.4, GOLD, 5, .45)
@icon
def aliento(c): c.star(18, 16, 14.6, DRAGON, 10, .6); c.star(18, 16, 10, (255, 150, 40), 10, .6, .3); c.E(18, 16, 4.6, YELLOW); c.P([(0, 7), (12, 12), (6, 16), (12, 20), (0, 25)], dk(DRAGON, .4)); c.E(4.6, 11.6, 1.4, YELLOW)
# ── Grifo ──
@icon
def embestida(c): c.P([(30, 16), (14, 6), (18, 13), (3, 9), (12, 16), (3, 23), (18, 19), (14, 26)], dk(GRIFO, .3)); c.P([(27, 16), (17, 9.6), (20, 15), (9, 12), (15, 16), (9, 20), (20, 17), (17, 22.4)], GRIFO); c.E(22.6, 15, 1.2, DARK)
@icon
def zarpazo(c): [c.P([(5 + i * 7, 27), (13 + i * 6, 4), (10.6 + i * 6.6, 26)], mix(WHITE, GRIFO, i * .35)) for i in range(3)]; c.L([(4, 30), (26, 30)], 1.8, GRIFO)
@icon
def abanico(c): [feather(c, 16 + 11 * cos(a), 27 + 15 * sin(a), 1.05, a, mix(GRIFO, WHITE, .15 * (i % 2))) for i, a in enumerate((-2.6, -2.08, -1.57, -1.06, -.54))]
@icon
def juicio(c): c.L([(16, 4), (16, 27)], 2.4, GRIFO); c.L([(4, 9), (28, 9)], 2.2, GRIFO); c.R(9, 26, 23, 29.6, GRIFO, 1); c.E(16, 5, 2.6, WHITE); [(c.L([(x, 9), (x - 4, 19)], .9, WHITE), c.L([(x, 9), (x + 4, 19)], .9, WHITE), c.P([(x - 5.4, 19), (x + 5.4, 19), (x + 2.4, 23), (x - 2.4, 23)], GOLD)) for x in (6.6, 25.4)]
@icon
def sentencia(c): c.star(16, 24, 10, dk(GRIFO, .4), 8, .5); c.L([(8, 8), (24, 24)], 3.4, (120, 80, 50)); c.P([(3, 11), (11, 3), (16, 8), (8, 16)], GOLD); c.P([(4.6, 11), (11, 4.6), (12.6, 6.2), (6.2, 12.6)], lt(GOLD)); c.star(24, 24, 5, WHITE, 6, .4)
# ── Cerbero ──
@icon
def rastro(c): c.E(12, 20, 7, CERBERO, 5.6); [c.E(x, y, 2.8, CERBERO) for x, y in ((4.6, 13), (9.6, 9.6), (15.4, 10), (20, 14))]; [c.O(24, 6, r, 1.5, lt(CERBERO, .5), 90, 250) for r in (4, 8)]; c.E(25, 5, 2, WHITE)
@icon
def aullido(c): c.P([(2, 30), (4, 15), (3, 8), (9, 11), (20, 2), (17, 9), (22, 7), (15, 17), (16, 30)], dk(CERBERO, .35)); c.P([(5, 28), (6.4, 15), (10, 13), (16, 8), (13, 16), (13.4, 28)], CERBERO); c.E(10.4, 13.6, 1.2, YELLOW); [c.O(18, 6, r, 1.7, WHITE, 10, 80) for r in (6, 10, 14)]
@icon
def dentellada(c): jaws(c, 16, 16, 1.05, CERBERO, 2); c.L([(1, 16), (31, 16)], 1.5, RED)
@icon
def tres_caminos(c): c.L([(16, 30), (16, 5)], 3.4, CERBERO); c.L([(16, 22), (6, 11)], 3, lt(CERBERO, .3)); c.L([(16, 22), (26, 11)], 3, lt(CERBERO, .3)); [c.P([(x, y - 5.4), (x + 4.6, y + 2), (x - 4.6, y + 2)], k) for x, y, k in ((16, 6, CERBERO), (5, 10.6, lt(CERBERO, .3)), (27, 10.6, lt(CERBERO, .3)))]
@icon
def tres_bocas(c): jaws(c, 9, 9, .56, CERBERO, 2); jaws(c, 23, 11, .56, lt(CERBERO, .2), 2); jaws(c, 15, 23, .72, dk(CERBERO, .1), 2)
# ── Hidra ──
@icon
def colmillos(c): [(c.P([(x - 3.4, 3 + i), (x + 3.4, 3 + i), (x + 1, 25 + i * 1.4)], dk(WHITE, .25)), c.P([(x - 2.2, 4 + i), (x + 1.6, 4 + i), (x + .6, 22 + i)], WHITE), drop(c, x + 1, 28 + i * .6, 1.7, HIDRA)) for i, x in enumerate((6, 15.4, 25))]
@icon
def reguero(c): c.P([(4, 0), (13, 0), (13, 12), (10, 16), (10, 23), (7, 23), (4, 14)], HIDRA); c.E(17, 26, 14, dk(HIDRA, .25), 5.4); c.E(17, 25.4, 12, HIDRA, 4); [c.ball(x, y, r, lt(HIDRA, .2)) for x, y, r in ((21, 17, 2.6), (26, 11, 1.8), (17, 10, 1.6))]
@icon
def cabeza_suelta(c): c.O(17, 17, 13, 2, lt(HIDRA, .3), 150, 400); c.P([(28, 13), (22, 7), (12, 7), (6, 14), (12, 23), (18, 21), (28, 22), (22, 17)], dk(HIDRA, .3)); c.P([(26, 13.4), (21, 9), (13, 9), (8.6, 14), (13, 20.6), (18, 18.6), (24, 20), (20, 16)], HIDRA); c.E(15, 12.6, 1.9, YELLOW); c.E(15.4, 12.6, .8, DARK); [c.P([(x, 15.6), (x + 2, 15.6), (x + 1, 18.4)], WHITE) for x in (20.6, 23.6)]
@icon
def otra_cabeza(c):
    for pts, k in (([(16, 30), (9, 20), (7, 9)], lt(HIDRA, .25)), ([(16, 30), (23, 20), (25, 9)], HIDRA)): c.L(pts, 5.4, dk(k, .4)); c.L(pts, 3.8, k); c.E(pts[-1][0], pts[-1][1] - 1, 5, dk(k, .4), 4.2); c.E(pts[-1][0], pts[-1][1] - 1.4, 4, k, 3.2); c.E(pts[-1][0], pts[-1][1] - 1.6, 1.1, YELLOW)
    c.R(14.4, 5, 17.6, 15, WHITE); c.R(11, 8.4, 21, 11.6, WHITE)
@icon
def todas_las_cabezas(c):
    for i in range(5): a = -pi / 2 + (i - 2) * .55; x, y = 16 + 12 * cos(a), 25 + 18 * sin(a); k = mix(HIDRA, WHITE, .1 * (i % 2)); c.L([(16, 30), ((16 + x) / 2 + (i - 2), 21), (x, y)], 4, dk(k, .35)); c.L([(16, 30), ((16 + x) / 2 + (i - 2), 21), (x, y)], 2.4, k); c.E(x, y, 3.8, dk(k, .35)); c.E(x, y, 2.8, k); c.E(x, y, 1, RED)
# ── Pegaso ──
@icon
def adelanto(c): c.person(9, 16, .92, GREY); c.person(23, 16, .92, PEGASO); c.P([(13, 12.6), (18, 16), (13, 19.4)], WHITE); c.O(16, 16, 14.6, 1.6, PEGASO, 200, 340)
@icon
def pluma_de_luz(c): c.L([(2, 30), (28, 4)], 7, dk(PEGASO, .2)); feather(c, 18, 14, 1.35, -pi / 4, PEGASO); rays(c, 26.4, 5.6, 2.4, 5.4, 6, 1.1, YELLOW)
@icon
def sin_cuerpo(c):
    c.O(16, 7, 5, 1.8, PEGASO); [c.L([(16 + s * 5, 13.6), (16 + s * 5, 30)], 1.7, PEGASO) for s in (-1, 1)]; c.L([(11, 13.6), (21, 13.6)], 1.7, PEGASO)
    [c.star(x, y, r, WHITE, 4, .3) for x, y, r in ((16, 20, 4), (4, 11, 2.6), (28, 17, 3), (6, 25, 2.4), (26, 6, 2))]
@icon
def un_paso_atras(c): c.O(17, 17, 11.6, 3, PEGASO, -60, 210); c.P([(1, 17), (11, 17), (6, 25)], PEGASO); c.L([(17, 9.6), (17, 17.6), (23, 20)], 2.2, WHITE)
@icon
def tres_segundos(c): c.E(16, 16, 14.6, dk(PEGASO, .35)); c.E(16, 16, 12, (236, 244, 255)); rays(c, 16, 16, 9.4, 11.6, 12, 1.1, DARK); c.R(11.2, 10, 14.2, 22, DARK, .6); c.R(17.8, 10, 20.8, 22, DARK, .6)

# ── El movimiento de cada una ──
def arrow(c, x0, y0, x1, y1, col, w=3.4):
    n = ((x1 - x0) ** 2 + (y1 - y0) ** 2) ** .5; ux, uy = (x1 - x0) / n, (y1 - y0) / n; bx, by = x1 - ux * 7, y1 - uy * 7
    c.L([(x0, y0), (bx, by)], w + 1.8, dk(col, .45)); c.P([(x1 + ux * 1.4, y1 + uy * 1.4), (bx - uy * 6.6, by + ux * 6.6), (bx + uy * 6.6, by - ux * 6.6)], dk(col, .45))
    c.L([(x0, y0), (bx + ux, by + uy)], w, col); c.P([(x1, y1), (bx - uy * 5, by + ux * 5), (bx + uy * 5, by - ux * 5)], col)
@icon
def mover_fenix(c): [feather(c, 16 + s * 8, 11, 1.1, -pi / 2 + s * 1.05, FENIX) for s in (-1, 1)]; c.person(16, 17, .8, YELLOW); [c.L([(x, 27), (x, 31)], 1.4, WHITE) for x in (8, 24)]
@icon
def mover_kukulkan(c): c.person(20, 14, .95, KUKULKAN); [c.L([(1 + i * 2, y), (12 - i, y)], 2.2, lt(KUKULKAN, .4)) for i, y in enumerate((8, 14, 20))]; c.L([(4, 28), (28, 28)], 2, WHITE); c.L([(9, 31), (22, 31)], 1.4, GREY)
@icon
def mover_kraken(c): c.R(23, 1, 31, 31, GREY, 1); [c.L([(23, y), (31, y)], 1.2, dk(GREY, .4)) for y in (8, 16, 24)]; tentacle(c, [(12, 12), (17, 8), (21, 9), (24, 6)], KRAKEN, 3.2); tentacle(c, [(12, 20), (17, 23), (21, 21), (24, 24)], KRAKEN, 3.2); c.person(10, 16, .95, lt(KRAKEN, .3))
@icon
def mover_bloop(c): c.person(16, 11, .95, lt(BLOOP, .4)); c.R(1, 18, 31, 31, dk(BLOOP, .3), 2); c.L([(1, 18), (6, 15.6), (11, 18), (16, 15.6), (21, 18), (26, 15.6), (31, 18)], 2.2, lt(BLOOP, .5)); arrow(c, 16, 20, 16, 30, WHITE, 2.4)
@icon
def mover_dragon(c): arrow(c, 16, 1, 16, 21, DRAGON, 5); c.L([(1, 24), (9, 24), (13, 28), (16, 23), (20, 29), (23, 24), (31, 24)], 2.6, YELLOW); c.L([(13, 28), (10, 31)], 2, YELLOW); c.L([(20, 29), (24, 31)], 2, YELLOW)
@icon
def mover_grifo(c): arrow(c, 5, 3, 25, 26, GRIFO, 4.4); feather(c, 22, 7, .72, -2.2, lt(GRIFO, .3)); feather(c, 7, 19, .72, -2.5, lt(GRIFO, .3)); c.L([(3, 30), (29, 30)], 2, GREY)
@icon
def mover_cerbero(c): c.person(6.6, 17, .8, dk(CERBERO, .45)); c.person(25.4, 17, .8, dk(CERBERO, .45)); c.person(16, 15, 1.1, lt(CERBERO, .25))
@icon
def mover_hidra(c): c.person(9, 16, 1, dk(HIDRA, .5)); c.person(9, 16, .72, (24, 26, 22)); arrow(c, 14, 16, 30, 16, HIDRA, 4)
@icon
def mover_pegaso(c): arrow(c, 16, 24, 16, 2, PEGASO, 4.4); [(c.E(16, y, r, dk(PEGASO, .45), 2.6), c.E(16, y, r - 1.4, WHITE, 1.3)) for y, r in ((23, 6.6), (28.4, 10))]

E = {}
def effect(f): E[f.__name__] = f; return f
@effect
def bleeding(c): drop(c, 16, 20, 8.6, (200, 26, 40)); c.L([(4, 5), (12, 9)], 2, (240, 90, 90)); c.L([(28, 5), (20, 9)], 2, (240, 90, 90))
@effect
def off_balance(c): c.spiral(16, 16, 13, 2.2, 3, GOLD); c.E(16, 16, 2.6, WHITE)
@effect
def melting(c): c.R(3, 4, 29, 14, HIDRA, 5); [c.L([(x, 12), (x, y)], 5, HIDRA) for x, y in ((7, 24), (14, 18), (21, 27), (26, 17))]; c.E(9, 8, 2.4, WHITE)
@effect
def exposed(c): c.P([(4, 4), (16, 1.6), (28, 4), (26, 20), (16, 30), (6, 20)], dk((255, 106, 74), .3)); c.P([(6.6, 6), (16, 4), (25.4, 6), (23.6, 19), (16, 27), (8.4, 19)], (255, 106, 74)); c.L([(17, 3), (13, 12), (20, 17), (15, 29)], 3, DARK)
# Los dos que dejan los elementos (hatsu/element).
@effect
def soaked(c): drop(c, 12, 19, 7.6, (46, 139, 255)); drop(c, 24, 25, 4.4, (120, 190, 255)); drop(c, 25, 9, 3, (120, 190, 255))
@effect
def chilled(c):
    for i in range(6):
        a = i * pi / 3; x, y = 16 + cos(a) * 13, 16 + sin(a) * 13
        c.L([(16, 16), (x, y)], 2.6, (159, 232, 255))
        for s in (-1, 1): c.L([(16 + cos(a) * 8, 16 + sin(a) * 8), (16 + cos(a) * 8 + cos(a + s * .9) * 5, 16 + sin(a) * 8 + sin(a + s * .9) * 5)], 2, WHITE)
    c.E(16, 16, 2.6, WHITE)

out = os.path.join(here, '..', '..', 'src/main/resources/assets/myhunterxh/textures')
for name, f in I.items():
    c = C(); f(c); c.done().save(os.path.join(out, 'gui/fusion', name + '.png'))
Image.new('RGBA', (16, 16), (255, 255, 255, 255)).save(os.path.join(out, 'gui/fusion', 'blank.png'))
for name, f in E.items():
    c = C(); f(c); c.done().resize((18, 18), Image.LANCZOS).save(os.path.join(out, 'mob_effect', name + '.png'))
print(len(I), 'iconos y', len(E), 'estados')
