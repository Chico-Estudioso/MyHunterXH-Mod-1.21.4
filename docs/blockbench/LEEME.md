# Retocar las animaciones de carga en Blockbench

Las posturas del jugador al cargar, canalizar y soltar una técnica son animaciones normales de Blockbench. Se pueden
cambiar sin tocar código.

| Archivo | Qué es |
|---|---|
| [`jugador.geo.json`](jugador.geo.json) | Maniquí del jugador, solo para trabajar. No va en el juego |
| `src/main/resources/assets/myhunterxh/player_animations/nen_cast.animation.json` | Lo que ven los demás |
| `…/player_animations/nen_cast_fp.animation.json` | Tus manos en primera persona. Solo usa los dos brazos |

## Pasos

1. Blockbench → *Open Model* → `jugador.geo.json`. Si quieres, ponle una skin de 64×64.
2. Pestaña **Animate** → *Import Animations* → el archivo que vayas a tocar.
3. Mueve los huesos y guarda **en el mismo archivo**.
4. En el juego, **F3 + T** recarga las animaciones sin reiniciar.

## Nombres

Cada postura tiene `.charge` (se mantiene mientras cargas) y `.release` (al soltar). Las que se canalizan tienen también
`.channel`. No cambies los nombres: si falta uno, la CI falla.

| Nombre | Dónde se junta la energía |
|---|---|
| `fist` | Puño derecho, atrás. También el Ko |
| `palm` / `palms` | Una palma / las dos juntas a la cadera |
| `finger` | La punta del dedo |
| `sky` | Mano en alto |
| `body` | Todo el cuerpo |
| `clasp` | Entre las dos manos |
| `mind` | La sien |
| `ground` | La mano en el suelo |
| `throw` | Mano atrás, para lanzar |

Qué técnica usa cada una está en `hatsu/CastFocus.java`. `waist` arrastra cabeza, tronco y brazos. Quien sea zurdo ve la
postura en espejo.

## Lo que no hace

- Los codos no se doblan: el brazo del jugador es una sola pieza.
- Con un objeto en la mano, este se oculta mientras dura la postura.
