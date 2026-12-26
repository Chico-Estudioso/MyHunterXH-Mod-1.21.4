# Diseño — Interruptores, gestos, corazones y estandarte

La fase 1 del [bloque de razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md#en-qué-orden). Cuatro cosas pequeñas que pidió el autor. Ninguna toca la historia y ninguna pega más fuerte.

## Interruptores: apagar la Mau y el Shu

Agachado y clic derecho es un gesto que usan muchos mods. Ahora cada uno decide si el Nen lo escucha.

- **Dos interruptores**, uno para la Mau y otro para el Shu, arriba a la derecha en sus pantallas. También hay dos teclas, **sin asignar** para no chocar con ningún mod.
- **Apagado no hace nada:** ni gasta aura, ni se come el clic.
- **La recarga no se salta.** La lleva el servidor y sigue corriendo igual, esté encendido o apagado.
- Un arma con el [Sello de Shu](DISENO-SHU-APLICACIONES.md) sigue con su aura puesta: eso no es un gesto.
- Se guardan con la partida y no se pierden ni al morir ni al renacer.

De paso, cuatro cosas que molestaban sin apagar nada:

| Antes | Ahora |
|---|---|
| Con la Mau recargando, el clic se perdía | El clic pasa: abres el cofre o funciona el otro mod |
| Dejar pulsado lanzaba la Mau y además abría el cofre | Hasta que sueltas el botón, solo la Mau |
| Agachado, el Shu se ponía en cualquier cosa: no podías comer ni disparar un arco | Solo en armas y herramientas. Y si ya lo llevan puesto, el clic hace lo suyo |
| Recubrir un arma con el Sello le quitaba lo permanente | El Sello no se toca |

## Gestos

Cada Mau tiene el suyo, en primera y en tercera persona. Antes todas las de un tipo compartían uno.

| Gesto | Quién lo usa |
|---|---|
| **Impulso**: los brazos de atrás hacia arriba | Los saltos del Potenciador |
| **Desenvainar**: de la cadera al frente | La pistola, el revólver y la hoja del Conjurador |
| **Hilos**: las dos manos en alto, tirando | Las marionetas del Manipulador |
| **Alzar**: las palmas suben del suelo | El muro y la cúpula |
| **Guardia**: los brazos se cruzan y se abren | El manto del Transmutador y el Paso de Vacío |
| Los diez de los Hatsus | Las demás, según lo que hacen |

**El Shu tiene por fin el suyo:** levantas el arma y pasas la palma por ella, de la empuñadura a la punta, y el aura se queda donde ha pasado la mano. Dura medio segundo. Si atacas o usas el arma antes, se corta: nunca te frena.

![Los cinco gestos nuevos y el del Shu, en tercera y en primera persona. Fotos del juego](img/gestos-mau.jpg)

Las animaciones se abren con Blockbench. Salen de `art_templates/player_animations/generar.py`.

![Los corazones en una fila, la pantalla del estandarte y el clan con él colgado. Fotos del juego](img/corazones-estandarte.jpg)

## Corazones en una fila

Con más de diez corazones, en vez de amontonar filas, **hay una sola que cambia de color**: rojo, naranja, dorado, verde, cian, azul, violeta y rosa. Cada color son diez corazones más, y dentro de la fila uno se funde con el siguiente.

- Al perder vida, debajo de un color asoma el anterior.
- El número va en pequeño entre los corazones y la comida, con el máximo: `38/50`.
- El veneno, el marchitamiento, el frío, el parpadeo al recibir un golpe y la ola de regeneración se ven como siempre.
- La absorción tiene su propia fila, encima.
- Con diez corazones o menos no cambia nada. Se quita en la configuración: `single_row_hearts`.

## El estandarte de tu clan

- **Es el que tú quieras.** Lo haces en el telar de Minecraft, como cualquier estandarte, y lo eliges en la Sede. No se gasta.
- **Ondea en todo el clan:** en la fachada de cada edificio, dentro de cada casa y en el propio estandarte del clan. Al cambiarlo, cambian todos.
- Se elige al fundar el clan, si llevas alguno encima, o cuando quieras: en la Sede, *Estandarte*. También sirve usar uno sobre el estandarte del clan.
- Mientras no elijas ninguno, el morado de siempre.
- Los edificios que ya existen lo cuelgan solos.

## Cómo se prueba

Pruebas de la CI: `AdjustTests` (los interruptores, que la recarga corre apagada, qué admite Shu, cómo se reparten los corazones y el estandarte en los edificios) y fotos de cada gesto, de los corazones y de un clan con su estandarte.
