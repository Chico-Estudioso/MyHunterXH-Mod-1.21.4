# Diseño — Puente, fortaleza, cuartel y bosque de bestias

La fase 5 del [bloque de razas y mundo](PROPUESTA-RAZAS-Y-MUNDO.md#en-qué-orden). Lo pidió el autor: zonas características en vez de biomas enteros, que quien te encuentres dependa de tu reputación, y que haya algo escondido que merezca la pena.

**La idea en tres frases.** Cuatro lugares grandes que se ven de lejos y se recuerdan. En cada uno manda alguien, y según lo que piense de ti pasas, pagas o peleas. Y siempre hay otra manera de entrar, para quien mire bien.

🔀 **Construido, sin confirmar en juego.**

![El puente, la fortaleza, el cuartel y la madriguera del bosque](img/lugares-planos.jpg)

*Dibujos sacados de los planos, no fotos del juego.*

![Los cuatro sitios en el juego, por fuera y por dentro, y lo que te dice su guardia](img/lugares.jpg)

*Fotos del juego, sacadas por la CI.*

## Los cuatro

| | Qué es | Quién lo tiene | Lo mejor está |
|---|---|---|---|
| **El puente** | Un puente de piedra que cruza un río de verdad, con una torre en cada orilla y otra en medio. Se adapta a lo ancho que sea el río | Cambia cada pocos días: salteadores, una familia o la Asociación | Dentro de un pilar, por la pasarela de debajo |
| **La fortaleza** | La de una familia: muralla, cuatro torres, patio y una mansión con sótano | La familia | En el sótano |
| **El cuartel** | Patio de armas, barracones, armería, torres de vigía y una casa de mando | Los soldados | En la armería, cerrada |
| **El bosque de bestias** | Un trozo de bosque viejo: árboles enormes, telarañas, huesos y una madriguera en el centro | Nadie. Hay más presas que en ningún sitio, y una enorme | En la madriguera |

Son estructuras, no biomas: no piden más ordenador ni chocan con otros mods. Salen en el terreno por el que aún no se haya pasado.

## Qué piensan de ti

| | Cuándo | Qué pasa |
|---|---|---|
| **Eres de los suyos** | 50 o más de reputación con quien manda | Pasas, y si te atacan ahí te ayudan. Una vez por turno, habla con cualquiera: te curan y te dan algo |
| **No te conocen** | Lo de en medio | Te piden un peaje, casi un tercio de lo que te pagan por un encargo. Si entras sin pagar y te ven, tienes seis segundos para salir |
| **Eres su enemigo** | −20 o menos, o los salteadores, que no son amigos de nadie | Atacan en cuanto te vean |

- Familia: reputación de la mafia. Asociación y soldados: reputación de la Asociación.
- **Las familias no se fían de quien empieza** (−50 de reputación): van a por ti, igual que sus matones por la calle. Desde que el Corredor te avala, en el arco 2, eres de los suyos.
- Un golpe suelto se perdona: con un Hatsu es fácil dar a quien no quieres. El segundo, no.
- Si vas a por su cofre con alguien mirando, la primera vez te avisan. Si insistes, van a por ti.
- Ponerlos en tu contra te cuesta 10 de reputación con ellos y dura hasta el siguiente turno. Echarlos te da 10 con los de enfrente.
- En grupo, cada cual lleva su reputación. Si atacan a uno del grupo, es cosa de todos.

## Tres maneras de pasar

1. **De frente.** Es la pelea por turnos de [los campamentos](DISENO-ESCUADRONES.md#pelear-contra-muchos): la misma gente y las mismas reglas, repartida por el lugar. No se enteran todos a la vez: cada zona se da la voz por su cuenta.
2. **Sin que te vean.** Cada lugar tiene un camino que rodea a la guardia: la pasarela bajo el puente, el desagüe de la fortaleza, el hueco de la valla del cuartel. En Zetsu y con cuidado, se llega al cofre.
3. **Hablando o pagando.**

## Lo escondido

El cofre bueno está **escondido con In**: solo lo encuentra quien mira con el Gyo. El botín sale de la tabla de los campamentos y va con lo difícil que sea para ti. Si te dejaron pasar, el cofre escondido sigue siendo suyo: cogerlo es robarles.

Con alguien cerca del cofre solo coges la mitad. Si no queda nadie, es todo tuyo.

Cada tres días de Minecraft cambia el turno: vuelve a haber gente y botín.

## Cómo se hace

- **El puente mide el río antes de salir.** Busca agua de entre 16 y 72 bloques de ancho con las dos orillas a buena altura; si no la hay, no sale. El plano se estira por tramos iguales, así que no hay dos del mismo largo.
- **El bosque se apoya en el terreno que haya**: cada árbol guarda la altura de su suelo al crearse.
- **La gente no la pone el edificio.** El plano dice dónde va cada uno y qué hace; quién sale se decide al acercarse alguien, con el mismo motor que los campamentos.
- Los planos se dibujan fuera del juego y se enseñan en imagen antes de conectarlos.

## Orden

| | Qué | |
|---|---|---|
| LU1 | Separar a la gente del campamento en sí, para que valga también en un edificio | 🔀 |
| LU2 | Reputación: pasar, pagar o pelear | 🔀 |
| LU3 | El puente | 🔀 |
| LU4 | La fortaleza y el cuartel | 🔀 |
| LU5 | El bosque de bestias | 🔀 |
| LU6 | Pruebas, fotos en la CI y documentación | 🔀 |

## Para probarlo

- `/hxh lugar puente` te lleva al más cercano. Vale también `fortaleza`, `cuartel` y `bosque`.
- `/hxh lugar puente family` pone dentro a quien quieras: `bandits`, `family`, `association` o `soldiers`.
- En el Teléfono, el GPS tiene «Sitio con guardia». Busca en terreno por el que aún no hayas pasado.

## Lo que queda fuera

- **La ciudad**, para después de Blockbench, como pidió el autor.
- Asaltar en nombre de una facción y las casas registradas son la fase 10.
