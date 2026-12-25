# Tu túnica

Un traje de cuerpo entero que pinta cada jugador y que ven todos. Pedido por el autor el 2026-12-25. Códigos **V1–V5** del [plan](PLAN-NUEVA-ERA.md).

## Qué es

- **Te la regala Gon** al llegar a ★1 (#319). También se fabrica, con siete bloques de lana y una Gema de Nen, con forma de peto. Al usarla pasa a tu **Vestuario** y se queda para siempre, también al morir y al renacer.
- **Tiene su propio hueco**, como el talismán: no ocupa el del peto ni sitio en el inventario.
- **No da ninguna estadística.** Es para representarte a ti y a tu clan.
- **Un diseño por jugador.** Se puede cambiar cuando se quiera.

El Vestuario se abre desde la **Tarjeta de Cazador**, junto a tu retrato.

## Los cortes

| Corte | Qué se ve |
|---|---|
| Ojos | Solo los ojos |
| Cara | La cara |
| Cara y pelo | Sin capucha |

El cuello alto se pone y se quita aparte.

## El taller

A la izquierda, tu personaje con lo que estás pintando. Se gira arrastrando. En el centro, el patrón desenrollado: cuerpo, dos mangas, capucha y cuello.

- **Pintar:** lápiz, pincel, cubo, goma y cuentagotas (o el botón derecho). El espejo pinta los dos lados y «Dos mangas», las dos a la vez. Cuarenta pasos de deshacer.
- **Motivos:** lisa, ribete, nubes, llamas, rayas y degradado, con los dos colores que quieras. Para empezar por algo que quede bien.
- **Pegatinas:** hasta **tres**. Se arrastran por el patrón y dan la vuelta por el costado.
- **Qué se ve:** esconde el casco, el peto, las grebas, las botas o la capa **sin quitártelos**. Funciona también sin túnica.

Lo pintado se guarda solo al cerrar.

![El Vestuario, la túnica puesta y la gente del clan con ella](img/tunica.jpg)

*Fotos del juego, sacadas por la CI.*

## Las pegatinas

| Se gana | Pegatinas |
|---|---|
| Venciendo a los jefes de Greed Island | Illumi, Hisoka, Razor, Pouf, Uvogin, Neferpitou y Meruem |
| Superando una Calamidad | Brion, Hellbell, Ai, Pap y Zobae |
| Con la historia de Pórpora | El corazón partido |
| Con las tres primeras estrellas | La estrella, la huella y el puño vendado |
| De otras maneras | Una alfa estudiada entera, el piso 200 del Coliseo, la hondura 5 del Sin Nombre y fundar un clan |

Las hazañas de antes cuentan: la primera vez que se entra, salen todas juntas.

## Tu clan con tu túnica

En «Qué se ve», quien ha fundado un clan tiene una fila más: **la gente de tu clan**. Con ella puesta, todos llevan tu túnica en el pueblo y en las pantallas del clan.

- Sin pegatinas: esas las has ganado tú.
- Si la repintas, la suya cambia al momento.
- Quien ha venido a ver el clan sigue con su ropa hasta que se queda.

## Por dentro

- `robe/`: el diseño y las herramientas, sin nada de cliente. `RobeZone` son las piezas del patrón; `RobePattern` las cose en una imagen de 128×128.
- `client/robe/`: `RobeModel` copia cada hueso del jugador **después** de que se haya movido. Por eso sigue cualquier animación sin tener que tocarla.
- `UniformLayer` se la pone a la gente del clan. Su cuerpo no es el de Minecraft, pero mide lo mismo: se apunta dónde queda cada hueso y se dibujan las mismas cajas.
- El servidor quita las pegatinas que no se han ganado y solo manda el dibujo a quien lo tiene a la vista. Un motivo ocupa unos 150 bytes, y pintado al azar no pasa de 5 KB.
- **Pegatina nueva:** una línea al final de `Sticker`, doce píxeles más en `textures/gui/robe_stickers.png` y sus textos.
- **Motivo nuevo:** una entrada en `RobeMotif` y su nombre.
- Para probar: `/hxh tunica` da la túnica y todas las pegatinas.

## Para más adelante

- Copiar y pegar diseños con un código, como en el Creador de Hatsus.
- Telas con caída propia, cuando haya Blockbench.
