"""Los corazones en blanco de la fila única (entero, medio y brillo): el color lo pone el juego según la capa.

    python3 art_templates/hud/generar.py
"""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/myhunterxh/textures/gui/heart_layers.png')
# Con la silueta de los de Minecraft, para tapar justo el de debajo. Más claro arriba, más oscuro por el borde de abajo.
HEART = ['.........',
         '..ab.ba..',
         '.abbbbbc.',
         '.bbbbbbc.',
         '.bbbbbcd.',
         '..bbbcd..',
         '...bcd...',
         '....d....',
         '.........']
SHADE = {'a': 255, 'b': 236, 'c': 206, 'd': 172}
im = Image.new('RGBA', (27, 9), (0, 0, 0, 0))
for y, row in enumerate(HEART):
    for x, k in enumerate(row):
        if k == '.':
            continue
        v = SHADE[k]
        im.putpixel((x, y), (v, v, v, 255))
        if x <= 4:
            im.putpixel((9 + x, y), (v, v, v, 255))
im.putpixel((18 + 2, 2), (255, 255, 255, 190))
im.putpixel((18 + 3, 2), (255, 255, 255, 70))
im.save(OUT)
