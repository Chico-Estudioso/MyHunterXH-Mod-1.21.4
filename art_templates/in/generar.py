"""Dibujos del In y de la punzada: el noveno dibujo del medallón y los ojos. Se ejecuta desde la raíz del repositorio."""
from PIL import Image

GUI = "src/main/resources/assets/myhunterxh/textures/gui/nen/"

# Un párpado cerrado, con pestañas.
GLYPH = [
    ".........",
    ".........",
    "#.......#",
    "##.....##",
    ".##...##.",
    "..#####..",
    "#..#.#..#",
    ".#.#.#.#.",
    ".........",
]

# 16 x 9. o = borde oscuro, w = claro, v = iris, k = pupila.
CLOSED = [
    "................",
    "oo............oo",
    "owo..........owo",
    "owwoo......oowwo",
    ".owwwoooooowwwo.",
    "..oowwwwwwwwoo..",
    ".wo.ooowwooo.ow.",
    "w..wo.oooo.ow..w",
    "...w..w..w..w...",
]
OPEN = [
    "....oooooooo....",
    "..oowwwwwwwwoo..",
    ".owwwwvvvvwwwwo.",
    "owwwwvvkkvvwwwwo",
    "owwwwvkkkkvwwwwo",
    "owwwwvvkkvvwwwwo",
    ".owwwwvvvvwwwwo.",
    "..oowwwwwwwwoo..",
    "....oooooooo....",
]
COLORS = {"o": (38, 20, 58, 255), "w": (242, 232, 255, 255), "v": (164, 92, 255, 255), "k": (24, 10, 40, 255)}


def paint(im, rows, x0, colors):
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                im.putpixel((x0 + x, y), colors[c])


old = Image.open(GUI + "techniques.png").convert("RGBA")
strip = Image.new("RGBA", (81, 9))
strip.paste(old.crop((0, 0, 72, 9)), (0, 0))
paint(strip, GLYPH, 72, {"#": (255, 255, 255, 255)})
strip.save(GUI + "techniques.png")

eyes = Image.new("RGBA", (16, 18))
paint(eyes, CLOSED, 0, COLORS)
below = Image.new("RGBA", (16, 9))
paint(below, OPEN, 0, COLORS)
eyes.paste(below, (0, 9))
eyes.save(GUI + "eyes.png")
