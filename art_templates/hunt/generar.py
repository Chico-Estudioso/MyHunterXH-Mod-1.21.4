"""El símbolo de la marca de caza: una mira partida con una X dentro. Se ejecuta desde la raíz del repositorio.

Va en blanco con el borde oscuro porque el juego lo pinta del color del aura de quien marca.
"""
from PIL import Image

OUT = "src/main/resources/assets/myhunterxh/textures/gui/nen/hunt_mark.png"

# 19 x 19: la mitad izquierda; la otra es su reflejo. # = símbolo.
LEFT = [
    "..........",
    "....#####.",
    "...######.",
    "..##......",
    ".##.......",
    ".##.##....",
    ".##.###...",
    ".##..###..",
    "......###.",
    ".......###",
    "......###.",
    ".##..###..",
    ".##.###...",
    ".##.##....",
    ".##.......",
    "..##......",
    "...######.",
    "....#####.",
    "..........",
]

W = H = 19
on = {(x, y) for y, row in enumerate(LEFT) for x in range(W) if (row[x] if x < 10 else row[W - 1 - x]) == "#"}
img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
for y in range(H):
    for x in range(W):
        if (x, y) in on:
            img.putpixel((x, y), (255, 255, 255, 255))
        elif any((x + dx, y + dy) in on for dx in (-1, 0, 1) for dy in (-1, 0, 1)):
            img.putpixel((x, y), (24, 18, 30, 235))
img.save(OUT)
